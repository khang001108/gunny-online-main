-- HF49: PvP only. Run after 202611290001_quests.sql before deploying server.
BEGIN;
CREATE TABLE IF NOT EXISTS public.gunny_pvp_card_rewards(
 match_id uuid NOT NULL REFERENCES public.match_results(id),
 user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
 pick integer NOT NULL CHECK(pick BETWEEN 0 AND 1),
 card integer NOT NULL CHECK(card BETWEEN 0 AND 17),
 reward_type integer NOT NULL CHECK(reward_type IN (0,1,4,5,8,9)),
 amount integer NOT NULL CHECK(amount BETWEEN 1 AND 800),
 PRIMARY KEY(match_id,user_id,pick), UNIQUE(match_id,card)
);
ALTER TABLE public.gunny_pvp_card_rewards ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.gunny_pvp_card_rewards FROM public,anon,authenticated;
GRANT ALL ON public.gunny_pvp_card_rewards TO service_role;
-- Keep the existing match EXP/win progression. PvP coins now come only from cards.
CREATE OR REPLACE FUNCTION public.gunny_finish_match(p_match uuid,p_winner integer,p_players jsonb,p_kind integer)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE n integer; player jsonb;
BEGIN
 IF p_kind NOT BETWEEN 0 AND 2 OR p_winner NOT BETWEEN 0 AND 2 OR jsonb_typeof(p_players)<>'array' OR jsonb_array_length(p_players) NOT BETWEEN 1 AND 6 THEN RAISE EXCEPTION 'Invalid match'; END IF;
 IF (SELECT count(DISTINCT x->>'id') FROM jsonb_array_elements(p_players) x)<>jsonb_array_length(p_players) THEN RAISE EXCEPTION 'Duplicate participant'; END IF;
 INSERT INTO public.match_results(id,winner,players,room_kind) VALUES(p_match,p_winner,p_players,p_kind) ON CONFLICT DO NOTHING;
 GET DIAGNOSTICS n=row_count; IF n=0 THEN RETURN; END IF;
 FOR player IN SELECT value FROM jsonb_array_elements(p_players) LOOP
  IF (player->>'team')::integer NOT IN(0,1) THEN RAISE EXCEPTION 'Invalid team'; END IF;
  UPDATE public.profiles SET experience=least(2147483647::bigint,experience::bigint+CASE WHEN (player->>'team')::integer=p_winner THEN 300 ELSE 100 END),
   wins=wins+CASE WHEN (player->>'team')::integer=p_winner THEN 1 ELSE 0 END WHERE id=(player->>'id')::uuid;
 END LOOP;
END; $$;
REVOKE ALL ON FUNCTION public.gunny_finish_match(uuid,integer,jsonb,integer) FROM public,anon,authenticated;
GRANT EXECUTE ON FUNCTION public.gunny_finish_match(uuid,integer,jsonb,integer) TO service_role;
CREATE OR REPLACE FUNCTION public.gunny_claim_pvp_hf49(p_match uuid,p_user uuid,p_pick integer,p_card integer,p_type integer,p_amount integer,p_revision integer,p_state text)
RETURNS jsonb LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE m public.match_results%rowtype; prior public.gunny_pvp_card_rewards%rowtype; b public.gunny_quest_books%rowtype; receipt text;
BEGIN
 IF p_match IS NULL OR p_user IS NULL OR p_pick IS NULL OR p_card IS NULL OR p_type IS NULL OR p_amount IS NULL THEN RAISE EXCEPTION 'Invalid reward request'; END IF;
 SELECT * INTO STRICT m FROM public.match_results WHERE id=p_match FOR UPDATE;
 IF m.room_kind NOT BETWEEN 0 AND 2
    OR p_pick NOT BETWEEN 0 AND 1
    OR p_card NOT BETWEEN 0 AND 17
    OR (m.room_kind <> 2 AND (p_pick <> 0 OR p_card > 8))
 THEN RAISE EXCEPTION 'Invalid reward mode'; END IF;
 IF NOT EXISTS(SELECT 1 FROM jsonb_array_elements(m.players) x WHERE x->>'id'=p_user::text AND m.winner<2 AND ((x->>'team')::integer=m.winner OR coalesce((x->>'damage')::integer,0)>0)) THEN RAISE EXCEPTION 'Not eligible for card'; END IF;
 SELECT * INTO prior FROM public.gunny_pvp_card_rewards WHERE match_id=p_match AND user_id=p_user AND pick=p_pick;
 IF FOUND THEN RETURN jsonb_build_object('card',prior.card,'type',prior.reward_type,'amount',prior.amount); END IF;
 -- Historical claims cannot be collected a second time using the new API.
 IF EXISTS(SELECT 1 FROM public.card_rewards WHERE match_id=p_match) OR EXISTS(SELECT 1 FROM public.gunny780_card_rewards WHERE match_id=p_match) THEN RAISE EXCEPTION 'Legacy reward match'; END IF;
 IF p_pick=1 AND NOT EXISTS(SELECT 1 FROM public.gunny_pvp_card_rewards WHERE match_id=p_match AND user_id=p_user AND pick=0) THEN RAISE EXCEPTION 'Missing first pick'; END IF;
 IF EXISTS(SELECT 1 FROM public.gunny_pvp_card_rewards WHERE match_id=p_match AND card=p_card) THEN RAISE EXCEPTION 'Card already taken'; END IF;
 IF NOT ( (p_type=0 AND ((m.room_kind=0 AND p_amount BETWEEN 200 AND 800)
                         OR (m.room_kind IN (1,2) AND p_amount BETWEEN 100 AND 500))) OR
  (m.room_kind=2 AND ((p_type=1 AND p_amount BETWEEN 1 AND 5) OR (p_type IN(4,5) AND p_amount BETWEEN 1 AND 3) OR (p_type=8 AND p_amount IN(100,200)) OR (p_type=9 AND p_amount=1)))) THEN RAISE EXCEPTION 'Invalid reward'; END IF;
 -- EXP cards use the existing bag, with a CAS inside the SAME transaction as the card receipt.
 IF p_type=8 THEN
  IF p_revision IS NULL OR p_revision<0 OR p_state IS NULL OR length(p_state) NOT BETWEEN 1 AND 140000 THEN RAISE EXCEPTION 'Invalid EXP card state'; END IF;
  INSERT INTO public.gunny_quest_books(user_id) VALUES(p_user) ON CONFLICT DO NOTHING;
  SELECT * INTO STRICT b FROM public.gunny_quest_books WHERE user_id=p_user FOR UPDATE;
  IF b.revision<>p_revision THEN RETURN jsonb_build_object('conflict',true); END IF;
  receipt:='pvp-exp:'||p_match::text||':'||p_pick::text;
  UPDATE public.gunny_quest_books SET state=p_state,revision=revision+1,updated_at=now() WHERE user_id=p_user;
  INSERT INTO public.gunny_quest_receipts(user_id,request_key) VALUES(p_user,receipt);
 ELSE
  PERFORM 1 FROM public.profiles WHERE id=p_user FOR UPDATE;
  IF p_type=0 THEN UPDATE public.profiles SET coins=least(999999,coins+p_amount) WHERE id=p_user;
  ELSIF p_type=1 THEN UPDATE public.profiles SET stones=least(999999,stones+p_amount) WHERE id=p_user;
  ELSIF p_type IN(4,5) THEN UPDATE public.profiles SET craft_stones[p_type-3]=least(999999,craft_stones[p_type-3]+p_amount) WHERE id=p_user;
  ELSIF p_type=9 THEN UPDATE public.profiles SET vip_cards[1]=least(999999,vip_cards[1]+1) WHERE id=p_user;
  END IF;
 END IF;
 INSERT INTO public.gunny_pvp_card_rewards(match_id,user_id,pick,card,reward_type,amount) VALUES(p_match,p_user,p_pick,p_card,p_type,p_amount);
 RETURN jsonb_build_object('card',p_card,'type',p_type,'amount',p_amount);
END; $$;
REVOKE ALL ON FUNCTION public.gunny_claim_pvp_hf49(uuid,uuid,integer,integer,integer,integer,integer,text) FROM public,anon,authenticated;
GRANT EXECUTE ON FUNCTION public.gunny_claim_pvp_hf49(uuid,uuid,integer,integer,integer,integer,integer,text) TO service_role;
NOTIFY pgrst,'reload schema';
COMMIT;

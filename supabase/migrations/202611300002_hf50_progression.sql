-- HF50. Run after HF49 with game server stopped. Safe to rerun.
BEGIN;
CREATE OR REPLACE FUNCTION public.gunny_xp_for_level(p_level integer) RETURNS integer
LANGUAGE sql IMMUTABLE STRICT SET search_path='' AS $$
 SELECT (ARRAY[0,150,350,600,900,1250,1650,2100,2600,3150,3750,4400,5100,5850,6650,7650,8750,9950,11250,12650,14150,15750,17450,19250,21150,23150,25250,27450,29750,32150,34650,37350,40250,43350,46650,50150,53850,57750,61850,66150,70650,75350,80250,85350,90650,96150,101850,107750,113850,120150,126875,134000,141525,149450,157775,166500,175625,185150,195075,205400,217400,230400,244400,259400,275400,292400,310400,329400,349400,370400])[greatest(1,least(70,p_level))];
$$;
CREATE OR REPLACE FUNCTION public.gunny_migrate_xp_hf50(p_exp integer) RETURNS integer
LANGUAGE plpgsql IMMUTABLE STRICT SET search_path='' AS $$
DECLARE x integer:=greatest(0,p_exp); lv integer:=1; lo integer; hi integer;
BEGIN
 WHILE lv<70 AND x>=25*lv*(lv+1) LOOP lv:=lv+1; END LOOP;
 IF lv=70 THEN RETURN least(2147483647::bigint,370400::bigint+x-120750)::integer; END IF;
 lo:=public.gunny_xp_for_level(lv); hi:=public.gunny_xp_for_level(lv+1);
 RETURN lo+(((x-25*(lv-1)*lv)::bigint*(hi-lo))/(50*lv))::integer;
END;$$;
REVOKE ALL ON FUNCTION public.gunny_xp_for_level(integer),public.gunny_migrate_xp_hf50(integer) FROM PUBLIC,anon,authenticated;
GRANT EXECUTE ON FUNCTION public.gunny_xp_for_level(integer),public.gunny_migrate_xp_hf50(integer) TO service_role;
CREATE TABLE IF NOT EXISTS public.gunny_progression_migrations (epoch integer PRIMARY KEY, applied_at timestamptz NOT NULL DEFAULT now());
ALTER TABLE public.gunny_progression_migrations ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON public.gunny_progression_migrations FROM PUBLIC,anon,authenticated;
LOCK TABLE public.profiles IN SHARE ROW EXCLUSIVE MODE;
DO $$ BEGIN
 INSERT INTO public.gunny_progression_migrations(epoch) VALUES(50) ON CONFLICT DO NOTHING;
 IF FOUND THEN UPDATE public.profiles SET experience=public.gunny_migrate_xp_hf50(experience); END IF;
END $$;

create or replace function public.gunny_test_cheat(p_user uuid,p_action integer,p_enabled boolean default false)
returns void language plpgsql security definer set search_path='' as $$
declare p public.profiles%rowtype;k integer;i integer;idx integer;
begin
 select * into strict p from public.profiles where id=p_user for update;
 if p_action=6 then update public.profiles set test_cheats=p_enabled,test_god=test_god and p_enabled where id=p_user;return;end if;
 if not p.test_cheats then raise exception 'Test cheats disabled';end if;
 case p_action
 when 0 then update public.profiles set stones=999999,craft_stones=array_fill(999999,array[4]),lucky_charms=999999,protection_charms=999999 where id=p_user;
 when 1 then
  for k in 0..6 loop for i in 0..9 loop
   if k in(0,2,3,6) and ((k=0 and (p.owned&(1<<i))<>0) or (k>0 and (p.wardrobe[p.gender*6+k]&(1<<i))<>0)) then
    idx:=case when k=0 then i+1 else 11+p.gender*60+(k-1)*10+i end;
    update public.profiles set forge_levels[idx]=15,forge_progress[idx]=0 where id=p_user;
   end if;
  end loop;end loop;
 when 2 then update public.profiles set experience=public.gunny_xp_for_level(70) where id=p_user;
 when 3 then update public.profiles set shopping_money=999999,coins=999999 where id=p_user;
 when 4 then update public.profiles set test_god=p_enabled where id=p_user;
 else raise exception 'Invalid test cheat';end case;
end;$$;

create or replace function public.gunny_gift_open_config(p_user uuid,p_type integer,p_key text,p_config jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare p public.profiles%rowtype;prior public.gunny_gift_receipts%rowtype;r jsonb;lv integer;stone integer;coin integer;card integer:=0;
begin
 if p_key is null or length(p_key) not between 1 and 120 or p_type is null or p_type not between 0 and 2 then raise exception 'Invalid gift request';end if;
 select * into strict p from public.profiles where id=p_user for update;
 select * into prior from public.gunny_gift_receipts where user_id=p_user and request_key=p_key;
 if found then if prior.item_type<>p_type then raise exception 'Gift payload mismatch';end if;return prior.result;end if;
 if p_type=0 then
  lv:=p.gift_level;if lv>70 or p.experience<public.gunny_xp_for_level(lv) then raise exception 'Not enough level for chest %',lv;end if;
  stone:=50+floor(random()*51)::integer;coin:=100*lv;
  update public.profiles set gift_level=gift_level+1,stones=least(999999,stones+stone),coins=least(999999,coins+coin) where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(1,coin),jsonb_build_array(2,stone));
  if lv<70 then r:=jsonb_build_array(jsonb_build_array(0,lv+1))||r;end if;
 elsif p_type=1 then
  if p.gift_bags<1 then raise exception 'No dungeon gift';end if;
  stone:=public.gunny_reward_roll(p_config,'stone');
  if random()<((p_config->>'vipChance')::integer/100.0) then card:=1+floor(random()*9)::integer;end if;
  if card>0 then
   if p.vip_cards[card]>=999999 then raise exception 'VIP card inventory full; gift not consumed';end if;
   p.vip_cards[card]:=p.vip_cards[card]+1;
  end if;
  update public.profiles set gift_bags=gift_bags-1,craft_stones[1]=least(999999,craft_stones[1]+stone),vip_cards=p.vip_cards where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(3,stone));
  if card>0 then r:=r||jsonb_build_array(jsonb_build_array(9+card,1));end if;
 else
  -- Defensive conversion for residual legacy items, including imported profiles.
  if p.vip_tickets<1 then raise exception 'No legacy VIP ticket';end if;
  if p.vip_cards[1]>=999999 then raise exception 'VIP card inventory full; ticket not consumed';end if;
  update public.profiles set vip_tickets=vip_tickets-1,vip_cards[1]=vip_cards[1]+1 where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(10,1));
 end if;
 r:=jsonb_build_object('rewards',r);insert into public.gunny_gift_receipts(user_id,request_key,item_type,result) values(p_user,p_key,p_type,r);return r;
end;$$;

create or replace function public.gunny_gift_open_exp(p_user uuid,p_type integer,p_key text)
returns jsonb language plpgsql security definer set search_path='' as $$
declare p public.profiles%rowtype;prior public.gunny_gift_receipts%rowtype;r jsonb;lv integer;stone integer;coin integer;card integer:=0;
begin
 if p_key is null or length(p_key) not between 1 and 120 or p_type is null or p_type not between 0 and 2 then raise exception 'Invalid gift request';end if;
 select * into strict p from public.profiles where id=p_user for update;
 select * into prior from public.gunny_gift_receipts where user_id=p_user and request_key=p_key;
 if found then if prior.item_type<>p_type then raise exception 'Gift payload mismatch';end if;return prior.result;end if;
 if p_type=0 then
  lv:=p.gift_level;if lv>70 or p.experience<public.gunny_xp_for_level(lv) then raise exception 'Not enough level for chest %',lv;end if;
  stone:=50+floor(random()*51)::integer;coin:=100*lv;
  update public.profiles set gift_level=gift_level+1,stones=least(999999,stones+stone),coins=least(999999,coins+coin) where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(1,coin),jsonb_build_array(2,stone));
  if lv<70 then r:=jsonb_build_array(jsonb_build_array(0,lv+1))||r;end if;
 elsif p_type=1 then
  if p.gift_bags<1 then raise exception 'No dungeon gift';end if;
  stone:=20+floor(random()*51)::integer;
  if random()<0.1 then card:=1+floor(random()*9)::integer;end if;
  if card>0 then
   if p.vip_cards[card]>=999999 then raise exception 'VIP card inventory full; gift not consumed';end if;
   p.vip_cards[card]:=p.vip_cards[card]+1;
  end if;
  update public.profiles set gift_bags=gift_bags-1,craft_stones[1]=least(999999,craft_stones[1]+stone),vip_cards=p.vip_cards where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(3,stone));
  if card>0 then r:=r||jsonb_build_array(jsonb_build_array(9+card,1));end if;
 else
  -- Defensive conversion for residual legacy items, including imported profiles.
  if p.vip_tickets<1 then raise exception 'No legacy VIP ticket';end if;
  if p.vip_cards[1]>=999999 then raise exception 'VIP card inventory full; ticket not consumed';end if;
  update public.profiles set vip_tickets=vip_tickets-1,vip_cards[1]=vip_cards[1]+1 where id=p_user;
  r:=jsonb_build_array(jsonb_build_array(10,1));
 end if;
 r:=jsonb_build_object('rewards',r);insert into public.gunny_gift_receipts(user_id,request_key,item_type,result) values(p_user,p_key,p_type,r);return r;
end;$$;

NOTIFY pgrst,'reload schema';
COMMIT;

-- HF51: expedition defaults; preserve historical receipts, admin legacy configuration and final boss grants.
BEGIN;
create table if not exists public.gunny_expedition_card_receipts(match_id uuid not null,user_id uuid not null,pick smallint not null,result jsonb not null,primary key(match_id,user_id,pick),foreign key(match_id,user_id,pick) references public.gunny780_card_rewards(match_id,user_id,pick) on delete cascade);
alter table public.gunny_expedition_card_receipts enable row level security;
revoke all on public.gunny_expedition_card_receipts from public,anon,authenticated;
create or replace function public.gunny_expedition_roll(cfg jsonb) returns jsonb language plpgsql volatile set search_path='' as $$
declare n integer:=floor(random()*100)::int; total integer:=0;i integer;k text;w text;t integer;a integer;
begin
 for i in 1..7 loop
  k:=case when i<=5 then 'stone'||i when i=6 then 'cardLucky' else 'cardProtect' end;
  w:=case when i<=5 then 'grade'||i else k||'Weight' end;
  total:=total+coalesce((cfg->>w)::int,0);
  if n<total then t:=case when i=1 then 1 when i<=5 then i+2 when i=6 then 2 else 10 end;a:=public.gunny_reward_roll(cfg,k);if a<1 then raise exception 'Invalid reward';end if;return jsonb_build_object('type',t,'amount',a);end if;
 end loop;raise exception 'Invalid card weights';
end;$$;
create or replace function public.gunny_claim_expedition_card(p_match uuid,p_user uuid,p_pick integer,p_card integer,p_config jsonb) returns jsonb language plpgsql security definer set search_path='' as $$
declare r jsonb; prior public.gunny780_card_rewards%rowtype; t integer;a integer;g integer;i integer; exact jsonb; oldgrade integer;oldstones integer;
begin
 perform 1 from public.match_results where id=p_match and room_kind in(3,4) for update;if not found then raise exception 'Invalid expedition';end if;
 select result into r from public.gunny_expedition_card_receipts where match_id=p_match and user_id=p_user and pick=p_pick;
 if found then if (r->>'card')::int<>p_card then raise exception 'Reward payload mismatch';end if;return r;end if;
 select * into prior from public.gunny780_card_rewards where match_id=p_match and user_id=p_user and pick=p_pick;
 if found then if prior.card<>p_card then raise exception 'Reward payload mismatch';end if;select grade into oldgrade from public.gunny_stone_receipts where match_id=p_match and user_id=p_user and pick=p_pick;return jsonb_build_object('card',prior.card,'pick',prior.pick,'type',case when coalesce(oldgrade,1)=1 then 1 else oldgrade+2 end,'amount',prior.stones);end if;
 r:=public.gunny_expedition_roll(p_config);t:=(r->>'type')::int;a:=(r->>'amount')::int;g:=case when t in(1,2,10) then 1 else t-2 end;
 exact:=p_config||jsonb_build_object('stoneMin',case when t in(2,10) then 1 else a end,'stoneMax',case when t in(2,10) then 1 else a end,'luckyChance',0,'protectChance',0);
 for i in 1..5 loop exact:=exact||jsonb_build_object('grade'||i,case when i=g then 100 else 0 end);end loop;
 select stones into strict oldstones from public.profiles where id=p_user for update;
 perform public.gunny_claim_dungeon_config(p_match,p_user,p_pick,p_card,0,exact);
 if t in(2,10) then update public.profiles set stones=oldstones,lucky_charms=least(999999,lucky_charms+case when t=2 then a else 0 end),protection_charms=least(999999,protection_charms+case when t=10 then a else 0 end) where id=p_user;end if;
 r:=r||jsonb_build_object('card',p_card,'pick',p_pick);insert into public.gunny_expedition_card_receipts values(p_match,p_user,p_pick,r);return r;
end;$$;
create or replace function public.gunny_tribal(p_action text,p_payload jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare
 m public.gunny_tribal_matches%rowtype;r public.gunny_tribal_rewards%rowtype;
 mid uuid;uid uuid;stage_no integer;diff integer;win integer;lo integer;hi integer;
 slot integer;pick_no integer;kind integer;amount integer;position integer;i integer;
 deck integer[]:=array_fill(0,array[18]);positions integer[];member jsonb;result jsonb;cfg jsonb;
begin
 if p_action is null or p_payload is null or jsonb_typeof(p_payload)<>'object' then raise exception 'Invalid tribal request';end if;
 if p_action='status' then return '{}'::jsonb;end if;
 if p_action='checkpoint' then
  insert into public.gunny_tribal_runs(id,stage,difficulty,turn,members,state)
   values((p_payload->>'run')::uuid,(p_payload->>'stage')::integer,(p_payload->>'difficulty')::integer,
    (p_payload->>'turn')::integer,p_payload->'members',p_payload->'state')
   on conflict(id) do update set stage=excluded.stage,difficulty=excluded.difficulty,turn=excluded.turn,
    members=excluded.members,state=excluded.state,updated_at=now()
   where (excluded.stage,excluded.turn)>=(gunny_tribal_runs.stage,gunny_tribal_runs.turn);
  return '{}'::jsonb;
 end if;
 if p_action='wing' then
  uid:=(p_payload->>'user')::uuid;
  perform 1 from public.profiles where id=uid and (not (p_payload->>'equip')::boolean or wings>0) for update;
  if not found then raise exception 'Item not owned';end if;
  update public.profiles set wing_equipped=(p_payload->>'equip')::boolean where id=uid;
  return '{}'::jsonb;
 end if;
 mid:=(p_payload->>'match')::uuid;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended('tribal:'||mid::text,0));
 if p_action='finish' then
  if exists(select 1 from public.gunny_tribal_matches where id=mid) then return '{}'::jsonb;end if;
  stage_no:=(p_payload->>'stage')::integer;diff:=(p_payload->>'difficulty')::integer;win:=(p_payload->>'winner')::integer;
  lo:=(p_payload->>'min')::integer;hi:=(p_payload->>'max')::integer;cfg:=p_payload->'config';
  if stage_no not between 1 and 4 or diff not between 0 and 2 or win not between 0 and 2
   or jsonb_array_length(p_payload->'players') not between 1 and 3 then raise exception 'Invalid tribal match';end if;
  if (select count(distinct x->>'id') from jsonb_array_elements(p_payload->'players') x)<>jsonb_array_length(p_payload->'players') then raise exception 'Duplicate player';end if;
  for member in select value from jsonb_array_elements(p_payload->'players') loop
   perform 1 from public.profiles where id=(member->>'id')::uuid for update;
   if not found or (member->>'team')::integer<>0 then raise exception 'Invalid tribal player';end if;
  end loop;
  if stage_no=4 and coalesce((cfg->>'cardMode')::int,0)<>1 then
   select array_agg(n order by random()) into positions from generate_series(1,18) n;
   position:=1;
   for i in 1..coalesce((cfg->>'luckyCards')::integer,case when diff=2 then 1 else 0 end) loop
    deck[positions[i]]:=2;
   end loop;
  end if;
  insert into public.gunny_tribal_matches(id,run_id,stage,difficulty,winner,players,deck,stone_min,stone_max,created_at,reward_config) values(mid,(p_payload->>'run')::uuid,stage_no,diff,win,p_payload->'players',deck,lo,hi,now(),cfg);
  for member in select value from jsonb_array_elements(p_payload->'players') loop
   update public.profiles set experience=least(2147483647::bigint,experience::bigint+case when win=0 then 150*(diff+1) else 50 end),
    coins=least(999999,coins+case when win=0 then 200*(diff+1) else 0 end),wins=wins+case when win=0 and stage_no=4 then 1 else 0 end
    where id=(member->>'id')::uuid;
  end loop;
  return '{}'::jsonb;
 end if;
 if p_action<>'claim' then raise exception 'Invalid tribal action';end if;
 uid:=(p_payload->>'user')::uuid;pick_no:=(p_payload->>'pick')::integer;slot:=(p_payload->>'card')::integer;
 select * into strict m from public.gunny_tribal_matches where id=mid for update;
 if m.winner<>0 or pick_no not between 0 and 1 or slot not between 0 and 17
  or not exists(select 1 from jsonb_array_elements(m.players) x where (x->>'id')::uuid=uid) then raise exception 'Invalid tribal reward';end if;
 select * into r from public.gunny_tribal_rewards where match_id=mid and user_id=uid and pick=pick_no;
 if found then if r.card<>slot then raise exception 'Reward payload mismatch';end if;return r.result;end if;
 if pick_no=1 and not exists(select 1 from public.gunny_tribal_rewards where match_id=mid and user_id=uid and pick=0) then raise exception 'Pick first card';end if;
 if exists(select 1 from public.gunny_tribal_rewards where match_id=mid and card=slot) then raise exception 'Card already taken';end if;
 cfg:=m.reward_config;
 if coalesce((cfg->>'cardMode')::int,0)=1 then
  result:=public.gunny_expedition_roll(cfg);kind:=(result->>'type')::int;amount:=(result->>'amount')::int;
  update public.profiles set stones=least(999999,stones+case when kind=1 then amount else 0 end),
   craft_stones=array[least(999999,craft_stones[1]+case when kind=4 then amount else 0 end),least(999999,craft_stones[2]+case when kind=5 then amount else 0 end),least(999999,craft_stones[3]+case when kind=6 then amount else 0 end),least(999999,craft_stones[4]+case when kind=7 then amount else 0 end)],
   lucky_charms=least(999999,lucky_charms+case when kind=2 then amount else 0 end),protection_charms=least(999999,protection_charms+case when kind=10 then amount else 0 end) where id=uid;
  result:=result||jsonb_build_object('card',slot,'pick',pick_no);insert into public.gunny_tribal_rewards values(mid,uid,pick_no,slot,result);return result;
 end if;
 kind:=m.deck[slot+1];amount:=case when kind=2 then case when cfg is null then 5+floor(random()*16)::integer else public.gunny_reward_roll(cfg,'lucky') end else 1 end;
 if kind=0 then kind:=case when cfg is null then public.gunny_stone_grade(m.difficulty,floor(random()*100)::integer) else public.gunny_reward_grade(cfg,floor(random()*100)::integer) end;kind:=case when kind=1 then 1 else kind+2 end;amount:=m.stone_min+floor(random()*(m.stone_max-m.stone_min+1))::integer;end if;
 update public.profiles set stones=least(999999,stones+case when kind=1 then amount else 0 end),
  craft_stones=case when kind>=4 then array[least(999999,craft_stones[1]+case when kind=4 then amount else 0 end),least(999999,craft_stones[2]+case when kind=5 then amount else 0 end),least(999999,craft_stones[3]+case when kind=6 then amount else 0 end),least(999999,craft_stones[4]+case when kind=7 then amount else 0 end)] else craft_stones end,
  lucky_charms=least(999999,lucky_charms+case when kind=2 then amount else case when random()*100<coalesce((cfg->>'luckyChance')::integer,100) then coalesce((cfg->>'luckyBase')::integer,1) else 0 end end),
  protection_charms=least(999999,protection_charms+case when cfg is not null and pick_no=0 and random()*100<coalesce((cfg->>'protectChance')::integer,100) then public.gunny_reward_roll(cfg,'protect') else 0 end),owned=owned|case when kind=3 then 256 else 0 end,
  vip_spears=least(999999,vip_spears+case when kind=3 then 1 else 0 end) where id=uid;
 result:=jsonb_build_object('card',slot,'type',kind,'amount',amount,'pick',pick_no);
 insert into public.gunny_tribal_rewards values(mid,uid,pick_no,slot,result);
 return result;
end $$;
revoke all on function public.gunny_expedition_roll(jsonb) from public,anon,authenticated;
grant execute on function public.gunny_expedition_roll(jsonb) to service_role;
revoke all on function public.gunny_claim_expedition_card(uuid,uuid,integer,integer,jsonb) from public,anon,authenticated;
grant execute on function public.gunny_claim_expedition_card(uuid,uuid,integer,integer,jsonb) to service_role;
notify pgrst,'reload schema';
COMMIT;

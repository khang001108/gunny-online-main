-- Quest progress and rewards: service-role only, atomic CAS and idempotent receipts.
begin;
create table if not exists public.gunny_quest_books(
 user_id uuid primary key references public.profiles(id) on delete cascade,
 revision integer not null default 0, state text not null default '', updated_at timestamptz not null default now()
);
create table if not exists public.gunny_quest_receipts(
 user_id uuid not null references public.profiles(id) on delete cascade,
 request_key text not null check(length(request_key) between 1 and 180), created_at timestamptz not null default now(),
 primary key(user_id,request_key)
);
create table if not exists public.gunny_quest_config(
 singleton boolean primary key default true check(singleton), revision integer not null default 0, config jsonb not null default '{}'::jsonb
);
insert into public.gunny_quest_config(singleton) values(true) on conflict do nothing;
alter table public.gunny_quest_books enable row level security;
alter table public.gunny_quest_receipts enable row level security;
alter table public.gunny_quest_config enable row level security;
revoke all on public.gunny_quest_books,public.gunny_quest_receipts,public.gunny_quest_config from public,anon,authenticated;
create or replace function public.gunny_quests(p_user uuid,p_op text,p_data jsonb default '{}'::jsonb)
returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare b public.gunny_quest_books%rowtype; c public.gunny_quest_config%rowtype;
 p public.profiles%rowtype; k text:=coalesce(p_data->>'key',''); r bigint[]; i integer; old bigint[];
begin
 if p_op in ('config-get','config-save') then
  select * into c from public.gunny_quest_config where singleton for update;
  if p_op='config-save' then
   if c.revision<>coalesce((p_data->>'revision')::integer,-1) then return jsonb_build_object('conflict',true);end if;
   if jsonb_typeof(p_data->'config')<>'object' or jsonb_array_length(p_data->'config'->'templates')<>45 then raise exception 'Invalid quest config';end if;
   if p_data->'config' ? 'custom' then
    if jsonb_typeof(p_data->'config'->'custom')<>'array' or jsonb_array_length(p_data->'config'->'custom')>32 then raise exception 'Invalid custom quests';end if;
   end if;
   update public.gunny_quest_config set config=p_data->'config',revision=revision+1 where singleton returning * into c;
  end if;
  return jsonb_build_object('revision',c.revision,'config',c.config);
 end if;
 if p_op not in ('load','commit') then raise exception 'Unknown quest operation';end if;
 insert into public.gunny_quest_books(user_id) values(p_user) on conflict do nothing;
 select * into b from public.gunny_quest_books where user_id=p_user for update;
 if exists(select 1 from public.gunny_quest_receipts where user_id=p_user and request_key=k) then
  return jsonb_build_object('duplicate',true,'revision',b.revision,'state',b.state);
 end if;
 if p_op='load' then return jsonb_build_object('revision',b.revision,'state',b.state);end if;
 if length(k) not between 1 and 180 or length(coalesce(p_data->>'state',''))>140000 then raise exception 'Invalid quest transaction';end if;
 if b.revision<>coalesce((p_data->>'revision')::integer,-1) then return jsonb_build_object('conflict',true);end if;
 if p_data ? 'reward' then
  if jsonb_typeof(p_data->'reward')<>'array' or jsonb_array_length(p_data->'reward') not in (11,12) then raise exception 'Invalid quest reward';end if;
  r:=array(select value::bigint from jsonb_array_elements_text(p_data->'reward'));
  if array_length(r,1)=11 then r:=array_append(r,0::bigint);end if;
  if not (0<=all(r) and 999999>=all(r)) then raise exception 'Invalid quest reward';end if;
  select * into strict p from public.profiles where id=p_user for update;
  old:=array[p.coins::bigint,p.experience::bigint,p.stones::bigint,p.craft_stones[1]::bigint,p.craft_stones[2]::bigint,p.craft_stones[3]::bigint,p.craft_stones[4]::bigint,p.lucky_charms::bigint,p.protection_charms::bigint,p.vip_cards[1]::bigint,p.gift_bags::bigint,p.shopping_money::bigint];
  for i in 1..12 loop
   if old[i]+r[i] > (case when i=2 then 2147483647 else 999999 end) then
    raise exception 'Quest inventory full';
   end if;
  end loop;
  update public.profiles set coins=coins+r[1],experience=experience+r[2],stones=stones+r[3],
   craft_stones[1]=craft_stones[1]+r[4],craft_stones[2]=craft_stones[2]+r[5],craft_stones[3]=craft_stones[3]+r[6],craft_stones[4]=craft_stones[4]+r[7],
   lucky_charms=lucky_charms+r[8],protection_charms=protection_charms+r[9],vip_cards[1]=vip_cards[1]+r[10],gift_bags=gift_bags+r[11],shopping_money=shopping_money+r[12] where id=p_user;
 end if;
 update public.gunny_quest_books set revision=revision+1,state=p_data->>'state',updated_at=now() where user_id=p_user returning * into b;
 if k not like 'view:%' then insert into public.gunny_quest_receipts(user_id,request_key) values(p_user,k);end if;
 return jsonb_build_object('revision',b.revision,'state',b.state);
end $$;
revoke all on function public.gunny_quests(uuid,text,jsonb) from public,anon,authenticated;
grant execute on function public.gunny_quests(uuid,text,jsonb) to service_role;
grant select on public.gunny_craft_receipts to service_role;
commit;
notify pgrst,'reload schema';

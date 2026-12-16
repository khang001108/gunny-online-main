-- Preserve equipment while toggling only costume visibility. Apply before new backend.
BEGIN;
ALTER TABLE public.profiles DROP CONSTRAINT IF EXISTS gunny_worn_mask_valid;
ALTER TABLE public.profiles ADD CONSTRAINT gunny_worn_mask_valid CHECK(worn_mask BETWEEN 0 AND 255 AND (custom_look OR (worn_mask&2)<>0));
create or replace function public.gunny_equip(p_user uuid,p_kind integer,p_item integer) returns void language plpgsql security definer set search_path='' as $$
declare sex integer;owned_mask integer;ward integer[];parts integer[];mask integer;weapon integer;skin_id integer; custom_flag boolean;
begin
 if p_kind=8 then
  if p_item is null or p_item not in (0,1) then raise exception 'Invalid costume visibility';end if;
  update public.profiles set custom_look=(p_item=0) where id=p_user and (worn_mask&2)<>0;
  if not found then raise exception 'Costume not equipped';end if;
  return;
 end if;
 if p_kind is null or p_kind not between 0 and 7 or p_item is null or p_item < -1 or p_item > (case when p_kind=1 then 15 when p_kind=7 then (case when (select gender from public.profiles where id=p_user)=0 then 20 else 22 end) when p_kind=0 then 19 when p_kind=2 and (select gender from public.profiles where id=p_user)=0 then 51 when p_kind=2 and (select gender from public.profiles where id=p_user)=1 then 50 when p_kind=3 then 36 when p_kind=5 then (case when (select gender from public.profiles where id=p_user)=0 then 30 else 27 end) when p_kind=4 then (case when (select gender from public.profiles where id=p_user)=0 then 31 else 26 end) when p_kind=6 and (select gender from public.profiles where id=p_user)=0 then 29 when p_kind=6 and (select gender from public.profiles where id=p_user)=1 then 31 else 9 end) then raise exception 'Invalid equipment';end if;
 select gender,owned,wardrobe,look,worn_mask,equipped,skin,custom_look into strict sex,owned_mask,ward,parts,mask,weapon,skin_id,custom_flag from public.profiles where id=p_user for update;
 if p_item>=0 then
  if p_kind=0 then if p_item=6 or (owned_mask&(1<<p_item))=0 then raise exception 'Item not owned';end if;weapon:=p_item;
  else if not (case when p_kind=1 and p_item>=10 then public.gunny_has_male_suit((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=7 then public.gunny_has_female_face((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=5 then public.gunny_has_female_eyes((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=4 then public.gunny_has_female_hair((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=1 then public.gunny_has_male_suit((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=7 then public.gunny_has_male_face((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=2 then public.gunny_has_male_cloth((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=3 then public.gunny_has_male_hat((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=6 then public.gunny_has_male_glass((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=4 then public.gunny_has_male_hair((select p from public.profiles p where id=p_user),p_item) when sex=0 and p_kind=5 then public.gunny_has_male_eyes((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=2 then public.gunny_has_female_cloth((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=3 then public.gunny_has_female_hat((select p from public.profiles p where id=p_user),p_item) when sex=1 and p_kind=6 then public.gunny_has_female_glass((select p from public.profiles p where id=p_user),p_item) else (ward[sex*6+p_kind]&(1<<p_item))<>0 end) then raise exception 'Item not owned';end if;if p_kind=1 then skin_id:=p_item;else parts[p_kind-1]:=p_item;end if;end if;
 end if;
 if p_item<0 then mask:=mask & ~(1<<p_kind);
 else mask:=mask|(1<<p_kind);end if;
 if (mask&2)=0 then custom_flag:=true;elsif p_kind=1 and p_item>=0 then custom_flag:=false;end if;
 update public.profiles set equipped=weapon,skin=skin_id,look=parts,worn_mask=mask,custom_look=custom_flag where id=p_user;
end;$$;
REVOKE ALL ON FUNCTION public.gunny_equip(uuid,integer,integer) FROM public,anon,authenticated;
GRANT EXECUTE ON FUNCTION public.gunny_equip(uuid,integer,integer) TO service_role;
NOTIFY pgrst, 'reload schema';
COMMIT;

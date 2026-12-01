import {masterSql,supabaseFixture} from './sql-harness.mjs';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite();let checks=0;const user='11111111-1111-4111-8111-111111111111';
const ok=(v,m)=>{assert.ok(v,m);checks++;};
const bad=async action=>{await assert.rejects(action);checks++;};
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query('insert into auth.users(id,email)values($1,$2)',[user,'feature@local.test']);await db.query('update public.profiles set owned=1,equipped=0,worn_mask=1,custom_look=true,coins=0,shopping_money=5000,experience=0,stones=0 where id=$1',[user]);
 await db.exec(masterSql());ok(true,'Current one-file schema replays');
 const profile=async()=>(await db.query('select * from public.profiles where id=$1',[user])).rows[0];
 await db.query('select public.gunny_checkout($1,0,$2::int[])',[user,[31744,0,0,0,0,0,0]]);
 let p=await profile();ok(p.owned===31745&&p.shopping_money===3770,'Five shop items granted at correct prices');
 await db.query('select public.gunny_checkout($1,0,$2::int[])',[user,[31744,0,0,0,0,0,0]]);ok((await profile()).shopping_money===3770,'Checkout retry cannot charge owned items');
 for(let w=10;w<=14;w++){await db.query('select public.gunny_equip($1,0,$2)',[user,w]);ok((await profile()).equipped===w,'New shop weapon equips');}
 for(let w=15;w<=19;w++){
  await bad(()=>db.query('select public.gunny_buy_weapon($1,$2)',[user,w]));
  await bad(()=>db.query('select public.gunny_checkout($1,0,$2::int[])',[user,[1<<w,0,0,0,0,0,0]]));
  await bad(()=>db.query('select public.gunny_equip($1,0,$2)',[user,w]));
 }
 const rpc=async data=>(await db.query("select public.gunny_quests($1,'commit',$2::jsonb) as v",[user,JSON.stringify(data)])).rows[0].v;
 for(let slot=99;slot<=103;slot++){
  const unlocks=1<<(slot-99+15),req={key:`claim:${slot}:0:0`,revision:slot-99,state:`claimed-${slot}`,unlocks};
  const b=await rpc(req);ok(b.revision===slot-98&&((await profile()).owned&unlocks)!==0,'Claim atomically persists weapon');
  ok((await rpc(req)).duplicate,'Duplicate claim remains idempotent');
  await db.query('select public.gunny_equip($1,0,$2)',[user,slot-99+15]);ok((await profile()).equipped===slot-99+15,'Reward equips immediately');
 }
 await bad(()=>rpc({key:'view:tampered',revision:5,state:'bad',unlocks:32768}));
 await bad(()=>rpc({key:'claim:99:0:1',revision:5,state:'bad',unlocks:65536}));
 let layout=Array(475).fill(-1);for(let w=10;w<=19;w++)layout[w-10]=w+60;
 await db.query('select public.gunny_bag_layout($1,$2::int[])',[user,layout]);assert.deepEqual((await profile()).bag_layout,layout);checks++;
 layout[10]=layout[0];await bad(()=>db.query('select public.gunny_bag_layout($1,$2::int[])',[user,layout]));
 ok((await profile()).coins===0&&(await profile()).experience===0,'Weapon unlocks do not mutate other rewards');
 console.log(`PASS WeaponAchievementSqlCheck: ${checks} PostgreSQL checks`);
}finally{await db.close();}

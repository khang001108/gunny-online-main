import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite();let checks=0;const ok=(v,m)=>{assert.ok(v,m);checks++;};
const user='11111111-1111-4111-8111-111111111111';
try {
 await db.exec(`create role anon;create role authenticated;create role service_role;
 create table public.profiles(id uuid primary key,coins integer not null default 0,experience integer not null default 0,stones integer not null default 0,craft_stones integer[] not null default '{0,0,0,0}',lucky_charms integer not null default 0,protection_charms integer not null default 0,vip_cards integer[] not null default array_fill(0,array[13]),gift_bags integer not null default 0);
 create table public.gunny_craft_receipts(request_key text);
 insert into public.profiles(id)values('${user}');`);
 const sql=readFileSync(new URL('../../supabase/migrations/202611290001_quests.sql',import.meta.url),'utf8');
 // Reproduce the reported parser error, then validate the corrected function on PostgreSQL.
 const broken=sql.replace('(case when i=2 then 2147483647 else 999999 end)','case when i=2 then 2147483647 else 999999 end');
 await assert.rejects(db.exec(broken),e=>e.code==='42601');checks++;await db.exec('rollback');
 await db.exec(sql);ok(true,'Migration compiles on PostgreSQL');
 const rpc=async(op,data={})=>(await db.query('select public.gunny_quests($1::uuid,$2,$3::jsonb) as value',[user,op,JSON.stringify(data)])).rows[0].value;
 let b=await rpc('load');ok(b.revision===0&&b.state==='','New ledger');
 let config=await rpc('config-get');ok(config.revision===0,'Initial config');
 config=await rpc('config-save',{revision:0,config:{templates:Array.from({length:45},(_,id)=>({id}))}});ok(config.revision===1,'Config revision');ok((await rpc('config-save',{revision:0,config:{}})).conflict,'Config CAS');
 const reward=[150,100,2,3,4,5,6,1,2,3,4];b=await rpc('commit',{key:'claim:test',revision:0,state:'one',reward});ok(b.revision===1&&b.state==='one','Claim commit');
 const profile=async()=>(await db.query('select * from public.profiles where id=$1',[user])).rows[0];let p=await profile();ok(p.coins===150&&p.experience===100&&p.stones===2,'Wallet and base stone');assert.deepEqual(p.craft_stones,[3,4,5,6]);checks++;ok(p.lucky_charms===1&&p.protection_charms===2&&p.vip_cards[0]===3&&p.gift_bags===4,'All reward slots');
 ok((await rpc('commit',{key:'claim:test',revision:0,state:'wrong',reward})).duplicate,'Claim retry receipt');ok((await profile()).coins===150,'Retry cannot pay twice');
 ok((await rpc('commit',{key:'stale',revision:0,state:'wrong'})).conflict,'State CAS');
 await db.query('update public.profiles set coins=999999 where id=$1',[user]);await assert.rejects(rpc('commit',{key:'claim:full',revision:1,state:'full',reward:[1,0,0,0,0,0,0,0,0,0,0]}),/Quest inventory full/);checks++;
 ok((await rpc('load')).state==='one','Full-wallet failure rolls back state');ok((await db.query("select count(*)::integer n from public.gunny_quest_receipts where request_key='claim:full'")).rows[0].n===0,'Full-wallet failure writes no receipt');
 await db.query('update public.profiles set coins=0 where id=$1',[user]);await rpc('commit',{key:'claim:full',revision:1,state:'two',reward:[1,0,0,0,0,0,0,0,0,0,0]});ok((await profile()).coins===1,'Retry after making room succeeds');
 await db.query('update public.profiles set experience=2147483647 where id=$1',[user]);await assert.rejects(rpc('commit',{key:'exp:full',revision:2,state:'bad',reward:[0,1,0,0,0,0,0,0,0,0,0]}),/Quest inventory full/);checks++;ok((await profile()).experience===2147483647,'EXP integer boundary preserved');
 await db.exec(sql);ok((await rpc('load')).state==='two','Migration rerun retains progress');
 await db.exec('set role authenticated');await assert.rejects(rpc('load'),e=>e.code==='42501');checks++;await db.exec('reset role');
 await db.exec('set role anon');await assert.rejects(rpc('load'),e=>e.code==='42501');checks++;await db.exec('reset role');
 console.log(`PASS QuestSqlCheck: ${checks} PostgreSQL checks`);
} finally {await db.close();}

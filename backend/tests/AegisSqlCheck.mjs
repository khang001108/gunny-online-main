import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {masterSql,supabaseFixture} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite();let checks=0;const ok=(v,m)=>{assert.ok(v,m);checks++;};
const id='78787878-7878-4787-8787-787878787878';
try{
 await supabaseFixture(db);await db.exec(masterSql());
 await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,'aegis@local.test','{}',now())",[id]);
 await db.query('update profiles set shopping_money=5000,gift_bags=5000 where id=$1',[id]);
 const profile=async()=>(await db.query('select angel_counts,shopping_money,gift_bags,craft_stones,vip_cards from profiles where id=$1',[id])).rows[0];
 const gift=async(q,key,type=1)=>(await db.query("select gunny_gift_open_many($1,$2,$3,$4,'{\"stoneMin\":20,\"stoneMax\":70,\"vipChance\":0}') r",[id,type,q,key])).rows[0].r;
 await assert.rejects(()=>db.query("select gunny_angels($1,'buy',8,'cannot-buy',1)",[id]));checks++;
 let p=await profile();ok(p.shopping_money===5000&&p.angel_counts.length===9&&p.angel_counts[8]===0,'Aegis has no shop purchase, even with money');
 let drops=0,total=0;
 await db.query('select setseed(0.177)');
 for(let i=0;i<200;i++){
  const r=await gift(1,'one-'+i);const shield=r.rewards.find(x=>x[0]===19);
  if(shield){ok(shield[1]>=5&&shield[1]<=10,'one chest drops 5-10');drops++;total+=shield[1];}
  const before=await profile();assert.deepEqual(await gift(1,'one-'+i),r);assert.deepEqual(await profile(),before);checks++;
 }
 ok(drops>=20&&drops<=65,'independent chest rolls near 20 percent');p=await profile();ok(p.angel_counts[8]===total&&p.gift_bags===4800,'exact inventory and gift debit');
 const r=await gift(1000,'bulk');const amount=r.rewards.find(x=>x[0]===19)?.[1]||0;ok(amount>700&&amount<2300,'bulk rolls each bag instead of one roll for whole batch');
 p=await profile();ok(p.angel_counts[8]===total+amount&&p.gift_bags===3800,'bulk rewards atomically credited');assert.deepEqual(await gift(1000,'bulk'),r);assert.deepEqual(await profile(),p);checks++;
 await assert.rejects(()=>gift(999,'bulk'));checks++;
 const use=()=>db.query("select gunny_angels($1,'consume',8,'one-use',1)",[id]);await use();await use();ok((await profile()).angel_counts[8]===p.angel_counts[8]-1,'Aegis consumed once on retry');
 await db.query('update profiles set vip_tickets=1 where id=$1',[id]);p=await profile();const vip=await gift(1,'vip',2);ok(!vip.rewards.some(x=>x[0]===19)&&(await profile()).angel_counts[8]===p.angel_counts[8],'VIP ticket never drops Aegis');
 await db.query('update profiles set angel_counts[9]=999999 where id=$1',[id]);let rejected=false;
 for(let i=0;i<50&&!rejected;i++){const before=await profile();try{await gift(1,'full-'+i);}catch(e){rejected=true;assert.deepEqual(await profile(),before);checks++;}}
 ok(rejected,'full stock rejects winning roll without consuming gift or other rewards');
 p=await profile();await db.exec(masterSql());assert.deepEqual(await profile(),p);checks++;
 await db.exec('alter table profiles drop constraint profiles_angel_counts_check');await db.query('update profiles set angel_counts=array[1,2,3,4,5,6,7,8] where id=$1',[id]);await db.exec(masterSql());assert.deepEqual((await profile()).angel_counts,[1,2,3,4,5,6,7,8,0]);checks++;
 console.log(`PASS AegisSqlCheck: ${checks} checks; ${drops}/200 single-chest drops`);
}finally{await db.close();}

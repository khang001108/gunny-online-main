import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {masterSql,supabaseFixture,snapshot} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite(),user='78787878-7878-4787-8787-787878787878';let checks=0;
const ok=(b,m)=>{assert.ok(b,m);checks++;};
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,$2,'{\"account_type\":\"virtual\"}',now())",[user,'combat@local.test']);await db.query('insert into gunny_account_admin(user_id,retention_since)values($1,now())',[user]);
 const rpc=async(op,data={})=>(await db.query('select public.gunny_quests($1,$2,$3::jsonb) value',[user,op,JSON.stringify(data)])).rows[0].value;
 const row=async()=>(await db.query('select * from gunny_quest_books where user_id=$1',[user])).rows[0];
 let b=await rpc('load');await rpc('commit',{key:'match:one',revision:b.revision,state:'book7',combat_titles:[1,2,3,4,5,6]});
 assert.deepEqual((await row()).combat_titles,[1,2,3,4,5,6]);checks++;
 const duplicate=await rpc('commit',{key:'match:one',revision:0,state:'bad',combat_titles:[9,9,9,9,9,9]});ok(duplicate.duplicate,'Match retry cannot double count');
 ok((await rpc('commit',{key:'stale',revision:0,state:'bad',combat_titles:[9,9,9,9,9,9]})).conflict,'CAS protects totals');
 for(const invalid of [[0,2,3,4,5,6],[-1,2,3,4,5,6],[1,2,3,4,5],[1.5,2,3,4,5,6],[1000000001,2,3,4,5,6]]){
  await assert.rejects(rpc('commit',{key:'bad:'+checks,revision:1,state:'bad',combat_titles:invalid,reward:[10,0,0,0,0,0,0,0,0,0,0,0]}));checks++;
  ok((await row()).revision===1&&(await row()).state==='book7','Invalid counter transaction rolls back entirely');
 }
 const before=await snapshot(db);await db.exec(masterSql());assert.deepEqual(await snapshot(db),before);checks++;
 await db.exec('set role authenticated');await assert.rejects(db.query('select public.gunny_quests($1,$2,$3::jsonb)',[user,'commit','{}']));checks++;await db.exec('reset role');
 console.log(`PASS BattleAchievementsSqlCheck: ${checks} checks; durable counters, receipts, rollback, replay and permissions`);
}finally{await db.close();}

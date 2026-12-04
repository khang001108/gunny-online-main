import assert from 'node:assert/strict';import {createRequire} from 'node:module';
import {masterSql,supabaseFixture} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');const db=new PGlite();let checks=0;
const id='79797979-7979-4797-8797-797979797979';const ok=(v,m)=>{assert.ok(v,m);checks++;};
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at) values($1,'cheat-items@local.test','{}',now())",[id]);
 const call=(action,on=true)=>db.query('select gunny_test_cheat($1,$2,$3)',[id,action,on]);const row=async()=>(await db.query('select angel_counts,shopping_money,coins,experience from profiles where id=$1',[id])).rows[0];
 const initial=await row();await assert.rejects(()=>call(11));assert.deepEqual(await row(),initial);checks++;
 await call(6);await db.query('update profiles set angel_counts=array[5000,5,7,8,9,10,11,12,13],shopping_money=1234 where id=$1',[id]);await call(11);let p=await row();assert.deepEqual(p.angel_counts,[5000,999,999,999,999,999,999,999,999]);checks++;
 ok(p.shopping_money===1234&&p.coins===initial.coins&&p.experience===initial.experience,'item cheat changes only authorized consumable stock');
 await call(11);assert.deepEqual(await row(),p);checks++;
 await call(6,false);await assert.rejects(()=>call(11));assert.deepEqual(await row(),p);checks++;
 ok((await db.query("select has_function_privilege('anon','public.gunny_test_cheat(uuid,integer,boolean)','EXECUTE') allowed")).rows[0].allowed===false,'ordinary client cannot call admin cheat RPC');
 await db.exec(masterSql());assert.deepEqual(await row(),p);checks++;
 console.log('PASS ConsumableCheatSqlCheck:',checks,'checks');
}finally{await db.close();}

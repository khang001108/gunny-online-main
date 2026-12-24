import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {masterSql,supabaseFixture} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite(),id='45454545-4545-4545-8545-454545454545';let checks=0;
try{
 await supabaseFixture(db);await db.exec(masterSql());
 await db.query("insert into auth.users(id,email)values($1,'fragment@local.test')",[id]);
 await db.query('update public.profiles set coins=100,shopping_money=1000 where id=$1',[id]);
 const profile=async()=>(await db.query('select * from public.profiles where id=$1',[id])).rows[0];
 const state='000000040000001b'+'0'.repeat(2704);
 const commit=async(revision,key)=>(await db.query('select public.gunny_pet_commit($1,$2,1000,1000,0,$3,$4,$5) value',[id,revision,state,key,'fragmentexchange:0:0:1'])).rows[0].value;
 let p=await profile();assert.equal((await commit(p.pet_revision,'exchange')).committed,true);checks++;
 assert.equal((await profile()).coins,900);assert.equal((await profile()).shopping_money,1000);checks+=2;
 assert.equal((await commit(p.pet_revision,'exchange')).replayed,true);assert.equal((await profile()).coins,900);checks+=2;
 await db.query('update public.profiles set coins=999999 where id=$1',[id]);p=await profile();
 await assert.rejects(()=>commit(p.pet_revision,'full'));assert.equal((await profile()).pet_revision,p.pet_revision);checks+=2;
 await db.exec(masterSql());assert.equal((await profile()).coins,999999);assert.equal((await profile()).pet_state,state);checks+=2;
 console.log(`PASS PetFragmentSqlCheck: ${checks} checks`);
}finally{await db.close();}

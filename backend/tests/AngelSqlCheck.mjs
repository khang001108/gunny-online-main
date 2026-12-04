import assert from 'node:assert/strict';import {createRequire} from 'node:module';import {masterSql,supabaseFixture} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');const db=new PGlite();let checks=0;const ok=(v,m)=>{assert.ok(v,m);checks++;};const id='75757575-7575-4575-8575-757575757575';
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,'angels@local.test','{}',now())",[id]);await db.query('update profiles set shopping_money=10000 where id=$1',[id]);
 const call=(op,item,key,q=1)=>db.query('select public.gunny_angels($1,$2,$3,$4,$5) r',[id,op,item,key,q]);const profile=async()=>(await db.query('select shopping_money,angel_counts from profiles where id=$1',[id])).rows[0];
 for(let i=0;i<8;i++){await call('buy',i,'buy:'+i);await call('buy',i,'buy:'+i);}
 let p=await profile();ok(p.shopping_money===9500&&p.angel_counts.slice(0,8).every(n=>n===1)&&p.angel_counts[8]===0,'agreed prices and replay-safe purchase');
 for(let i=0;i<8;i++){await call('consume',i,'shot:'+i);await call('consume',i,'shot:'+i);}
 p=await profile();ok(p.shopping_money===9500&&p.angel_counts.every(n=>n===0),'one debit per actual shot even after retry');
 await assert.rejects(()=>call('consume',0,'empty'));checks++;await assert.rejects(()=>call('buy',-1,'invalid'));checks++;await assert.rejects(()=>call('buy',2,'shot:0'));checks++;
 await db.query('update profiles set shopping_money=99 where id=$1',[id]);await assert.rejects(()=>call('buy',3,'poor'));checks++;ok((await profile()).shopping_money===99,'failed purchase preserves wallet');
 await db.query('update profiles set shopping_money=4000 where id=$1',[id]);await call('buy',3,'revive');const before=await profile();await db.exec(masterSql());assert.deepEqual(await profile(),before);checks++;
 await assert.rejects(()=>db.query('update profiles set angel_counts=array[-1,0,0,0] where id=$1',[id]));checks++;await assert.rejects(()=>db.query('update profiles set angel_counts=array[0,null,0,0] where id=$1',[id]));checks++;
 ok((await db.query("select has_function_privilege('anon','public.gunny_angels(uuid,text,integer,text,integer)','EXECUTE') allowed")).rows[0].allowed===false,'clients cannot call money/consumption RPC directly');
 await call('buy',6,'bulk-nuclear',10);const bulk=await profile();ok(bulk.angel_counts[6]===10,'bulk stock granted');await call('buy',6,'bulk-nuclear',10);assert.deepEqual(await profile(),bulk);checks++;
 await assert.rejects(()=>call('buy',6,'bulk-nuclear',11));checks++;await assert.rejects(()=>call('buy',6,'zero',0));checks++;await assert.rejects(()=>call('buy',6,'huge',1001));checks++;
 await db.exec('alter table profiles drop constraint profiles_angel_counts_check');await db.query('update profiles set angel_counts=array[2,3,4,5] where id=$1',[id]);const wallet=(await profile()).shopping_money;await db.exec(masterSql());p=await profile();assert.deepEqual(p.angel_counts,[2,3,4,5,0,0,0,0,0]);ok(p.shopping_money===wallet,'four-slot migration preserves old stock and wallet');
 console.log('PASS AngelSqlCheck:',checks,'checks');
}finally{await db.close();}

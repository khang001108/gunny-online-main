import assert from 'node:assert/strict';import {createRequire} from 'node:module';import {readFileSync} from 'node:fs';import {masterSql,supabaseFixture,snapshot} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');const db=new PGlite();let checks=0;
const ok=(v,m)=>{assert.ok(v,m);checks++;},id='e7e7e7e7-e7e7-47e7-87e7-e7e7e7e7e7e7';
const payload=(item,quantity=1,slot=-1,rank=0,grade=1,stones=1,lucky=0,protect=false)=>({item,quantity,slot,rank,grade,stones,lucky,protect});
const call=async(op,data,key)=>(await db.query('select public.gunny_jewelry_do($1,$2,$3::jsonb,$4) r',[id,op,JSON.stringify(data),key])).rows[0].r;
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,'jewelry@sql.test','{\"account_type\":\"virtual\"}',now())",[id]);await db.query('insert into gunny_account_admin(user_id,retention_since)values($1,now())',[id]);await db.query("update profiles set shopping_money=999999,stones=10,craft_stones='{10,10,10,10}',lucky_charms=10,protection_charms=10,forge_supplies='{10,10,10,10,10,10,10}' where id=$1",[id]);
 const items=JSON.parse(readFileSync(new URL('../../client/source-assets/jewelry/catalog.json',import.meta.url),'utf8')).items;
 for(const item of items){const row=(await db.query('select public.gunny_jewelry_item($1) r',[Number(item.TemplateID)])).rows[0].r;ok(row.price===item.price&&row.cat===item.category,'matching source catalog and prices');}
 const buy=payload(9002,2);ok((await call('buy',buy,'buy')).bought===2,'buy two real copies');
 let p=(await db.query('select * from profiles where id=$1',[id])).rows[0];const money=p.shopping_money;ok(p.jewelry_items[0]===9002&&p.jewelry_items[1]===9002&&p.jewelry_items[2]===0,'two stable instance slots');
 ok((await call('buy',buy,'buy')).replayed,'lost response replay');ok((await db.query('select shopping_money m from profiles where id=$1',[id])).rows[0].m===money,'replay does not charge twice');
 ok((await call('buy',payload(9003),'buy')).rejected,'same receipt different payload rejected');
 await call('equip',payload(0,1,0),'equip0');await call('equip',payload(1,1,1),'equip1');
 p=(await db.query('select * from profiles where id=$1',[id])).rows[0];assert.deepEqual(p.jewelry_equipped,[0,1,-1,-1,-1]);checks++;
 ok((await call('equip',payload(0,1,4),'wrong')).rejected,'ring cannot enter necklace slot');
 await call('equip',payload(0,1,1),'move');assert.deepEqual((await db.query('select jewelry_equipped e from profiles where id=$1',[id])).rows[0].e,[-1,0,-1,-1,-1]);checks++;
 const forge=payload(0,1,-1,0,5,3,40,true),result=await call('forge',forge,'forge');
 ok(result.success&&result.rank===1,'grade five 3 stones guarantees source chance at +0');
 p=(await db.query('select * from profiles where id=$1',[id])).rows[0];
 ok(p.jewelry_ranks[0]===1&&p.craft_stones[3]===7&&p.lucky_charms===9&&p.protection_charms===9&&p.forge_supplies[5]===9,'ranks and all materials commit together');
 await call('forge',forge,'forge');assert.deepEqual((await db.query('select * from profiles where id=$1',[id])).rows[0],p);checks++;
 ok((await call('forge',forge,'stale')).rejected,'stale expected rank rejected');ok((await call('buy',payload(1234567),'unknown')).rejected,'unknown source ID rejected');
 const full=await snapshot(db);await db.exec(masterSql());assert.deepEqual(await snapshot(db),full);checks++;
 await db.exec('set role authenticated');await assert.rejects(()=>call('buy',payload(9002),'injected'));checks++;await db.exec('reset role');
 console.log('PASS JewelrySqlCheck: '+checks+' checks');
}finally{await db.close();}

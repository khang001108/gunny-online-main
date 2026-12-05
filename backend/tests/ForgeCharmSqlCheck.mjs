import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {masterSql,supabaseFixture,snapshot} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite(),id='68686868-6868-4686-8686-686868686868';let checks=0;
const ok=(v,m)=>{assert.ok(v,m);checks++;},get=async()=>(await db.query('select * from profiles where id=$1',[id])).rows[0];
const craft=(op,p,key,roll=0)=>db.query('select gunny_crafting($1,$2,$3::jsonb,$4,$5)',[id,op,JSON.stringify(p),key,roll]);
const bad=async fn=>{const before=await snapshot(db);await assert.rejects(fn);assert.deepEqual(await snapshot(db),before);checks++;};
const forge=(rank,percent)=>({sex:0,kind:0,item:0,rank,grade:1,quantity:1,lucky:true,protect:false,luckyPercent:percent});
try{
 await supabaseFixture(db);await db.exec(masterSql());await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,'split@local.test','{\"account_type\":\"virtual\"}',now())",[id]);
 // Recreate populated old five-slot data, then run the real single SQL upgrade.
 await db.exec('alter table profiles drop constraint gunny_forge_supplies_valid');
 await db.query("update profiles set forge_supplies='{11,22,33,44,55}',lucky_charms=7,coins=1234,shopping_money=4321 where id=$1",[id]);
 await db.exec('alter table profiles alter column forge_supplies set default array_fill(0,array[5]);alter table profiles add constraint gunny_forge_supplies_valid check(cardinality(forge_supplies)=5)');
 await db.exec(masterSql());let p=await get();assert.deepEqual(p.forge_supplies,[11,22,33,44,55,0,0]);checks++;
 ok(p.lucky_charms===7&&p.coins===1234&&p.shopping_money===4321,'Upgrade preserves stock and both wallets');
 let before=await snapshot(db);await db.exec(masterSql());assert.deepEqual(await snapshot(db),before);checks++;
 await db.query('update profiles set owned=1,shopping_money=5000,coins=10000,stones=20,forge_levels[1]=2 where id=$1',[id]);
 await craft('supplybuy',{material:5,quantity:2,price:150},'red15');await craft('supplybuy',{material:6,quantity:2,price:200},'gold25');await craft('buy',{material:5,quantity:2},'red25');p=await get();
 ok(p.shopping_money===3700&&p.forge_supplies[5]===2&&p.forge_supplies[6]===2&&p.lucky_charms===9,'Distinct purchases match memory implementation');
 await craft('forge',forge(2,15),'use-red15',4599);p=await get();ok(p.forge_levels[0]===3&&p.stones===19&&p.forge_supplies[5]===1&&p.forge_supplies[6]===2&&p.lucky_charms===9,'Red15 threshold and stock isolation');
 before=await snapshot(db);await craft('forge',forge(2,15),'use-red15',9999);assert.deepEqual(await snapshot(db),before);checks++;
 await db.query('update profiles set forge_levels[1]=2 where id=$1',[id]);await craft('forge',forge(2,15),'red15-edge',4600);p=await get();ok(p.forge_levels[0]===2&&p.forge_supplies[5]===0,'Red15 does not round 46% into a larger success window');
 await craft('forge',forge(2,25),'use-red25',4999);p=await get();ok(p.forge_levels[0]===3&&p.lucky_charms===8&&p.forge_supplies[6]===2,'Red25 threshold and stock isolation');
 await bad(()=>craft('forge',forge(3,15),'missing-red15'));await bad(()=>craft('forge',{...forge(3,15),lucky:false},'mismatched-ticket'));
 await db.query("update profiles set craft_stones='{10,0,0,0}' where id=$1",[id]);const gold={grade:2,quantity:1,charm:5,rate:9000,fee:1000};await craft('fusion2',gold,'use-gold',1);p=await get();
 ok(p.craft_stones[0]===6&&p.craft_stones[1]===1&&p.forge_supplies[6]===1&&p.lucky_charms===8,'Gold fusion consumes its own stock');
 for(let type=1;type<=4;type++){await bad(()=>craft('supplybuy',{material:type,quantity:1,price:50},'retired-buy'+type));await bad(()=>craft('fusion2',{...gold,charm:type},'retired-use'+type,1));}
 p=await get();assert.deepEqual(p.forge_supplies.slice(1,5),[22,33,44,55]);checks++;
 await db.query('update profiles set forge_supplies[7]=0 where id=$1',[id]);await bad(()=>craft('fusion2',gold,'missing-gold',1));
 // Previously accepted retired-charm transactions can still be retried safely.
 const old={grade:2,quantity:1,charm:2,rate:9000,fee:1000};await db.query("insert into gunny_craft_receipts(request_key,user_id,action,payload,roll)values('legacy-retry',$1,'fusion2',$2::jsonb,1)",[id,JSON.stringify(old)]);
 before=await snapshot(db);await craft('fusion2',old,'legacy-retry',0);assert.deepEqual(await snapshot(db),before);checks++;
 before=await snapshot(db);await db.exec(masterSql());assert.deepEqual(await snapshot(db),before);checks++;
 console.log(`PASS ForgeCharmSqlCheck: ${checks} checks, migration, separate stocks, exact chances, atomic rejection and receipts`);
}catch(e){console.error(e.message,e.code,e.where||'');process.exitCode=1;}finally{await db.close();}

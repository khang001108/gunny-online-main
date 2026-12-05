import assert from 'node:assert/strict';
import {createRequire} from 'node:module';
import {masterSql,supabaseFixture,snapshot} from './sql-harness.mjs';
const {PGlite}=createRequire(import.meta.url)(process.env.PGLITE_MODULE||'@electric-sql/pglite');
const db=new PGlite(),id='84848484-8484-4484-8484-848484848484';let checks=0;
const ok=(v,m)=>{assert.ok(v,m);checks++;};
const get=async()=>(await db.query('select * from profiles where id=$1',[id])).rows[0];
const craft=(op,data,key,roll=0)=>db.query('select gunny_crafting($1,$2,$3::jsonb,$4,$5)',[id,op,JSON.stringify(data),key,roll]);
const bad=async(fn)=>{const before=await snapshot(db);await assert.rejects(fn);assert.deepEqual(await snapshot(db),before);checks++;};
try{
 await supabaseFixture(db);await db.exec(masterSql());
 await db.query("insert into auth.users(id,email,raw_app_meta_data,email_confirmed_at)values($1,'forge-exchange@local.test','{\"account_type\":\"virtual\"}',now())",[id]);
 await db.query('insert into gunny_account_admin(user_id,retention_since)values($1,now())',[id]);
 await db.query('update profiles set shopping_money=5000 where id=$1',[id]);
 for(let grade=1;grade<=4;grade++){
  await db.query("update profiles set coins=900000,stones=100,craft_stones='{100,100,100,100}',forge_supplies='{100,100,100,100,100,100,100}' where id=$1",[id]);
  const payload={grade,quantity:3,charm:5,rate:[10000,9000,7500,6000][grade-1],fee:1000};
  await craft('fusion2',payload,'fuse'+grade,1);let p=await get();
  ok((grade===1?p.stones:p.craft_stones[grade-2])===92&&p.craft_stones[grade-1]===101,'One success/two failures consume 8 stones and grant 1');
  ok(p.forge_supplies[0]===97&&p.forge_supplies[6]===97&&p.coins===897000,'Condenser, chosen charm and coins spent on all attempts');
  const before=await snapshot(db);await craft('fusion2',payload,'fuse'+grade,3);assert.deepEqual(await snapshot(db),before);checks++;
 }
 const payload={grade:1,quantity:1,charm:0,rate:10000,fee:1000};
 for(const edit of [{grade:5},{quantity:0},{quantity:1001},{charm:6},{rate:10001},{fee:-1},{extra:true}])await bad(()=>craft('fusion2',{...payload,...edit},'invalid'));
 await bad(()=>craft('fusion',{grade:1,quantity:1},'legacy'));
 await db.query("update profiles set coins=900000,stones=100,craft_stones='{0,0,0,0}',forge_supplies='{0,0,0,0,0,0,0}' where id=$1",[id]);
 await bad(()=>craft('fusion2',payload,'no-condenser',1));
 await db.query("update profiles set forge_supplies='{100,0,0,0,0,0,0}',coins=999 where id=$1",[id]);await bad(()=>craft('fusion2',payload,'no-coins',1));
 await db.query('update profiles set coins=900000 where id=$1',[id]);await bad(()=>craft('fusion2',{...payload,charm:1},'no-charm',1));
 await db.query('update profiles set craft_stones[1]=999999 where id=$1',[id]);await bad(()=>craft('fusion2',payload,'full',1));
 await db.query('update profiles set stones=3,craft_stones[1]=0 where id=$1',[id]);await bad(()=>craft('fusion2',payload,'few',1));
 await craft('supplybuy',{material:0,quantity:2,price:50},'goods');ok((await get()).forge_supplies[0]===102&&(await get()).shopping_money===4900,'Buy condenser');const goods=await snapshot(db);await craft('supplybuy',{material:0,quantity:2,price:50},'goods');assert.deepEqual(await snapshot(db),goods);checks++;
 // Last current entries exercise each extended forge offset for both genders.
 const last=[[19,51,36,29],[19,50,36,31]],base=[[0,230,272,299],[0,140,181,208]];
 for(let sex=0;sex<2;sex++)for(let n=0;n<4;n++){
  const kind=[0,2,3,6][n],source=last[sex][n],target=0,from=n===0?140:base[sex][n]+source-10+1,to=n===0?1:11+sex*60+(kind-1)*10;
  await db.query("update profiles set coins=900000,gender=$2,owned=1048511,wardrobe=array_fill(1023,array[12]),female_clothes='{-1024,524287}',female_hats='{-1024,31}',female_glasses='{-1024}',male_clothes='{-1024,1048575}',male_hats='{-1024,31}',male_glasses='{1073740800}',forge_levels=array_fill(0::smallint,array[403]),forge_progress=array_fill(0::smallint,array[403]) where id=$1",[id,sex]);
  await db.query('update profiles set forge_levels[$2]=12,forge_progress[$2]=25,forge_levels[$3]=2,forge_progress[$3]=10 where id=$1',[id,from,to]);
  const data={sex,kind,source,target,rank:12,progress:25,targetRank:2,targetProgress:10},key=`transfer${sex}_${kind}`;
  await craft('transfer',data,key);let p=await get();ok(p.forge_levels[from-1]===1&&p.forge_progress[from-1]===0&&p.forge_levels[to-1]===12&&p.forge_progress[to-1]===0&&p.coins===860000,'Correct extended index transfer');
  const state=await snapshot(db);await craft('transfer',data,key);assert.deepEqual(await snapshot(db),state);checks++;
  await bad(()=>craft('transfer',data,key+'stale'));await bad(()=>craft('transfer',{...data,target:source},key+'same'));
  await bad(()=>craft('transfer',{...data,sex:1-sex},key+'sex'));await bad(()=>craft('transfer',{...data,targetRank:13},key+'higher'));
 }
 await db.query('update profiles set coins=900000,gender=0,owned=3,forge_levels[1]=15,forge_levels[2]=0,forge_progress[1]=0,forge_progress[2]=0 where id=$1',[id]);
 const max={sex:0,kind:0,source:0,target:1,rank:15,progress:0,targetRank:0,targetProgress:0};
 await bad(()=>craft('transfer',{...max,target:6},'locked-weapon'));await bad(()=>craft('transfer',{...max,target:2},'not-owned'));
 await bad(()=>craft('transfer',{...max,progress:1},'max-progress'));
 await Promise.all([craft('transfer',max,'parallel'),craft('transfer',max,'parallel')]);let p=await get();ok(p.forge_levels[0]===1&&p.forge_levels[1]===15&&p.coins===860000,'Repeated concurrent request transfers once');
 ok(p.shopping_money===4900,'Wallet unchanged');
 const before=await snapshot(db);await db.exec(masterSql());assert.deepEqual(await snapshot(db),before);checks++;
 await db.exec('set role authenticated');await assert.rejects(()=>craft('fusion',{grade:1,quantity:1},'denied'));checks++;await db.exec('reset role');
 console.log(`PASS ForgeExchangeSqlCheck: ${checks} checks, exact grades, atomic failures, both catalog genders, receipts and SQL rerun`);
}catch(e){console.error(e.message,e.code,e.where||'');process.exitCode=1;}finally{await db.close();}

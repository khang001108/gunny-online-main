/** Mobile battle adapters for source skills whose original server entry is absent.
 * Numeric rules are retained from the checked-in skill descriptions.
 */
final class PetSpecialSkills {
 static boolean has(Battle.Unit u,int id){return PetCombat.has(u.pet,id);}
 static PetRuntimeState state(Battle.Unit u){return PetCombat.data(u).full;}
 static int raw(Battle.Unit u){return Battle.baseDamage(u.weapon)+u.attackBonus;}
 static void damage(Battle b,int owner,int target,int amount){
  if(PetFullCombat.queue(b,owner,target,amount,true))return;Battle.Unit u=b.units[target];if(u.hp<=0||u.dead||u.god||amount<=0)return;int before=u.hp;u.hp=Math.max(0,u.hp-amount);int hit=before-u.hp;b.damage[owner]+=hit;if(u.hp==0)b.kills[owner]++;b.showDamage(u,hit,false);b.markFallen(u);
 }
 static PetCombat.Buff buff(Battle.Unit u,int skill,int turns){return PetCombat.buff(u,6000+skill,turns+1);}
 static boolean isActive(int skill){
  if(skill==1300||skill==892||skill==1174)return false;
  int i=PetPcCatalog.index(skill);return i>=0&&(PetPcCatalog.MP[i]>0||PetPcCatalog.COOLDOWN[i]>0||PetFullCatalog.BALL[i]>0);
 }
 // -1: use ordinary source handler, 0: condition not met, 1: applied.
 static int use(Battle b,int skill){
  Battle.Unit u=b.units[b.active];PetCombat.Data p=u.pet;PetRuntimeState s=p.full;int owner=b.active;
  if(skill==114||skill==115){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){PetCombat.deal(b,owner,i,skill==114?3000:5000);if(b.units[i].hp>0&&b.units[i].hp<b.units[i].maxHp*(skill==114?5:10)/100)damage(b,owner,i,b.units[i].hp);}return 1;}
  if(skill==136||skill==137){PetCombat.apply(u,buff(u,skill,1),skill==136?300:450,0,0,0);s.stance=skill;s.stanceLeft=2;return 1;}
  if(skill>=195&&skill<=197){p.projectile=skill;return 1;}
  if(skill==200){if(b.dungeonStage>0||BattleProps.turnBuff(b))return 0;u.invisible=2;relocate(b,u,12,Battle.W-12);return 1;}
  if(skill==268||skill==269){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){b.units[i].frozen=1;b.units[i].freezeTurns=1;if(skill==269&&b.units[i].pet!=null)b.units[i].pet.mp=Math.max(0,b.units[i].pet.mp-10);}return 1;}
  if(skill==272||skill==273){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0)buff(b.units[i],skill,2);return 1;}
  if(skill==449||skill==470){s.stance=skill;s.stanceLeft=2;s.extraTurnPending=skill==449?120:80;u.rage=Math.max(0,u.rage-50);return 1;}
  if(skill==453){if(b.dungeonStage>0)return 0;int target=b.enemyOf(owner),old=u.x;int x=target>=0?b.units[target].x:Battle.W/2;relocate(b,u,Math.min(old,x),Math.max(old,x));int[] points={old,x};for(int z=0;z<2;z++){s.zonesX[z]=points[z];s.zonesY[z]=b.ground.surface(points[z],0);s.zonesLeft[z]=2;s.zonesType[z]=3;s.zonesPower[z]=3;}return 1;}
  if(skill==455||skill==476){if(b.dungeonStage>0)return 0;s.stance=skill;s.stanceLeft=3;return 1;}
  if(skill==525||skill==526){s.stance=skill;s.stanceLeft=2;return 1;}
  if(skill==527){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(b.units[i].hp>0)relocate(b,b.units[i],12,Battle.W-12);return 1;}
  if(skill>=560&&skill<=562){for(int i=0;i<b.unitCount;i++)if(i!=owner&&b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);t.shareOwner=owner;t.sharePercent=30+(skill-560)*10;t.shareLeft=3;}if(s.fireStacks>0){s.fireStacks=0;PetCombat.apply(u,buff(u,skill,2),0,u.defense*20/100,0,0);}return 1;}
  if(skill>=563&&skill<=565||skill>=614&&skill<=616){if(b.dungeonStage>0)return 0;int pct=skill<=565?4+(skill-563)*2:3+(skill-614);for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0&&Math.abs(b.units[i].x-u.x)<=300){PetRuntimeState t=state(b.units[i]);t.burnOwner=owner;t.burnPercent=pct;t.burnLeft=4;if(s.fireStacks>0){t.healingReduction=100;t.healingLeft=4;}}s.fireStacks=0;return 1;}
  if(skill==575||skill==626){b.wind=-b.wind;s.stance=skill;s.stanceLeft=2;s.bonusShots=2;return 1;}
  if(skill==576){s.stance=576;s.stanceLeft=3;PetCombat.apply(u,buff(u,576,2),0,0,0,u.maxHp);if(s.fireStacks>0){AngelRules.heal(u,u.maxHp*30/100);s.fireStacks=0;}return 1;}
  if(skill==579){s.stance=skill;s.stanceLeft=4;return 1;}
  if(skill==580){s.fireStacks=2;s.stance=skill;s.stanceLeft=3;PetCombat.apply(u,buff(u,skill,2),raw(u)*35/100,0,0,0);return 1;}
  if(skill==837||skill==838){if(b.dungeonStage>0)return 0;int hit=raw(u)*(skill==837?120:150)/100+u.defense*(skill==837?2:3);for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){PetCombat.deal(b,owner,i,hit);buff(b.units[i],837,2);}return 1;}
  if(skill==1172){if(p.mp<3)return 0;int heal=u.maxHp*(p.mp/3)/100;p.mp=0;AngelRules.heal(u,heal);return 1;}
  if(skill==1268){for(int i=0;i<b.unitCount;i++)if(b.ally(owner,i)&&b.units[i].hp>0)buff(b.units[i],1268,2);return 1;}
  if(skill==130||skill==131){int value=skill==130?150:300;s.stance=skill;PetCombat.apply(u,buff(u,skill,32766),value,0,0,0);damage(b,owner,owner,skill==130?500:800);return 1;}
  if(skill==150||skill==151){s.stance=skill;s.stanceLeft=4;buff(u,skill,3);return 1;}
  if(skill==363){p.projectile=skill;buff(u,skill,2);return 1;}
  if(skill==375||skill==376){int kills=0;for(int n=0;n<5;n++){int[] targets=new int[6];int count=0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0)targets[count++]=i;if(count>0){int target=targets[b.rand(count)];PetCombat.deal(b,owner,target,raw(u)*(skill==375?60:100)/100);if(b.units[target].hp<=0)kills++;}}if(skill==376&&kills>0)for(int i=0;i<b.unitCount;i++)if(b.ally(owner,i))AngelRules.heal(b.units[i],b.units[i].maxHp*5*kills/100);return 1;}
  if(skill==457||skill==458||skill==478||skill==479){s.stance=skill;s.stanceLeft=2;damage(b,owner,owner,u.hp*80/100);buff(u,skill,1);return 1;}
  if(skill>=465&&skill<=467||skill>=514&&skill<=516){p.projectile=skill;return 1;}
  if(skill==519||skill==520){if(b.dungeonStage>0)return 0;s.stance=skill;s.stanceLeft=2;return 1;}
  if(skill==523||skill==524){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);t.healingReduction=skill==523?50:80;t.healingLeft=4;}return 1;}
  if(skill>=611&&skill<=613){for(int i=0;i<b.unitCount;i++)if(i!=owner&&b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);t.shareOwner=owner;t.sharePercent=30+(skill-611)*10;t.shareLeft=3;}if(s.fireStacks>0){s.fireStacks=0;PetCombat.apply(u,buff(u,skill,2),0,u.defense*20/100,0,0);}return 1;}
  if(skill==627){s.fireStacks=2;s.stance=skill;s.stanceLeft=3;PetCombat.apply(u,buff(u,skill,2),raw(u)*20/100,0,0,0);return 1;}
  if(skill>=774&&skill<=776){if(b.dungeonStage>0)return 0;p.projectile=skill;return 1;}
  if(skill==781||skill==782){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);if(t.foxOwner==owner){int count=t.foxMarks;t.foxMarks=t.foxLeft=0;damage(b,owner,i,raw(u)*count*(skill==781?200:300)/100);}}return 1;}
  if(skill==783||skill==784){if(b.dungeonStage>0)return 0;int marks=0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)){PetRuntimeState t=state(b.units[i]);if(t.foxOwner==owner){marks+=t.foxMarks;t.foxMarks=t.foxLeft=0;}}if(marks>=5)s.extraTurnPending=skill==783?80:110;else if(marks>=4)PetCombat.apply(u,buff(u,skill,2),skill==783?300:500,0,0,0);else if(marks>=3)for(int i=0;i<b.unitCount;i++)if((i==owner||skill==784&&b.ally(owner,i))&&b.units[i].hp>0)b.units[i].invisible=2;return 1;}
  if(skill==787){if(b.dungeonStage>0)return 0;s.stance=skill;s.stanceLeft=2;s.zoneShot=-1;return 1;}
  if(skill>=831&&skill<=833){if(b.dungeonStage>0)return 0;s.stance=skill;s.stanceLeft=4;PetCombat.apply(u,buff(u,skill,3),0,u.defense*(20+(skill-831)*15)/100,0,0);return 1;}
  if(skill==834){if(b.dungeonStage>0||p.mp<50)return 0;p.mp-=50;s.stance=skill;s.stanceLeft=3;return 1;}
  if(skill==835||skill==836){if(b.dungeonStage>0)return 0;for(int i=0;i<b.unitCount;i++)if(i!=owner&&b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);t.shareOwner=owner;t.sharePercent=100;t.shareLeft=3;t.shareHealPercent=skill==835?5:10;t.shareHealFlat=skill==835?300:500;}return 1;}
  if(skill==889){if(s.shield<=0)return 0;s.hibernateLeft=4;s.hibernateHeal=8;return 1;}
  if(skill==890){if(s.shield<=0)return 0;for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0&&Math.abs(b.units[i].x-u.x)<=300)damage(b,owner,i,u.maxHp*20/100+raw(u)*2);s.shield=s.shieldLeft=0;return 1;}
  if(skill==891){if(s.shield<=0)return 0;int target=b.enemyOf(owner);if(target<0||Math.abs(b.units[target].x-u.x)>300)return 0;u.x=Battle.clamp(u.x+(u.x<b.units[target].x?-60:60),12,Battle.W-12);u.y=b.ground.surface(u.x,u.y);s.shield=s.shieldLeft=0;state(b.units[target]).stance=891;state(b.units[target]).stanceLeft=4;return 1;}
  if(skill>=1160&&skill<=1162){p.projectile=skill;s.extraTurnPending=120;return 1;}
  if(skill==1163){p.projectile=skill;s.bonusShots=3;s.stance=1163;s.stanceLeft=2;return 1;}
  if(skill==1170){p.projectile=skill;s.stance=1170;s.stanceLeft=2;s.groundlessLeft=2;return 1;}
  if(skill>=1224&&skill<=1226){p.projectile=skill;buff(u,skill,2);return 1;}
  if(skill>=1263&&skill<=1265){p.projectile=skill;return 1;}
  if(skill==1227){if(s.phaseLeft<=0)return 0;u.y=b.ground.surface(u.x,0);s.stance=skill;s.stanceLeft=2;return 1;}
  if(skill>=1228&&skill<=1230){if(s.phaseLeft<=0)return 0;AngelRules.heal(u,u.maxHp*(skill==1228?5:skill==1229?8:10)/100);s.hibernateLeft=4;s.hibernateHeal=6;s.stance=skill;return 1;}
  if(skill==1231){s.phaseLeft=5;return 1;}
  if(skill==1269){for(int i=0;i<b.unitCount;i++)if(b.ally(owner,i)&&b.units[i].hp>0){PetRuntimeState t=state(b.units[i]);t.shield=u.maxHp*15/100;t.shieldLeft=4;}s.stance=skill;s.stanceLeft=1;return 1;}
  if(skill>=1294&&skill<=1298){if(s.fury<1)return 0;if(skill==1298&&b.dungeonStage>0)return 0;s.fury--;if(has(u,1299))PetCombat.apply(u,buff(u,1299,3),raw(u)*10/100,0,0,0);if(skill<1298)p.projectile=skill;else for(int i=0;i<b.unitCount;i++)if(!b.ally(owner,i)&&b.units[i].hp>0){if(b.units[i].hp<b.units[i].maxHp/10)damage(b,owner,i,b.units[i].hp);else PetCombat.deal(b,owner,i,raw(u)*150/100);}return 1;}
  return -1;
 }
 static void relocate(Battle b,Battle.Unit u,int low,int high){low=Math.max(12,low);high=Math.min(Battle.W-12,Math.max(low+1,high));for(int n=0;n<64;n++){int x=low+b.rand(Math.max(1,high-low)),y=b.ground.surface(x,0);if(y>0&&y<Battle.H-6&&!b.ground.solid(x,y-18)){u.x=x;u.y=y;u.vy=0;return;}}}
 static void mark(Battle b,int owner,int target){PetRuntimeState t=state(b.units[target]);t.foxOwner=owner;t.foxMarks=Math.min(5,t.foxMarks+1);t.foxLeft=6;t.foxDamagePercent=has(b.units[owner],778)?120:has(b.units[owner],777)?80:0;}
 static void impact(Battle b,Battle.Ball ball,int target){
  int skill=ball.petSkill,owner=ball.owner;PetCombat.Data p=b.units[owner].pet;if(p==null||p.species<0||skill<100&&p.full.stance==0)return;Battle.Unit u=b.units[target];PetRuntimeState t=state(u);
  if(skill>=195&&skill<=197)buff(u,195,2);
  if(skill>=1263&&skill<=1265)u.rage=0;
  if(p.full.stance==455||p.full.stance==476){PetCombat.Buff f=buff(u,455,2);f.root=1;}
  if(skill>=774&&skill<=776)mark(b,owner,target);
  if(skill>=465&&skill<=467){t.damagePenalty=30;t.damagePenaltyLeft=3;}
  if(skill>=514&&skill<=516){PetCombat.Buff f=PetCombat.buff(u,6000+skill,3);f.owner=owner;}
  if(skill>=1294&&skill<=1296&&b.dungeonStage==0){u.freezeTurns=2;u.frozen=1;}
  if(p.full.stance==519||p.full.stance==520){t.blindLeft=3;t.damagePenalty=p.full.stance==519?20:30;t.damagePenaltyLeft=3;}
  if(skill==1170&&b.rand(100)<50){t.burnOwner=owner;t.burnBase=raw(b.units[owner])*250/100;t.burnLeft=4;}
  int zone=p.full.stance==787?1:p.full.stance==1163?2:0;
  if(zone>0&&p.full.zoneShot!=b.shotSerial){p.full.zoneShot=b.shotSerial;int n=0;for(int i=1;i<3;i++)if(p.full.zonesLeft[i]<p.full.zonesLeft[n])n=i;p.full.zonesX[n]=ball.x/256;p.full.zonesY[n]=ball.y/256;p.full.zonesLeft[n]=zone==1?3:4;p.full.zonesType[n]=zone;p.full.zonesPower[n]=raw(b.units[owner]);}
 }
 static int projectileDamage(int skill,int raw){if(skill>=465&&skill<=467)return raw*(120+(skill-465)*30)/100;if(skill>=514&&skill<=516)return raw*(120+(skill-514)*30)/100;if(skill>=774&&skill<=776)return raw*(120+(skill-774)*30)/100;if(skill>=1160&&skill<=1162)return raw*(skill==1160?150:skill==1161?180:220)/100;if(skill>=1224&&skill<=1226)return raw*(120+(skill-1224)*30)/100;if(skill>=1294&&skill<=1296)return raw*(skill==1294?150:skill==1295?180:220)/100;if(skill>=1263&&skill<=1265)return raw*(120+(skill-1263)*30)/100;if(skill==1297)return raw*5;return -1;}
 static void turn(Battle b,int actor){
  Battle.Unit u=b.units[actor];PetCombat.Data p=u.pet;if(p==null)return;PetRuntimeState s=p.full;s.mpGained=s.uses=0;
  if(s.shieldLeft>0&&--s.shieldLeft==0)s.shield=0;if(s.shieldCooldown>0)s.shieldCooldown--;
  if(s.foxLeft>0){if(s.foxMarks>0&&s.foxOwner>=0&&s.foxOwner<b.unitCount&&s.foxDamagePercent>0)damage(b,s.foxOwner,actor,raw(b.units[s.foxOwner])*s.foxMarks*s.foxDamagePercent/100);if(--s.foxLeft==0)s.foxMarks=0;}
  if(s.burnLeft>0){if(s.burnOwner>=0&&s.burnOwner<b.unitCount&&!burn(b,actor))damage(b,s.burnOwner,actor,s.burnBase+u.maxHp*s.burnPercent/100);s.burnLeft--;}
  if(s.shareLeft>0&&--s.shareLeft==0){s.shareOwner=-1;s.sharePercent=0;}if(s.blindLeft>0)s.blindLeft--;if(s.healingLeft>0&&--s.healingLeft==0)s.healingReduction=0;if(s.damagePenaltyLeft>0&&--s.damagePenaltyLeft==0)s.damagePenalty=0;
  if(s.fireLeft>0)s.fireLeft--;if(s.phaseLeft>0)s.phaseLeft--;if(s.groundlessLeft>0)s.groundlessLeft--;
  if(s.hibernateLeft>0){if(--s.hibernateLeft>0)AngelRules.heal(u,(s.stance>=1228&&s.stance<=1230?u.maxHp:u.hp)*s.hibernateHeal/100);else if(s.stance>=1228&&s.stance<=1230)s.stance=0;}
  if(s.stance==130||s.stance==131)damage(b,actor,actor,s.stance==130?500:800);
  if(s.stance==579&&s.stanceLeft>1)p.mp=Math.min(100,p.mp+20);
  if(s.stanceLeft>0&&--s.stanceLeft==0){if((s.stance==627||s.stance==580))u.hp=Math.max(1,u.hp-u.maxHp*(s.stance==580?20:30)/100);s.stance=0;}
  if(s.nirvanaCooldown>0)s.nirvanaCooldown--;if(s.eggLeft>0&&--s.eggLeft==0){u.frozen=u.freezeTurns=0;u.hp=Math.min(u.maxHp,u.hp+u.maxHp/2);}
  if(s.doomLeft>0&&--s.doomLeft==0){u.hp=0;b.markFallen(u);}
  if(has(u,892)&&u.hp<u.maxHp/2&&s.shieldCooldown==0){s.shield=u.maxHp/2;s.shieldLeft=4;s.shieldCooldown=6;}
  if(has(u,1301))s.fury=Math.min(3,s.fury+1);
  if(has(u,1169)){boolean fastest=true;for(int i=0;i<b.unitCount;i++)if(b.units[i].hp>0&&b.units[i].maxEnergy>u.maxEnergy)fastest=false;p.mp=Math.min(100,p.mp+(b.dungeonStage>0||!fastest?5:10));}
  if(has(u,788)){int enemies=0;for(int i=0;i<b.unitCount;i++)if(!b.ally(actor,i)&&b.units[i].pet!=null&&b.units[i].pet.full.foxMarks>0)enemies++;p.mp=Math.min(100,p.mp+3*enemies);}
  if(has(u,1232)&&u.invisible>0)p.mp=Math.min(100,p.mp+3);
  for(int z=0;z<3;z++)if(s.zonesLeft[z]>0){if(s.zonesType[z]<=2)for(int i=0;i<b.unitCount;i++)if(!b.ally(actor,i)&&b.units[i].hp>0&&Math.abs(b.units[i].x-s.zonesX[z])<=65){if(s.zonesType[z]==1)mark(b,actor,i);else{PetRuntimeState t=state(b.units[i]);t.burnOwner=actor;t.burnPercent=8;t.burnLeft=2;if(b.units[i].pet!=null)b.units[i].pet.mp=Math.max(0,b.units[i].pet.mp-20);}}s.zonesLeft[z]--;}
 }
 static void bind(Battle b,int actor){Battle.Unit u=b.units[actor];PetCombat.Data p=u.pet;if(p==null)return;if(has(u,1300)){p.full.shield=u.maxHp*30/100;p.full.shieldLeft=3;buff(u,1300,2);}if(PetFullCombat.hasKind(p,"PetAddMPForTeamBeginSelfTurn_Passive"))p.mp=Math.min(100,p.mp+10);}
 static void moved(Battle.Unit u){if(u.pet==null)return;PetRuntimeState s=u.pet.full;if(s.stance==130||s.stance==131){for(int i=0;i<8;i++)if(u.pet.buffs[i]!=null&&u.pet.buffs[i].id==6000+s.stance)PetCombat.remove(u,i);s.stance=0;}}
 static boolean burn(Battle b,int target){Battle.Unit u=b.units[target];if(u.pet!=null&&u.pet.full.doomLeft>0){u.pet.full.doomLeft=0;u.frozen=u.freezeTurns=0;u.hp=Math.max(1,u.maxHp/2);return true;}return false;}
 static int incoming(Battle b,int source,int target,int damage,boolean critical){
  damage=PetFullPassiveRules.incoming(b,source,target,damage,critical);Battle.Unit u=b.units[target];PetCombat.Data p=u.pet;if(p==null)return damage;PetRuntimeState s=p.full;
  if(s.eggLeft>0||s.doomLeft>0)return 0;
  if(critical&&has(u,1303)){int factor=CombatBalance.critical(10000,b.units[source].luck),base=damage*10000/Math.max(10000,factor);damage=base+(damage-base)/2;}
  for(int i=0;i<8;i++)if(p.buffs[i]!=null&&p.buffs[i].id==6273)damage=damage*120/100;
  if(has(u,1303))damage=damage*70/100;
  if(has(u,840)){int allies=0;for(int i=0;i<b.unitCount;i++)if(i!=target&&b.ally(target,i)&&b.units[i].hp>0)allies++;damage=damage*(100-Math.min(30,10+allies*10))/100;}
  if(s.stance==1227)damage=damage*20/100;
  if(s.fireLeft>0&&has(u,1166))damage=damage*70/100;
  for(int i=0;i<8;i++)if(p.buffs[i]!=null&&p.buffs[i].id==7300)damage=damage*80/100;
  if(has(u,1272)&&b.dungeonStage==0&&s.dodgeFirstTurn!=b.turn){s.dodgeFirstTurn=b.turn;if(b.rand(100)<50)return 0;}
  if(s.shield>0){int absorbed=Math.min(s.shield,damage);s.shield-=absorbed;damage-=absorbed;}
  if(s.shareLeft>0&&s.shareOwner>=0&&s.shareOwner<b.unitCount&&s.shareOwner!=target&&b.units[s.shareOwner].hp>0){int shared=damage*s.sharePercent/100;damage-=shared;damage(b,source,s.shareOwner,shared);if(s.shareHealPercent>0)AngelRules.heal(b.units[s.shareOwner],Math.min(10000,shared*s.shareHealPercent/100+s.shareHealFlat));}
  if(damage>=u.hp){
   if(has(u,1302)&&!s.doomUsed){s.doomUsed=true;s.doomLeft=3;u.frozen=1;u.freezeTurns=3;return Math.max(0,u.hp-1);}
   if(PetFullCombat.hasKind(p,"PetPhoenixNirvana_Passive")&&s.nirvanaCooldown==0){s.eggLeft=3;s.nirvanaCooldown=10;u.frozen=1;u.freezeTurns=3;return Math.max(0,u.hp-1);}
   if(PetFullCombat.hasKind(p,"PetKeepPlayerAlive_Passive")&&!s.keepAliveUsed){s.keepAliveUsed=true;return Math.max(0,u.hp-1);}
  }
  return damage;
 }
 static int outgoing(Battle b,int owner,int target,int damage){Battle.Unit u=b.units[owner];PetCombat.Data p=u.pet;if(p==null)return damage;PetRuntimeState s=p.full;if(s.damagePenaltyLeft>0)damage=damage*(100-s.damagePenalty)/100;if(s.fireLeft>0&&has(u,1166))damage=damage*130/100;int value=0,cap=120;if(has(u,571))value=30;else if(has(u,570))value=20;else if(has(u,569))value=10;else if(has(u,622)){value=10;cap=60;}else if(has(u,621)){value=8;cap=60;}else if(has(u,620)){value=6;cap=60;}if(b.dungeonStage==0&&value>0)damage=damage*(100+Math.min(cap,Math.max(0,b.units[target].y-u.y)*value/100))/100;return damage;}
 static void received(Battle b,int source,int target,int amount){PetFullPassiveRules.received(b,source,target,amount);if(amount>0&&source>=0&&source<b.unitCount&&b.units[source].pet!=null){Battle.Unit attacker=b.units[source];int stance=attacker.pet.full.stance;if(stance==525||stance==526)damage(b,source,target,(attacker.maxHp-attacker.hp)*(stance==525?1:3)/100);}
  Battle.Unit u=b.units[target];PetCombat.Data p=u.pet;if(p==null||amount<=0)return;PetRuntimeState s=p.full;if(s.stance>=1228&&s.stance<=1230){s.hibernateLeft=0;s.stance=0;}if(has(u,839)){int gain=Math.min(3,15-s.mpGained);s.mpGained+=gain;p.mp=Math.min(100,p.mp+gain);if(s.rebounds<4){s.rebounds++;PetCombat.apply(u,buff(u,839,2),0,u.defense*10/100,0,0);}}if(s.stance==834&&source>=0&&source<b.unitCount)damage(b,target,source,u.defense*80/100+u.maxHp*8/100);}
 static void usedItem(Battle.Unit u){if(u.pet==null)return;PetRuntimeState s=u.pet.full;if(has(u,377)&&s.uses<5){s.uses++;u.pet.mp=Math.min(100,u.pet.mp+1);}}
 static void usedSkill(Battle.Unit u){if(u.pet==null)return;PetRuntimeState s=u.pet.full;if(has(u,1166)&&++s.fireStacks>=3){s.fireStacks=0;s.fireLeft=4;}}
 static int heal(Battle.Unit u,int amount){return u.pet!=null&&u.pet.full.healingLeft>0?amount*(100-u.pet.full.healingReduction)/100:amount;}
 static int critBonus(Battle.Unit u){if(u.pet==null)return 0;for(int i=0;i<8;i++){PetCombat.Buff f=u.pet.buffs[i];if(f!=null){if(f.id==6150)return 20;if(f.id==6151)return 50;if(f.id==6363)return 20;if(f.id==6136)return 30;if(f.id==6137)return 50;}}return 0;}
 static int critResist(Battle.Unit u){if(u.pet==null)return 0;int stance=u.pet.full.stance;if(stance>=831&&stance<=833)return 60;for(int i=0;i<8;i++){PetCombat.Buff f=u.pet.buffs[i];if(f!=null&&f.id==7268)return 20;if(f!=null&&f.id>=7224&&f.id<=7226)return 20+(f.id-7224)*5;}return 0;}
 static int defense(Battle.Unit attacker,int defense){if(attacker.pet==null)return defense;int id=attacker.pet.full.stance;int pct=id==457?40:id==458?60:id==478?30:id==479?40:0;return defense*(100-pct)/100;}
 static boolean hasBuff(Battle.Unit u,int id){if(u.pet==null)return false;for(int i=0;i<8;i++)if(u.pet.buffs[i]!=null&&u.pet.buffs[i].id==6000+id)return true;return false;}
 static boolean skillsBlocked(Battle.Unit u){return hasBuff(u,195);}
 static boolean noFly(Battle.Unit u){return hasBuff(u,837);}
 static boolean revealed(Battle.Unit u){return hasBuff(u,272)||hasBuff(u,273);}
 static boolean cloneHit(Battle b,Battle.Ball ball,int x,int y){for(int actor=0;actor<b.unitCount;actor++){Battle.Unit u=b.units[actor];if(u.pet==null||b.ally(ball.owner,actor))continue;PetRuntimeState s=u.pet.full;for(int i=0;i<3;i++)if(s.zonesType[i]==3&&s.zonesLeft[i]>0&&Math.abs(x-s.zonesX[i])<12&&Math.abs(y-s.zonesY[i]+16)<24){if(--s.zonesPower[i]<=0)s.zonesLeft[i]=0;return true;}}return false;}
 static boolean blocked(Battle.Unit u){return u.pet!=null&&(u.pet.full.doomLeft>0||u.pet.full.eggLeft>0||u.pet.full.stance>=1228&&u.pet.full.stance<=1230&&u.pet.full.hibernateLeft>0);}
}

import java.io.*;

/** Classic four-line PC pets. All timers count the affected actor's own turns. */
final class PetCombat {
 static final class Buff {
  int id,left,attack,defense,luck,hp,heal,percent,reflect,reduce,stacks,immune,root,friendArmor,friendPower;int owner=-1;
 }
 static final class Data {
  final PetRuntimeState full=new PetRuntimeState();
  int species=-1,level,mp=10,turns,usedTurn=-1,fireTurn=-1,endTurn=-1,projectile,anger,armorStacks,armorBonus,initialMp,fx,fxTicks;
  int queuedDamage,queuedTarget=-1,impactTurn=-1,impactX,impactY,impactRadius;boolean castWait;
  final int[] skills=new int[4],cooldown=new int[4];final Buff[] buffs=new Buff[8];
 }
 static Data data(Battle.Unit u){if(u.pet==null)u.pet=new Data();return u.pet;}
 static void bind(Battle b,int actor,PetState state){
  Battle.Unit u=b.units[actor];u.auxiliary=state==null?-1:state.auxiliary;u.pet=null;if(b.petsDisabled||state==null||!state.owns(state.active)||state.hunger[state.active]<5000||Progression.level(u.experience)<PetPcCatalog.UNLOCK||u.npc!=0)return;
  Data p=data(u);p.species=state.active;p.level=state.level(state.active);System.arraycopy(state.equipped[state.active],0,p.skills,0,4);
  u.maxHp=Math.min(30000,u.maxHp+state.stat(state.active,0));u.hp=u.maxHp;u.attackBonus+=state.stat(state.active,1);u.defense+=state.stat(state.active,2);u.luck+=state.stat(state.active,4);u.statsEnabled=true;
  if(has(p,77)||has(p,76))u.defense+=u.defense*(has(p,77)?10:6)/100;
  if(has(p,96)){p.mp=60;p.initialMp=50;}PetFullCombat.bind(b,actor);if(actor==b.active)turn(b,actor);
 }
 static boolean has(Data p,int id){if(p!=null)for(int i=0;i<4;i++)if(p.skills[i]==id)return true;return false;}
 static boolean exclusive(Battle b){return b.units[b.active].pet!=null&&b.units[b.active].pet.projectile!=0;}
 static boolean movingBlocked(Battle.Unit u){Data p=u.pet;if(p==null)return false;for(int i=0;i<8;i++)if(p.buffs[i]!=null&&p.buffs[i].root!=0)return true;return false;}
 static void moved(Battle.Unit u){PetSpecialSkills.moved(u);Data p=u.pet;if(p==null)return;for(int i=0;i<8;i++)if(p.buffs[i]!=null&&(p.buffs[i].id==86||p.buffs[i].id==87))remove(u,i);}
 static void remove(Battle.Unit u,int slot){Buff f=u.pet.buffs[slot];if(f==null)return;u.attackBonus-=f.attack;u.defense-=f.defense;u.luck-=f.luck;u.maxHp-=f.hp;u.hp=Math.min(u.hp,u.maxHp);u.pet.buffs[slot]=null;}
 static Buff buff(Battle.Unit u,int id,int duration){
  Data p=data(u);int slot=-1;for(int i=0;i<8;i++){if(p.buffs[i]!=null&&p.buffs[i].id==id){remove(u,i);slot=i;break;}if(p.buffs[i]==null&&slot<0)slot=i;}
  if(slot<0){slot=0;remove(u,0);}Buff f=new Buff();f.id=id;f.left=duration;p.buffs[slot]=f;return f;
 }
 static void apply(Battle.Unit u,Buff f,int attack,int defense,int luck,int hp){f.attack=attack;f.defense=defense;f.luck=luck;f.hp=Math.min(hp,30000-u.maxHp);u.attackBonus+=attack;u.defense+=defense;u.luck+=luck;u.maxHp+=f.hp;}
 static void fx(Battle.Unit u,int id){Data p=data(u);p.fx=id;p.fxTicks=42;}
 static void turn(Battle b,int actor){
  Battle.Unit u=b.units[actor];Data p=u.pet;if(p==null)return;p.turns++;p.projectile=0;
  if(u.hp<=0||u.dead){for(int i=0;i<8;i++)remove(u,i);return;}
  for(int i=0;i<4;i++)if(p.cooldown[i]>0)p.cooldown[i]--;
  if(p.turns>1&&p.initialMp>0){p.mp=Math.max(0,p.mp-p.initialMp);p.initialMp=0;}
  p.mp=Math.min(100,p.mp+(p.turns==1?0:10));
  if(has(p,95)){u.hp=Math.max(1,u.hp-u.maxHp*33/1000);p.mp=Math.min(100,p.mp+4);}
  PetFullCombat.turn(b,actor);
  for(int i=0;i<8;i++){Buff f=p.buffs[i];if(f==null)continue;if(--f.left<=0){remove(u,i);continue;}if(f.heal>0||f.percent>0)AngelRules.heal(u,f.heal+u.maxHp*f.percent/100);}
  if(has(p,97))for(int a=0;a<b.unitCount;a++)if(a!=actor&&b.ally(actor,a)&&b.units[a].pet!=null){Data ally=b.units[a].pet;for(int i=0;i<8;i++)if(ally.buffs[i]!=null&&ally.buffs[i].percent>0){p.mp=Math.min(100,p.mp+1);break;}}
 }
 static String blocked(Battle b,int slot){
  if(b.petsDisabled)return "Lôi đài không sử dụng Pet.";
  if(!b.input()||b.charging)return "Chờ đến lượt và thả phím bắn trước khi dùng kỹ năng.";
  Data p=b.units[b.active].pet;if(p==null||slot<0||slot>=4)return "Chưa có pet hoặc kỹ năng.";
  int idx=PetPcCatalog.index(p.skills[slot]);if(idx<0||!PetPcCatalog.active(p.skills[slot]))return "Đây là kỹ năng bị động.";
  if(p.cooldown[slot]>0)return "Kỹ năng hồi sau "+p.cooldown[slot]+" lượt.";
  if(p.mp<PetPcCatalog.MP[idx])return "Cần "+PetPcCatalog.MP[idx]+" MP, pet đang có "+p.mp+" MP.";
  if(BattleProps.exclusiveUsed(b))return "Đã chọn đạn/đạo cụ dùng riêng, không ghép thêm kỹ năng.";
  if(PetSpecialSkills.skillsBlocked(b.units[b.active]))return "Pet đang bị khóa kỹ năng.";
  return null;
 }
 static boolean use(Battle b,int slot){
  if(b.petsDisabled||!b.input()||slot<0||slot>=4)return false;Battle.Unit u=b.units[b.active];Data p=u.pet;if(p==null||p.species<0)return false;
  int id=p.skills[slot],idx=PetPcCatalog.index(id);if(idx<0||!PetPcCatalog.active(id)||p.mp<PetPcCatalog.MP[idx]||p.cooldown[slot]>0)return false;
  if(BattleProps.exclusiveUsed(b)||b.charging||PetSpecialSkills.skillsBlocked(u))return false;
  if(id>=100)return PetFullCombat.use(b,slot,id,idx);
  boolean shot=id>=25&&id<=36||id==91||id==92;
  if(shot&&BattleProps.turnBuff(b))return false;
  Buff f;int rank;
  if(shot){p.projectile=id;
   if(id>=28&&id<=30){rank=id-28;f=buff(u,128,3);apply(u,f,0,0,100+rank*200,0);}
   if(id>=31&&id<=33){f=buff(u,131,3);f.percent=(id-30)*2;}
   if(id>=34&&id<=36){f=buff(u,134,3);apply(u,f,0,100+(id-34)*200,0,0);}
  }else if(id>=37&&id<=39){f=buff(u,137,2);apply(u,f,-u.attackBonus*(id==39?15:20)/100,u.defense*(id==37?15:id==38?20:30)/100,0,0);f.root=f.immune=1;}
  else if(id==56||id==57){if(p.armorStacks>=3)return false;int amount=id==56?250:365;p.armorStacks++;p.armorBonus+=amount;u.defense+=amount;}
  else if(id==50||id==51||id==52){f=buff(u,150,1);f.reduce=500+(id==50?0:id==51?50:100);f.stacks=id==52?10:5;}
  else if(id==65||id==66){if(b.dungeonStage>0)return false;f=buff(u,165,2);f.reflect=id==65?30:50;}
  else if(id==93||id==94){if(b.dungeonStage>0)return false;f=buff(u,193,1);f.immune=2;AngelRules.heal(u,u.maxHp*(id==93?5:15)/100);}
  else if(id==86||id==87){f=buff(u,id,32767);apply(u,f,u.attackBonus*(id==86?30:45)/100,-u.defense*(id==86?30:25)/100,u.luck*(id==86?10:15)/100,0);f.immune=1;}
  else if(id==59||id==60){for(int a=0;a<b.unitCount;a++)if(b.ally(b.active,a))AngelRules.heal(b.units[a],id==59?1500:3000);}
  else if(id==40||id==41||id==42||id==43){f=buff(u,140,1);if(id==40||id==41)f.friendArmor=id==40?100:300;else f.friendPower=id==42?100:300;}
  else if(id==44||id==45||id==46||id==61||id==62){
   rank=id==44?0:id==45?1:2;
   for(int a=0;a<b.unitCount;a++)if(b.ally(b.active,a)&&b.units[a].hp>0&&(a==b.active&&id<61||Math.abs(b.units[a].x-u.x)<=100)){
    Battle.Unit v=b.units[a];if(id>=61){AngelRules.heal(v,v.maxHp*(id==61?8:10)/100);f=buff(v,161,id==61?4:5);f.percent=id==61?3:4;}
    else{f=buff(v,144,id==46?5:4);f.heal=rank==0?800:rank==1?1000:1500;f.percent=rank==0?2:3;}
   }
  }else if(id==89||id==90){for(int a=0;a<b.unitCount;a++)if(b.ally(b.active,a)&&b.units[a].hp>0){Battle.Unit v=b.units[a];f=buff(v,189,3);rank=id==89?100:300;apply(v,f,rank,rank,rank,id==89?1000:2000);}}
  else return false;
  p.mp-=PetPcCatalog.MP[idx];p.cooldown[slot]=PetPcCatalog.COOLDOWN[idx]+1;p.usedTurn=b.turn;fx(u,id);p.fxTicks=Math.max(attackTicks(p.species,p.level),(id==86||id==87)?70:0);return true;
 }
 static void fired(Battle b){Data p=b.units[b.active].pet;if(p!=null&&!b.fly&&b.angelShot==0){p.fireTurn=b.turn;p.impactTurn=-1;}}
 static void impactPoint(Battle b,Battle.Ball ball,int x,int y){
  if(ball.owner<0||ball.owner>=b.unitCount||ball.fly||ball.angel>0)return;Data p=b.units[ball.owner].pet;
  if(p!=null&&p.fireTurn==b.turn){p.impactTurn=b.turn;p.impactX=x;p.impactY=y;p.impactRadius=ball.freeze?55:ball.radius;}
 }
 static void missedPoint(Battle b,Battle.Ball ball,int x,int y){
  impactPoint(b,ball,Battle.clamp(x,0,Battle.W),Battle.clamp(y,0,Battle.H));
  if(ball.owner>=0&&ball.owner<b.unitCount&&b.units[ball.owner].pet!=null&&b.units[ball.owner].pet.impactTurn==b.turn)b.units[ball.owner].pet.impactRadius=-1;
 }
 static int impactVictim(Battle b,int actor,Data p){
  if(p.impactTurn!=b.turn)return b.enemyOf(actor);if(p.impactRadius<0)return -1;int best=-1,distance=2147483647;
  for(int i=0;i<b.unitCount;i++)if(i!=actor&&!b.ally(actor,i)&&b.units[i].hp>0&&!b.units[i].dead){
   Battle.Unit target=b.units[i];int dx=target.x-p.impactX,dy=Battle.targetY(target)-p.impactY,range=p.impactRadius+(target.npc==3?45:23),squared=dx*dx+dy*dy;
   if(squared<=range*range&&squared<distance){distance=squared;best=i;}
  }
  return best;
 }
 // A zero-radius pet beat is a visual-only anchor in the existing snapshot blast
 // list. It does not create a crater, extra hit, damage, or a new wire format.
 static boolean beatMarker(Battle.Blast blast){return blast!=null&&blast.radius==0&&basic(blast.petSkill);}
 static void clearBeatMarkers(Battle b){for(int i=b.blastCount-1;i>=0;i--)if(beatMarker(b.blasts[i])){b.blasts[i]=b.blasts[--b.blastCount];b.blasts[b.blastCount]=null;}}
 static void beatMarker(Battle b,int actor,Data p){
  clearBeatMarkers(b);
  Battle.Blast marker=new Battle.Blast();marker.petSkill=p.fx;marker.owner=actor;marker.weapon=b.units[actor].weapon;
  if(p.impactTurn==b.turn){marker.x=p.impactX;marker.y=p.impactY;}
  else if(p.queuedTarget>=0){marker.x=b.units[p.queuedTarget].x;marker.y=b.units[p.queuedTarget].y;}
  else{marker.x=b.units[actor].x;marker.y=b.units[actor].y;}
  if(b.blastCount<b.blasts.length)b.blasts[b.blastCount++]=marker;else b.blasts[b.blastCount-1]=marker;
 }
 static void projectile(Battle b,Battle.Ball ball){
  Data p=b.units[ball.owner].pet;if(p==null||p.projectile==0)return;int id=p.projectile;ball.petSkill=id;int raw=Battle.baseDamage(b.units[ball.owner].weapon)+b.units[ball.owner].attackBonus;
  if(id>=100){ball.damage=PetFullCombat.projectileDamage(id,raw);ball.radius=28;ball.powered=false;return;}
  int percent=id==25?100:id==26?130:id==27?155:id>=28&&id<=36?120+(id-28)%3*30:100;
  ball.damage=raw*percent/100;ball.guided=id>=25&&id<=27&&b.dungeonStage==0;ball.radius=28;ball.powered=false;
 }
 static boolean allyHit(Battle b,Battle.Ball ball,int target){
  Battle.Unit u=b.units[target],owner=b.units[ball.owner];Data p=owner.pet;
  if(ball.petSkill==91||ball.petSkill==92){if(b.ally(ball.owner,target)){AngelRules.heal(u,ball.damage);return true;}return false;}
  if(!b.ally(ball.owner,target)){PetFullCombat.impact(b,ball,target);return false;}if(p==null)return false;
  for(int i=0;i<8;i++){Buff f=p.buffs[i];if(f==null)continue;if(f.friendArmor>0||f.friendPower>0){Buff gift=buff(u,240,3);apply(u,gift,f.friendPower,f.friendArmor,0,0);fx(u,f.friendArmor>0?40:42);return true;}}
  return false;
 }
 static int seedAmount(Battle.Ball ball){int seconds=ball.age/(Battle.FLIGHT_SUBSTEPS*30);return (int)Math.min(30000,(long)ball.damage*(100+seconds*(ball.petSkill==91?3:6))/100);}
 static int incoming(Battle b,int source,int target,int damage){return incoming(b,source,target,damage,false);}
 static int incoming(Battle b,int source,int target,int damage,boolean critical){
  damage=PetSpecialSkills.incoming(b,source,target,damage,critical);
  Data p=b.units[target].pet;if(p==null)return damage;
  for(int i=0;i<8;i++){Buff f=p.buffs[i];if(f==null)continue;if(f.immune==2)return 0;if(f.reduce>0||f.stacks>0)damage=Math.max(0,(damage-f.reduce)*(100-Math.min(90,f.stacks))/100);}
  return damage;
 }
 static int outgoing(Battle b,int source,int damage){Data p=b.units[source].pet;if(p==null)return damage;return damage+p.anger*(has(p,70)?55:40)+(has(p,79)?b.units[source].hp*3/100:has(p,78)?b.units[source].hp*2/100:0);}
 static boolean statusImmune(Battle.Unit u){if(u.pet!=null)for(int i=0;i<8;i++)if(u.pet.buffs[i]!=null&&u.pet.buffs[i].immune>0)return true;return false;}
 static void received(Battle b,int source,int target,int amount){PetFullCombat.hurt(b,source,target,amount);
  PetSpecialSkills.received(b,source,target,amount);Battle.Unit victim=b.units[target];Data p=victim.pet;if(p==null||amount<=0||b.ally(source,target))return;
  if(has(p,69)||has(p,70))p.anger=Math.min(has(p,70)?6:4,p.anger+1);
  if(has(p,99))p.mp=Math.min(100,p.mp+1);
  int reflected=0;for(int i=0;i<8;i++){Buff f=p.buffs[i];if(f==null)continue;if(f.reduce>0)f.stacks=Math.min(90,f.stacks+(f.id==150?5:0));reflected=Math.max(reflected,amount*f.reflect/100);}
  if((has(p,84)||has(p,85))&&CombatBalance.roll(b,source,target,victim.x,victim.y,amount)%5==0)reflected+=victim.hp*(has(p,85)?5:3)/100;
  if(reflected>0&&b.dungeonStage==0)deal(b,target,source,reflected);
  for(int a=0;a<b.unitCount;a++)if(b.ally(a,target)){Data protector=b.units[a].pet;if(has(protector,74)||has(protector,75)){int n=victim.maxHp*(has(protector,75)?4:3)/1000;if(has(protector,75)&&victim.hp<victim.maxHp/5)n*=2;AngelRules.heal(victim,n);break;}}
 }
 static void deal(Battle b,int source,int target,int raw){deal(b,source,target,raw,false);}
 static void deal(Battle b,int source,int target,int raw,boolean projectile){
  if(PetFullCombat.queue(b,source,target,raw,false))return;Battle.Unit v=b.units[target];if(v.hp<=0||v.dead||v.god||raw<=0)return;
  if(projectile&&v.aegisHits>0){Battle.Ball ray=new Battle.Ball();ray.vx=b.units[source].x<v.x?1:-1;AegisRules.block(v,ray,v.x);return;}
  int hit=incoming(b,source,target,CombatBalance.mitigate(raw,v.defense+v.armorBuff,b.units[source].luck));BattleProps.guard(v,hit);hit=AngelRules.absorb(v,hit);int received=Math.min(hit,v.hp);v.hp-=received;PetFullCombat.hurt(b,source,target,received);b.markFallen(v);b.showDamage(v,received,false);b.damage[source]+=received;v.rage=Math.min(100,v.rage+(received*100+v.maxHp-1)/v.maxHp);if(v.hp==0)b.kills[source]++;
 }
 static void end(Battle b){
  Battle.Unit u=b.units[b.active];Data p=u.pet;if(p==null||p.endTurn==b.turn)return;p.endTurn=b.turn;p.anger=Math.max(0,p.anger-2);
  if(p.fireTurn==b.turn&&u.hp>0){int percent=0;for(int i=0;i<4;i++){int id=p.skills[i];if(id==1||id==13||id==19)percent=Math.max(percent,15);if(id==2||id==14||id==20)percent=Math.max(percent,25);if(id==3||id==15||id==21)percent=Math.max(percent,36);if(id>=7&&id<=9)percent=Math.max(percent,(id-6)*10);}
   percent=Math.max(percent,PetFullCombat.basicPercent(p));
   if(percent>0){int id=0;for(int i=0;i<4;i++)if(basic(p.skills[i])){id=p.skills[i];break;}p.queuedTarget=impactVictim(b,b.active,p);p.queuedDamage=p.queuedTarget<0?0:(Battle.baseDamage(u.weapon)+u.attackBonus)*percent/100;fx(u,id);p.fxTicks=attackTicks(p.species,p.level);beatMarker(b,b.active,p);}
  }
  p.projectile=0;
 }
 static int beatCoordinate(Battle b,int actor,boolean horizontal){
  Data p=b.units[actor].pet;if(p==null)return horizontal?b.units[actor].x:b.units[actor].y;
  if(actor==b.active&&phase(b))for(int i=b.blastCount-1;i>=0;i--){Battle.Blast marker=b.blasts[i];if(beatMarker(marker)&&marker.petSkill==p.fx)return horizontal?marker.x:marker.y;}
  if(p.impactTurn==b.turn)return horizontal?p.impactX:p.impactY;
  int target=p.queuedDamage>0?p.queuedTarget:b.enemyOf(actor);if(target<0||target>=b.unitCount)target=actor;
  return horizontal?b.units[target].x:b.units[target].y;
 }
 static boolean basic(int id){return PetFullCombat.basicPercent(id)>0||id>=1&&id<=3||id>=7&&id<=9||id>=13&&id<=15||id>=19&&id<=21;}
 // Same original attack timelines as PetAnimationData, rounded up at 30 Hz.
 static int attackDuration(int species,int level){int[] ms={1960,1320,1400,1840};if(species<0||species>=PetPcCatalog.COUNT)return 2000;return species<4&&level<40?ms[species]:PetFullTimings.DURATION[PetFullTimings.MOVIES[species][PetPcCatalog.form(level)]][PetFullTimings.attackAction(PetFullTimings.MOVIES[species][PetPcCatalog.form(level)])];}
 static int attackTicks(int species){return attackTicks(species,1);}
 static int attackTicks(int species,int level){return (attackDuration(species,level)*30+999)/1000+5;}

 static boolean phase(Battle b){Data p=b.units[b.active].pet;return p!=null&&p.endTurn==b.turn&&p.fireTurn==b.turn&&basic(p.fx);}
 static boolean waiting(Battle b){Data p=b.units[b.active].pet;return p!=null&&(p.castWait||phase(b)&&p.fxTicks>0);}
 static boolean deferAction(Battle b){
  Data p=b.units[b.active].pet;if(p==null||p.endTurn==b.turn)return false;
  if(p.castWait)return true;
  if(p.usedTurn==b.turn&&p.fxTicks>0){p.castWait=true;b.charging=false;return true;}
  return false;
 }
 static boolean advance(Battle b){
  Data p=b.units[b.active].pet;
  if(p!=null&&p.castWait){if(p.fxTicks>0)return true;p.castWait=false;b.next();return true;}
  if(!phase(b))return false;
  if(p.fxTicks>0)return true;
  int amount=p.queuedDamage;p.queuedDamage=0;
  if(amount>0&&p.queuedTarget>=0)deal(b,b.active,p.queuedTarget,amount,true);
  // Clear phase before next() so retries cannot apply damage or extend animation.
  p.fx=0;clearBeatMarkers(b);b.next();return true;
 }
 static void shield(Battle.Unit u){Data p=u.pet;if(has(p,80)||has(p,81))AngelRules.heal(u,has(p,81)?1000:500);}
 static void angel(Battle.Unit u){Data p=u.pet;if(has(p,82)||has(p,83))AngelRules.heal(u,u.maxHp*(has(p,83)?6:3)/100);}
 static int angelBonus(Battle.Unit u){return has(u.pet,73)?600:has(u.pet,72)?300:0;}
 static void tick(Battle b){
  if(phase(b)){Data p=b.units[b.active].pet;if(p.fxTicks>0)for(int i=0;i<b.blastCount;i++)if(beatMarker(b.blasts[i])&&b.blasts[i].petSkill==p.fx)b.blasts[i].time=0;}
  for(int a=0;a<b.unitCount;a++)if(b.units[a].pet!=null&&b.units[a].pet.fxTicks>0){b.units[a].pet.fxTicks--;if(b.units[a].pet.fxTicks==0)PetFullCombat.finishCast(b,a);}
 }
}

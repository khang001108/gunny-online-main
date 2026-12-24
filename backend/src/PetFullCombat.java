/** Source-backed extension hooks. The original four-family rules stay in PetCombat. */
final class PetFullCombat {
 static int[] elements(int skill){int i=PetPcCatalog.index(skill);return i<0?new int[0]:PetSourceEffectData.ELEMENTS[i];}
 static boolean hasKind(PetCombat.Data p,String name){if(p==null)return false;for(int s=0;s<4;s++){int[] a=elements(p.skills[s]);for(int i=0;i<a.length;i++)if(kind(spec(a[i])).equals(name))return true;}return false;}
 static int[] spec(int element){int i=PetSourceEffectData.index(element);return i<0?null:PetSourceEffectData.SPEC[i];}
 static String kind(int[] row){return row==null||row[1]<0?"":PetSourceEffectData.KIND[row[1]];}
 static int amount(int[] row,int base){if(row[0]==1165||row[0]==1166||row[0]==1214||row[0]==1215)return row[3]/100;return row[4]!=0?(int)((long)base*row[3]/10000):row[3]/100;}
 static boolean extended(PetCombat.Data p){return p!=null&&p.species>=0&&PetPcCatalog.tree(p.species)>=4;}
 static boolean passive(int skill){int i=PetPcCatalog.index(skill);return i>=0&&!PetPcCatalog.active(skill);}
 static int base(Battle.Unit u,String type){return type.indexOf("Blood")>=0?u.maxHp:type.indexOf("Guard")>=0||type.indexOf("Defence")>=0?u.defense:type.indexOf("Lucky")>=0||type.indexOf("CritRate")>=0?u.luck:Battle.baseDamage(u.weapon)+u.attackBonus;}
 static int category(String k){
  if(k.equals("PetMakeDamagePercent")||k.equals("PetCritRate100")||k.equals("PetShowEffect"))return 1;
  if(k.equals("PetAddAttack")||k.equals("PetAddBaseDamage")||k.equals("PetAddDefence")||k.equals("PetAddBaseGuard")||k.equals("PetAddCritRate")||k.equals("PetAddMaxBlood")||k.equals("PetAddBaseGuardForTeam"))return 2;
  if(k.equals("PetReduceAttack")||k.equals("PetReduceBaseGuard")||k.equals("PetReduceTargetAttack")||k.equals("PetReduceTargetBaseDamage")||k.equals("PetReduceAllTargetBaseGuard")||k.equals("PetReduceAllTargetAttack")||k.equals("PetReduceAllTargetDefence")||k.equals("PetReduceTargetMaxBlood")||k.equals("PetReduceTargetCritRate")||k.equals("PetReduceCritRate"))return 3;
  if(k.equals("PetAddBlood")||k.equals("PetAddBloodForTeam")||k.equals("PetAddBloodForTeamNow"))return 4;
  if(k.equals("PetBurningTargetBlood")||k.equals("PetBurningAllTargetBlood")||k.equals("PetReduceBlood")||k.equals("PetReduceEnemyBlood")||k.equals("PetReduceBloodAfterFinish"))return 5;
  if(k.equals("PetDamageAllEnemy"))return 6;
  if(k.equals("PetReduceTakeDamage")||k.equals("PetReduceTakeDamageForRandPlayer")||k.equals("PetReduceTakeDamageForTeamWithFire")||k.equals("PetImmuneDamage")||k.equals("PetReflectionDamage")||k.equals("PetReflectionDamageEffect"))return 7;
  if(k.equals("PetStopMoving")||k.equals("PetStopTrageMoving")||k.equals("PetIceFronzeTarget")||k.equals("PetHide")||k.equals("PetClearTargetDander")||k.equals("PetChangeWindDirection"))return 8;
  if(k.equals("PetAddMPForTeam")||k.equals("PetReduceAllTargetMP")||k.equals("PetReduceTargetMP")||k.equals("PetAddMpBeginSelfTurn"))return 9;
  if(k.equals("PetAddBloodAfterKilled")||k.equals("PetSuckBlood"))return 10;
  return 0;
 }
 static boolean supported(int skill){int[] a=elements(skill);if(a.length==0)return false;for(int i=0;i<a.length;i++)if(category(kind(spec(a[i])))==0)return false;return true;}
 static int basicPercent(int skill){
  if(skill<100||!passive(skill))return 0;int[] a=elements(skill);
  for(int i=0;i<a.length;i++){int[] r=spec(a[i]);if(kind(r).equals("PetAfterPlayerShooted_Passive"))return r[3]/100;}
  return 0;
 }
 static int basicPercent(PetCombat.Data p){int value=0;for(int i=0;i<4;i++)value=Math.max(value,basicPercent(p.skills[i]));return value;}
 static void bind(Battle b,int actor){
  Battle.Unit u=b.units[actor];PetCombat.Data p=u.pet;PetSpecialSkills.bind(b,actor);PetFullPassiveRules.bind(b,actor);if(!extended(p))return;
  for(int slot=0;slot<4;slot++)if(passive(p.skills[slot])){
   int[] a=elements(p.skills[slot]);for(int i=0;i<a.length;i++){
    int[] r=spec(a[i]);String k=kind(r);if(k.indexOf("_Passive")<0)continue;int value=amount(r,base(u,k));
    if(k.equals("PetAddAttack_Passive")||k.equals("PetAddBaseDamage_Passive"))u.attackBonus+=value;
    else if(k.equals("PetAddDefence_Passive")||k.equals("PetAddBaseGuard_Passive"))u.defense+=value;
    else if(k.equals("PetAddLucky_Passive"))u.luck+=r[0]==1261?300:r[0]==1262?500:value;
    else if(k.equals("PetAddMaxBlood_Passive")){u.maxHp=Math.min(30000,u.maxHp+value);u.hp=u.maxHp;}
   }
  }
 }
 static boolean enemy(String kind){return kind.indexOf("Target")>=0||kind.indexOf("Enemy")>=0||kind.equals("PetStopTrageMoving")||kind.equals("PetIceFronzeTarget")||kind.equals("PetClearTargetDander");}
 static boolean team(String kind){return kind.indexOf("ForTeam")>=0||kind.indexOf("AllTarget")>=0||kind.indexOf("AllEnemy")>=0||kind.indexOf("AllTrage")>=0;}
 static int animationAction(int species,int level,int skill){
  if(species<4&&level<40)return 2;int index=PetPcCatalog.index(skill);String name=index<0?"":PetFullCatalog.ACTION[index];int movie=PetFullTimings.MOVIES[species][PetPcCatalog.form(level)];
  if(name.length()>0)for(int i=0;i<PetFullTimings.ACTIONS[movie].length;i++)if(name.equals(PetFullTimings.ACTIONS[movie][i]))return i;
  return PetFullTimings.attackAction(movie);
 }
 static int animationDuration(int species,int level,int skill){if(species<4&&level<40)return PetCombat.attackDuration(species,level);int movie=PetFullTimings.MOVIES[species][PetPcCatalog.form(level)];return PetFullTimings.DURATION[movie][animationAction(species,level,skill)];}
 static boolean use(Battle b,int slot,int skill,int index){
  PetCombat.Data p=b.units[b.active].pet;
  boolean shot=PetFullProjectileData.ball(skill)>0;if(shot&&BattleProps.turnBuff(b)||(skill==212||skill==213)&&b.pow)return false;
  p.full.castSkill=skill;int custom=PetSpecialSkills.use(b,skill);if(custom==0||custom<0&&!supported(skill)){p.full.castSkill=0;return false;}
  int[] a=custom<0?elements(skill):new int[0];
  for(int i=0;i<a.length;i++){
   int[] r=spec(a[i]);String k=kind(r);if(shot&&enemy(k))continue;
   boolean hostile=enemy(k);int target=hostile?b.enemyOf(b.active):b.active;
   if(team(k)){for(int who=0;who<b.unitCount;who++)if(b.units[who].hp>0&&(hostile?!b.ally(b.active,who):b.ally(b.active,who)))apply(b,b.active,who,r);}
   else apply(b,b.active,target,r);
  }
  if(shot)p.projectile=skill;PetSpecialSkills.usedSkill(b.units[b.active]);
  p.mp-=PetPcCatalog.MP[index];PetFullPassiveRules.activated(b,b.active);p.cooldown[slot]=PetPcCatalog.COOLDOWN[index]+1;p.usedTurn=b.turn;PetCombat.fx(b.units[b.active],skill);
  int effect=PetFullFxData.skill(skill),effectTicks=effect<0?0:(PetFullFxData.COUNT[effect]*30+PetFullFxData.FPS[effect]-1)/PetFullFxData.FPS[effect];
  p.fxTicks=Math.max((animationDuration(p.species,p.level,skill)*30+999)/1000+5,effectTicks);return true;
 }
 static int nextActor(Battle b,int proposed){PetCombat.Data p=b.units[b.active].pet;if(p!=null&&b.units[b.active].hp>0&&p.full.extraTurnPending>0){p.full.nextEnergy=p.full.extraTurnPending;p.full.extraTurnPending=0;return b.active;}return proposed;}
 static void energy(Battle.Unit u){if(u.pet==null)return;PetRuntimeState s=u.pet.full;if(s.nextEnergy>0){u.energy=Math.min(u.maxEnergy,s.nextEnergy);s.nextEnergy=0;}if(s.stance==579)u.energy=u.energy/2;}
 static boolean queue(Battle b,int owner,int target,int amount,boolean pure){
  if(owner==target||owner<0||owner>=b.unitCount||b.units[owner].pet==null)return false;PetRuntimeState s=b.units[owner].pet.full;if(s.castSkill<=0)return false;int[] pending=pure?s.pendingTrue:s.pendingRaw;pending[target]=(int)Math.min(1000000L,(long)pending[target]+Math.max(0,amount));return true;
 }
 static void finishCast(Battle b,int actor){
  PetRuntimeState s=b.units[actor].pet.full;if(s.castSkill<=0)return;int skill=s.castSkill;s.castSkill=0;
  for(int i=0;i<b.unitCount;i++){int raw=s.pendingRaw[i],pure=s.pendingTrue[i];s.pendingRaw[i]=s.pendingTrue[i]=0;int before=b.units[i].hp;if(raw>0)PetCombat.deal(b,actor,i,raw);if(pure>0)PetSpecialSkills.damage(b,actor,i,pure);if((skill==114||skill==115)&&b.units[i].hp>0&&b.units[i].hp<b.units[i].maxHp*(skill==114?5:10)/100)PetSpecialSkills.damage(b,actor,i,b.units[i].hp);if(skill==376&&before>0&&b.units[i].hp==0)for(int j=0;j<b.unitCount;j++)if(b.ally(actor,j)&&b.units[j].hp>0)AngelRules.heal(b.units[j],b.units[j].maxHp*5/100);}
 }
 static void apply(Battle b,int owner,int target,int[] r){
  if(target<0||target>=b.unitCount)return;Battle.Unit u=b.units[target];String k=kind(r);int type=category(k),value=amount(r,base(u,k));
  if(type==1)return;
  if(type==6){int raw=r[0]==2668?(Battle.baseDamage(b.units[owner].weapon)+b.units[owner].attackBonus)*120/100+b.units[owner].defense*2:r[0]==2669?(Battle.baseDamage(b.units[owner].weapon)+b.units[owner].attackBonus)*150/100+b.units[owner].defense*3:value;PetCombat.deal(b,owner,target,raw);return;}
  if(type==8){
   if(k.equals("PetHide"))u.invisible=Math.max(u.invisible,r[2]);
   else if(k.equals("PetClearTargetDander"))u.rage=0;
   else if(k.equals("PetChangeWindDirection"))b.wind=-b.wind;
   else if(k.equals("PetIceFronzeTarget")){u.freezeTurns=Math.max(u.freezeTurns,r[2]);u.frozen=1;}
   else {PetCombat.Buff f=PetCombat.buff(u,r[0],r[2]+1);f.owner=owner;f.root=1;}
   return;
  }
  if(type==9&&k.equals("PetAddMpBeginSelfTurn")){PetCombat.Buff turnMp=PetCombat.buff(u,r[0],r[2]+1);turnMp.owner=owner;return;}
  if(type==9){PetCombat.Data p=u.pet;if(p!=null){int n=r[3]/100;p.mp=Battle.clamp(p.mp+(enemy(k)?-n:n),0,100);}return;}
  if(type==4&&k.endsWith("Now")){AngelRules.heal(u,value);return;}
  PetCombat.Buff f=PetCombat.buff(u,r[0],r[2]+1);f.owner=owner;
  if(type==2||type==3){
   if(type==3)value=-value;int attack=0,defense=0,luck=0,hp=0;
   if(k.indexOf("Blood")>=0)hp=Math.max(1-u.maxHp,value);
   else if(k.indexOf("Guard")>=0||k.indexOf("Defence")>=0)defense=value;
   else if(k.indexOf("CritRate")>=0)luck=value;
   else attack=value;
   PetCombat.apply(u,f,attack,defense,luck,hp);
  }else if(type==7){
   if(k.equals("PetImmuneDamage"))f.immune=2;
   else if(k.indexOf("Reflection")>=0)f.reflect=r[3]/100;
   else {f.reduce=r[4]!=0?0:r[3]/100;f.stacks=r[4]!=0?r[3]/100:0;}
  }
 }
 static void impact(Battle b,Battle.Ball ball,int target){
  if(b.ally(ball.owner,target))return;PetSpecialSkills.impact(b,ball,target);if(ball.petSkill<100||ball.petSkill>=1263&&ball.petSkill<=1265)return;int[] a=elements(ball.petSkill);
  for(int i=0;i<a.length;i++){int[] r=spec(a[i]);if(enemy(kind(r)))apply(b,ball.owner,target,r);}
 }
 static int projectileDamage(int skill,int raw){int special=PetSpecialSkills.projectileDamage(skill,raw);if(special>=0)return special;int[] a=elements(skill);for(int i=0;i<a.length;i++){int[] r=spec(a[i]);if(kind(r).equals("PetMakeDamagePercent"))return (int)((long)raw*r[3]/10000);}return raw;}
 static boolean noPow(Battle.Unit u){if(u.pet==null)return false;for(int i=0;i<8;i++){PetCombat.Buff f=u.pet.buffs[i];if(f!=null&&f.left>0&&kind(spec(f.id)).equals("PetSuckBlood"))return true;}return false;}
 static void hurt(Battle b,int owner,int target,int damage){
  if(damage<=0||owner==target||owner<0||owner>=b.unitCount||b.ally(owner,target))return;
  Battle.Unit attacker=b.units[owner],victim=b.units[target];PetCombat.Data a=attacker.pet,p=victim.pet;
  if(a!=null)for(int i=0;i<8;i++){PetCombat.Buff f=a.buffs[i];if(f!=null&&f.left>0&&kind(spec(f.id)).equals("PetSuckBlood")){AngelRules.heal(attacker,damage*30/100);break;}}
  if(p!=null&&victim.hp>0)for(int i=0;i<8;i++){PetCombat.Buff f=p.buffs[i];if(f==null||f.left<=0)continue;int[] r=spec(f.id);if(kind(r).equals("PetAddBloodAfterKilled")&&(f.id==1468||b.rand(100)<50))AngelRules.heal(victim,(int)((long)victim.maxHp*r[3]/10000));}
 }
 static void turn(Battle b,int actor){
  Battle.Unit u=b.units[actor];PetCombat.Data p=u.pet;if(p==null)return;PetSpecialSkills.turn(b,actor);PetFullPassiveRules.turn(b,actor);
  for(int i=0;i<8;i++){PetCombat.Buff f=p.buffs[i];if(f==null||f.id<1000||f.left<=1)continue;int[] r=spec(f.id);String k=kind(r);int type=category(k);
   if(type==4)AngelRules.heal(u,amount(r,u.maxHp));
   else if(type==9&&k.equals("PetAddMpBeginSelfTurn"))p.mp=Math.min(100,p.mp+amount(r,p.mp));
   else if(type==5&&!u.god){int damage=amount(r,u.maxHp);if(damage>0){int before=u.hp;u.hp=Math.max(0,u.hp-damage);int hit=before-u.hp;b.showDamage(u,hit,false);b.markFallen(u);if(f.owner>=0&&f.owner<b.unitCount){b.damage[f.owner]+=hit;if(before>0&&u.hp==0)b.kills[f.owner]++;}}}
  }
 }
}

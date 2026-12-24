import java.io.IOException;
/** Original pet timelines shared by actors of the same species; bounded battle preloading. */
final class PetBattleArt {
 final PetProjectileArt projectiles=new PetProjectileArt();
 final PetSkillFx effects=new PetSkillFx();
 final PhoneCanvas c;final PetAnimation[] art=new PetAnimation[69];
 final long[] attackAt=new long[6],walkAt=new long[6];final int[] px=new int[6],py=new int[6],facing=new int[6];final boolean[] placed=new boolean[6];
 final int[] lastWalk=new int[6],lastFxTurn=new int[6],lastEnd=new int[6],lastFxSkill=new int[6],lastFxTicks=new int[6],effectX=new int[6],effectY=new int[6];
 final boolean[] beatPlaying=new boolean[6],effectTargeted=new boolean[6];
 long standAt;int lastShot=-1,localPet=-1;boolean settled;
 PetBattleArt(PhoneCanvas canvas){c=canvas;release();}
 void release(){PetPackedData.release();projectiles.clear();effects.clear();for(int i=0;i<art.length;i++){if(art[i]!=null)art[i].clear();art[i]=null;}for(int i=0;i<6;i++){attackAt[i]=walkAt[i]=-1;lastWalk[i]=0;placed[i]=beatPlaying[i]=effectTargeted[i]=false;lastFxTurn[i]=lastEnd[i]=lastFxSkill[i]=-1;lastFxTicks[i]=0;}standAt=0;lastShot=-1;localPet=-1;settled=false;}
 static int cacheKey(int species,int level){return species<4&&level<40?65+species:PetFullTimings.MOVIES[species][PetPcCatalog.form(level)];}
 void prepare(){
  release();if(c.game.petsDisabled)return;projectiles.prepare(c);standAt=System.currentTimeMillis();lastShot=c.game.shotSerial;int budget=c.s==1?1600000:6400000;
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   PetCombat.Data p=c.game.units[a].pet;int species=p!=null?p.species:c.onlineBattle()?c.net.actorPet[a]:-1;if(species<0)continue;if(a==0&&!c.onlineAccount())localPet=species;
   lastWalk[a]=c.game.units[a].walk;px[a]=Battle.clamp(c.game.units[a].x-c.game.units[a].face*28,12,Battle.W-12);py[a]=c.game.units[a].y;facing[a]=c.game.units[a].face;placed[a]=true;
   budget=effects.warm(c,p,budget);
   int key=cacheKey(species,p!=null?p.level:1);if(art[key]==null){PetAnimation next=new PetAnimation();art[key]=next;next.level(p!=null?p.level:1);if(next.extended(species)){int mask=7;if(p!=null)for(int slot=0;slot<4;slot++)mask|=1<<PetFullCombat.animationAction(species,p.level,p.skills[slot]);budget-=next.full.preload(c,next.movie(species),budget,mask);}else budget-=next.preload(c,species,budget);}
  }
 }
 boolean flying(int species){return species==4||species==5||species==23||species==26;}
 boolean visible(int actor){Battle.Unit u=c.game.units[actor];return !c.game.petsDisabled&&actor<6&&u.pet!=null&&u.pet.species>=0&&u.npc==0&&u.hp>0&&!u.dead&&u.invisible<=0&&!c.loadout.hidden(actor);}
 void tick(){
  long now=System.currentTimeMillis();
  if(!settled&&c.game.over&&!c.onlineAccount()&&!c.offlineTest&&!c.training&&localPet>=0){try{c.bag.pet.local.transact(c,"battle",localPet,0,1);settled=true;}catch(IllegalArgumentException failed){c.message(failed.getMessage());settled=true;}}
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   Battle.Unit u=c.game.units[a];PetCombat.Data p=u.pet;
   if(p!=null&&u.hp>0&&!u.dead&&u.invisible<=0&&!c.loadout.hidden(a))effects.observe(a,p,now);
   if(!visible(a))continue;
   int wander=(int)((now/90+a*13)%80);if(wander>40)wander=80-wander;int target=Battle.clamp(u.x-u.face*28+wander-20,12,Battle.W-12);
   if(!placed[a]){px[a]=target;py[a]=u.y;facing[a]=u.face;placed[a]=true;}
   if(Math.abs(target-px[a])>128||Math.abs(u.y-py[a])>128){px[a]=target;py[a]=u.y;facing[a]=u.face;}
   int dx=target-px[a];
   if(Math.abs(dx)>8){int step=Math.min(3,Math.abs(dx));px[a]+=dx>0?step:-step;facing[a]=dx>0?1:-1;walkAt[a]=now;}
   int floor=c.game.ground.surface(px[a],Math.max(0,py[a]-12));
   if(floor<0||floor>=Battle.H||Math.abs(floor-u.y)>64)floor=u.y;
   py[a]+=Math.max(-3,Math.min(5,floor-py[a]));

   if(u.walk!=lastWalk[a]){lastWalk[a]=u.walk;walkAt[a]=now;}
   if(p.fxTicks>0&&(lastFxTurn[a]!=p.usedTurn||lastEnd[a]!=p.endTurn||lastFxSkill[a]!=p.fx||p.fxTicks>lastFxTicks[a])){
    effectTargeted[a]=false;
    if(a==c.game.active&&PetCombat.phase(c.game)){effectTargeted[a]=true;effectX[a]=PetCombat.beatCoordinate(c.game,a,true);effectY[a]=PetCombat.beatCoordinate(c.game,a,false);}
    else if(p.full.castSkill==p.fx)for(int who=0;who<c.game.unitCount;who++)if(who!=a&&(p.full.pendingRaw[who]>0||p.full.pendingTrue[who]>0)){effectTargeted[a]=true;effectX[a]=c.game.units[who].x;effectY[a]=c.game.units[who].y;break;}
    lastFxTurn[a]=p.usedTurn;lastEnd[a]=p.endTurn;lastFxSkill[a]=p.fx;attackAt[a]=now;if(PetCombat.basic(p.fx)&&p.endTurn>=0){int elapsed=Math.max(0,PetCombat.attackTicks(p.species,p.level)-p.fxTicks);attackAt[a]-=elapsed*1000L/30;}int cue=PetFullSounds.event(p.species,p.level,p.fx);if(cue>0)c.presentation.cue(cue);}
   lastFxTicks[a]=p.fxTicks;

  }
  lastShot=c.game.shotSerial;
 }
 final javax.microedition.lcdui.Image[] badges=new javax.microedition.lcdui.Image[PetPcCatalog.COUNT];
 void badge(int actor,int x,int y,boolean lobby){
  int species=-1;
  if(lobby){
   if(c.onlineAccount())species=c.net.actorPet[actor];
   else if(actor==c.offlineLobby.localSeat())species=c.bag.pet.local.active;
  }else{
   PetCombat.Data p=c.game.units[actor].pet;
   species=p==null?(c.onlineBattle()?c.net.actorPet[actor]:-1):p.species;
  }
  if(species<0||species>=PetPcCatalog.COUNT)return;
  if(badges[species]==null){javax.microedition.lcdui.Image im=c.combatRoomArt("pcpet-icon-"+species);if(im!=null)badges[species]=NativeUi.fit(im,18*c.s,20*c.s,0);}
  c.img(badges[species],x,y);
 }
 void draw(){
  long now=System.currentTimeMillis();
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   Battle.Unit u=c.game.units[a];
   boolean beat=u.pet!=null&&a==c.game.active&&PetCombat.phase(c.game)&&u.pet.fxTicks>0;
   if(beat){beatPlaying[a]=effectTargeted[a]=true;effectX[a]=PetCombat.beatCoordinate(c.game,a,true);effectY[a]=PetCombat.beatCoordinate(c.game,a,false);}
   else if(beatPlaying[a]){beatPlaying[a]=false;attackAt[a]=-1;}
   if(u.pet!=null&&u.hp>0&&!u.dead&&u.invisible<=0&&!c.loadout.hidden(a)){
    if(beat)effects.draw(c,a,PetCombat.beatCoordinate(c.game,a,true)-c.cameraX,PetCombat.beatCoordinate(c.game,a,false)-c.cameraY,now);
    else{
     boolean targeted=false;
     if(u.pet.full.castSkill==u.pet.fx&&u.pet.full.castSkill>0)for(int target=0;target<c.game.unitCount;target++)if(target!=a&&(u.pet.full.pendingRaw[target]>0||u.pet.full.pendingTrue[target]>0)){Battle.Unit victim=c.game.units[target];effects.draw(c,a,victim.x-c.cameraX,victim.y-c.cameraY,now);targeted=true;}
     if(!targeted)effects.draw(c,a,(effectTargeted[a]?effectX[a]:u.x)-c.cameraX,(effectTargeted[a]?effectY[a]:u.y)-c.cameraY,now);
    }
   }
   if(!visible(a))continue;int species=u.pet.species;
   int key=cacheKey(species,u.pet.level);if(art[key]==null){art[key]=new PetAnimation();art[key].level(u.pet.level);art[key].prepare(c,species);}
   art[key].level(u.pet.level);int x=(beat?PetCombat.beatCoordinate(c.game,a,true):px[a])-c.cameraX,y=(beat?PetCombat.beatCoordinate(c.game,a,false):py[a]+(flying(u.pet.species)?-12:6))-c.cameraY;if(x< -180||x>500||y< -180||y>c.viewHeight()+180)continue;
   int action=0;long age=Math.max(0,now-standAt);boolean loop=true;
   if(beat){action=2;int elapsed=Math.max(0,PetCombat.attackTicks(species,u.pet.level)-u.pet.fxTicks);age=Math.min(PetCombat.attackDuration(species,u.pet.level)-1,elapsed*1000L/30);loop=false;}
   else if(attackAt[a]>=0&&now-attackAt[a]<PetFullCombat.animationDuration(species,u.pet.level,u.pet.fx)){action=PetFullCombat.animationAction(species,u.pet.level,u.pet.fx);age=now-attackAt[a];loop=false;}
   else if(walkAt[a]>=0&&now-walkAt[a]<180)action=1;
   if(!art[key].draw(c,species,action,age,loop,x,y,facing[a]>0)&&action!=0)art[key].draw(c,species,0,age,true,x,y,facing[a]>0);
  }
 }
}

import java.io.IOException;
/** Original pet timelines shared by actors of the same species; bounded battle preloading. */
final class PetBattleArt {
 final PetSkillFx effects=new PetSkillFx();
 final PhoneCanvas c;final PetAnimation[] art=new PetAnimation[4];
 final long[] attackAt=new long[6],walkAt=new long[6];final int[] lastWalk=new int[6],lastFxTurn=new int[6];
 long standAt;int lastShot=-1,localPet=-1;boolean settled;
 PetBattleArt(PhoneCanvas canvas){c=canvas;release();}
 void release(){effects.clear();for(int i=0;i<4;i++){if(art[i]!=null)art[i].clear();art[i]=null;}for(int i=0;i<6;i++){attackAt[i]=walkAt[i]=-1;lastWalk[i]=0;lastFxTurn[i]=-1;}standAt=0;lastShot=-1;localPet=-1;settled=false;}
 void prepare(){
  release();standAt=System.currentTimeMillis();lastShot=c.game.shotSerial;int budget=c.s==1?1600000:6400000;
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   PetCombat.Data p=c.game.units[a].pet;int species=p!=null?p.species:c.onlineBattle()?c.net.actorPet[a]:-1;if(species<0)continue;if(a==0&&!c.onlineAccount())localPet=species;
   lastWalk[a]=c.game.units[a].walk;
   budget=effects.warm(c,p,budget);
   if(art[species]==null){PetAnimation next=new PetAnimation();art[species]=next;budget-=next.preload(c,species,budget);}
  }
 }
 boolean visible(int actor){Battle.Unit u=c.game.units[actor];return actor<6&&u.pet!=null&&u.pet.species>=0&&u.npc==0&&u.hp>0&&!u.dead&&u.invisible<=0&&!c.loadout.hidden(actor);}
 void tick(){
  long now=System.currentTimeMillis();
  if(!settled&&c.game.over&&!c.onlineAccount()&&!c.offlineTest&&!c.training&&localPet>=0){try{c.bag.pet.local.transact(c,"battle",localPet,0,1);settled=true;}catch(IllegalArgumentException failed){c.message(failed.getMessage());settled=true;}}
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   Battle.Unit u=c.game.units[a];if(!visible(a))continue;PetCombat.Data p=u.pet;
   effects.observe(a,p,now);
   if(u.walk!=lastWalk[a]){lastWalk[a]=u.walk;walkAt[a]=now;}
   if(p.fxTicks>0&&lastFxTurn[a]!=p.usedTurn){lastFxTurn[a]=p.usedTurn;attackAt[a]=now;c.presentation.cue(PetPcCatalog.ATTACK_AUDIO[p.species]);}
   if(c.game.shotSerial!=lastShot&&c.game.active==a&&p.fireTurn==c.game.turn){attackAt[a]=now;c.presentation.cue(PetPcCatalog.ATTACK_AUDIO[p.species]);}
  }
  lastShot=c.game.shotSerial;
 }
 void draw(){
  long now=System.currentTimeMillis();
  for(int a=0;a<c.game.unitCount&&a<6;a++){
   if(!visible(a))continue;Battle.Unit u=c.game.units[a];int species=u.pet.species;
   if(art[species]==null){art[species]=new PetAnimation();art[species].prepare(c,species);}
   int x=u.x-u.face*24-c.cameraX,y=u.y-c.cameraY;if(x< -180||x>500||y< -180||y>c.viewHeight()+180)continue;
   int action=0;long age=Math.max(0,now-standAt);boolean loop=true;
   if(attackAt[a]>=0&&now-attackAt[a]<PetAnimationData.DURATION[species][2]){action=2;age=now-attackAt[a];loop=false;}
   else if(walkAt[a]>=0&&now-walkAt[a]<180)action=1;
   if(!art[species].draw(c,species,action,age,loop,x,y,u.face>0)&&action!=0)art[species].draw(c,species,0,age,true,x,y,u.face>0);
   effects.draw(c,a,u.x-c.cameraX,u.y-c.cameraY,now);
  }
 }
}

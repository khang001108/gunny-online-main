import javax.microedition.lcdui.Image;

/** Native PC animations, decoded during loading and reused throughout combat. */
final class PropCombatArt {
 final PhoneCanvas c;Image heal,nuclear,nuclearBullet,angelBullet,angelImpact,aegis,guard,upArmor,upPower;int loads;
 PropCombatArt(PhoneCanvas canvas){c=canvas;}
 void prepare(){
  boolean lab=c.quests.lab.active,needHeal=lab,needNuke=lab||c.game.nuclearShot,needAegis=lab,needArmor=lab,needPower=lab;
  if(lab)for(int i=0;i<BattleProps.availableCount();i++){int id=BattleProps.availableId(i);c.loadout.icon(id);c.loadout.grayIcon(id);}
  for(int i=0;i<c.game.unitCount;i++)for(int k=0;k<3;k++){
   int id=c.game.units[i].kit[k];if(BattleProps.valid(id)){c.loadout.icon(id);c.loadout.grayIcon(id);}
   if(id==AegisRules.ID)needAegis=true;if(id==BattleProps.PURITY||id==BattleProps.SHIELD)needArmor=true;if(id==BattleProps.SLAY)needPower=true;if(AngelRules.is(id))needHeal=true;if(id==BattleProps.NUCLEAR)needNuke=true;
  }
  if(needAegis&&aegis==null){aegis=c.combatRoomArt("prop-aegis");loads++;}
  if((needAegis||needArmor)&&guard==null){guard=c.combatRoomArt("prop-guard");loads++;}
  if(needArmor&&upArmor==null){upArmor=c.combatRoomArt("prop-up-armor");loads++;}
  if(needPower&&upPower==null){upPower=c.combatRoomArt("prop-up-power");loads++;}
  if(needHeal&&heal==null){heal=c.combatRoomArt("prop-heal");loads++;}
  if(needHeal&&angelBullet==null){angelBullet=c.combatRoomArt("angel-bullet");angelImpact=c.combatRoomArt("angel-impact");loads+=2;}
  if(needNuke&&nuclear==null){nuclear=c.combatRoomArt("prop-nuclear-impact");nuclearBullet=c.combatRoomArt("prop-nuclear-bullet");loads+=2;}
 }
 void release(){heal=nuclear=nuclearBullet=angelBullet=angelImpact=aegis=guard=upArmor=upPower=null;}
 boolean projectile(Battle.Ball b,int x,int y){
  if(b.angel>0){if(angelBullet!=null)c.part(angelBullet,Battle.visualFrame(b)%16*32,AngelRules.index(b.angel)*32,32,32,x-16,y-16,false);return true;}
  if(b.nuclear){
   if(c.presentation.effects){
    int dx=b.vx,dy=b.vy,step=Math.max(256,Math.max(Math.abs(dx),Math.abs(dy))/3);
    if(step>0){
     int offX=dx*6/step,offY=dy*6/step;
     for(int i=3;i>=1;i--){
      int tx=x-offX*i,ty=y-offY*i,r=5-i;
      c.oval(tx-r,ty-r,r*2,r*2,i==3?0xe6a23c:i==2?0xf3c864:0xffe7a6);
     }
    }
   }
   if(nuclearBullet!=null)c.part(nuclearBullet,Battle.visualFrame(b)*32,0,32,32,x-16,y-16,false);
   return true;
  }
  if(b.pierce&&c.presentation.effects){c.line(x-3,y-5,x+3,y+5,0xffb6fa);c.line(x-5,y+2,x+5,y-2,0xffffff);}
  return false;
 }
 boolean impact(Battle.Blast b,int x,int y){
  if(b.angel>0){int frame=Math.min(23,b.time);if(angelImpact!=null)c.part(angelImpact,frame%6*64,(AngelRules.index(b.angel)*4+frame/6)*64,64,64,x-32,y-32,false);return true;}
  if(!b.nuclear)return false;
  if(nuclear!=null)c.part(nuclear,Math.min(24,b.time)%5*96,Math.min(24,b.time)/5*96,96,96,x-48,y-48,false);
  return true;
 }
 void actor(Battle.Unit u,int x,int y){
  if(!c.presentation.effects||u.hp<=0)return;
  if(u.aegisTicks>0&&aegis!=null){
   int frame=Math.min(4,(12-u.aegisTicks)/2),cy=y-AegisRules.CENTER_Y;
   int offset=u.aegisLeft?-AegisRules.SHIELD_OFFSET:AegisRules.SHIELD_OFFSET;
   // Keep the original shield on the hit side, including during the final frame.
   int cx=c.g.getClipX(),clipY=c.g.getClipY(),cw=c.g.getClipWidth(),ch=c.g.getClipHeight();
   c.g.clipRect(c.ox+(u.aegisLeft?x-64:x)*c.s,clipY,64*c.s,ch);
   try {
    c.part(aegis,frame%3*64,frame/3*64,64,64,x+offset-32,cy-32,u.aegisLeft);
   } finally {c.g.setClip(cx,clipY,cw,ch);}
  }
  if(u.guardTicks>0&&guard!=null)c.img(guard,x-guard.getWidth()/c.s/2,y-66-Math.max(0,19-u.guardTicks)*3);
  if(u.flashTicks>0){
   Image nativeFx=u.lastBuff==22||u.lastBuff==24?upArmor:u.lastBuff==23?upPower:null;
   if(nativeFx!=null){int frame=Math.min(35,36-u.flashTicks);c.part(nativeFx,frame%6*64,frame/6*64,64,64,x-32,y-87,false);}
  }
  if(u.flashTicks>0&&(u.lastBuff==11+BattleProps.HOLY||u.lastBuff==25||u.lastBuff==AngelRules.HOLY_TICK_FX)){
   int age=36-u.flashTicks,frame=Math.min(23,age*24/36);
   if(heal!=null)c.part(heal,frame%6*56,frame/6*64,56,64,x-28,y-58,false);
   if(u.propHeal>0||u.lastBuff==AngelRules.HOLY_TICK_FX){c.pcCenter("+"+u.propHeal+" HP",x,y-68-age/4);}
  }
 }
}

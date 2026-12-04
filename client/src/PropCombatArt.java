import javax.microedition.lcdui.Image;

/** Prepared native item art plus small code-drawn armor/attack auras. */
final class PropCombatArt {
 final PhoneCanvas c;Image heal,nuclear,nuclearBullet,angelBullet,angelImpact;int loads;
 PropCombatArt(PhoneCanvas canvas){c=canvas;}
 void prepare(){
  boolean needHeal=false,needNuke=c.game.nuclearShot;
  for(int i=0;i<c.game.unitCount;i++)for(int k=0;k<3;k++){
   int id=c.game.units[i].kit[k];if(BattleProps.valid(id)){c.loadout.icon(id);c.loadout.grayIcon(id);}
   if(AngelRules.is(id))needHeal=true;if(id==BattleProps.NUCLEAR)needNuke=true;
  }
  if(needHeal&&heal==null){heal=c.combatRoomArt("prop-heal");loads++;}
  if(needHeal&&angelBullet==null){angelBullet=c.combatRoomArt("angel-bullet");angelImpact=c.combatRoomArt("angel-impact");loads+=2;}
  if(needNuke&&nuclear==null){nuclear=c.combatRoomArt("prop-nuclear-impact");nuclearBullet=c.combatRoomArt("prop-nuclear-bullet");loads+=2;}
 }
 void release(){heal=nuclear=nuclearBullet=angelBullet=angelImpact=null;}
 boolean projectile(Battle.Ball b,int x,int y){
  if(b.angel>0){if(angelBullet!=null)c.part(angelBullet,Battle.visualFrame(b)%16*32,AngelRules.index(b.angel)*32,32,32,x-16,y-16,false);return true;}
  if(b.nuclear){if(nuclearBullet!=null)c.part(nuclearBullet,Battle.visualFrame(b)*32,0,32,32,x-16,y-16,false);return true;}
  if(b.pierce&&c.presentation.effects){c.line(x-3,y-5,x+3,y+5,0xffb6fa);c.line(x-5,y+2,x+5,y-2,0xffffff);}
  return false;
 }
 boolean impact(Battle.Blast b,int x,int y){
  if(b.angel>0){int frame=Math.min(23,b.time);if(angelImpact!=null)c.part(angelImpact,frame%6*64,(AngelRules.index(b.angel)*4+frame/6)*64,64,64,x-32,y-32,false);return true;}
  if(!b.nuclear)return false;
  if(nuclear!=null)c.part(nuclear,Math.min(24,b.time)%5*96,Math.min(24,b.time)/5*96,96,96,x-48,y-48,false);
  return true;
 }
 void ellipse(int x,int y,int w,int h,int color){c.g.setColor(color);c.g.drawArc(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s,0,360);}
 void actor(Battle.Unit u,int x,int y){
  if(!c.presentation.effects||u.hp<=0)return;
  if(u.armorBuff>0||u.angelShield>0){
   boolean pure=u.angelShield>0;
   int glow=pure?0xc1a2ff:0x7af9c8,dark=pure?0x7752bd:0x278c72;
   ellipse(x-22,y-53,44,59,dark);ellipse(x-20,y-51,40,55,glow);
   int pulse=c.frame%24;
   c.line(x-18,y-36-pulse/3,x-14,y-40-pulse/3,glow);c.line(x+18,y-23+pulse/3,x+14,y-19+pulse/3,glow);
   c.line(x-7,y-55,x,y-62,glow);c.line(x,y-62,x+7,y-55,glow);c.line(x+7,y-55,x,y-45,glow);c.line(x,y-45,x-7,y-55,glow);
  }
  if(u.attackBuff>0||u.angelSlayActive){
   int pulse=c.frame%16;
   c.line(x-22,y-14-pulse,x-16,y-31-pulse,0xff6475);c.line(x+22,y-20-pulse,x+16,y-37-pulse,0xffc16d);
   c.line(x-20,y-17-pulse,x-17,y-22-pulse,0xffffff);c.line(x+20,y-23-pulse,x+17,y-28-pulse,0xffefb9);
  }
  if(u.flashTicks>0&&(u.lastBuff==11+BattleProps.HOLY||u.lastBuff==25)){
   int age=36-u.flashTicks,frame=Math.min(23,age*24/36);
   if(heal!=null)c.part(heal,frame%6*56,frame/6*64,56,64,x-28,y-58,false);
   if(u.propHeal>0){c.pcCenter("+"+u.propHeal+" HP",x,y-68-age/4);}
  }
 }
}

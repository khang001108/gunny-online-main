import javax.microedition.lcdui.Image;
/** Original Pet projectile and impact sprites, loaded before battle. */
final class PetProjectileArt {
 final PetFullProjectileArt full=new PetFullProjectileArt();
 final Image[] flight=new Image[5],blast=new Image[4];
 void clear(){full.clear();for(int i=0;i<5;i++)flight[i]=null;for(int i=0;i<4;i++)blast[i]=null;}
 void prepare(PhoneCanvas c){
  clear();full.prepare(c);boolean[] needed=new boolean[5];
  for(int a=0;a<c.game.unitCount;a++){
   PetCombat.Data p=c.game.units[a].pet;
   if(p==null){if(c.onlineBattle()&&c.net.actorPet[a]>=0)for(int k=0;k<5;k++)needed[k]=true;continue;}
   for(int j=0;j<4;j++){int ball=PetProjectileData.ball(p.skills[j]);if(ball>=10005&&ball<=10009)needed[ball-10005]=true;}
  }
  int budget=2500000*c.s*c.s;String[] name={"10002","10003","10004","10005"};
  for(int k=0;k<5;k++)if(needed[k]){
   try{
    flight[k]=c.combatRoomArt("petbullet-"+(10005+k));
    int skill=k==0?25:k==1?34:k==2?28:k==3?31:91,i=PetProjectileData.impact(skill);
    if(blast[i]!=null)continue;
    int bytes=8*((PetProjectileData.COUNT[i]+7)/8)*48*48*4*c.s*c.s;
    if(bytes>budget)continue;
    Image im=c.combatRoomArt("petblast-"+name[i]);
    if(im!=null){blast[i]=im;budget-=bytes;}
   }catch(OutOfMemoryError low){break;}
  }
 }
 boolean projectile(PhoneCanvas c,Battle.Ball b,int x,int y){
  if(b.petSkill>=100)return full.draw(c,b.petSkill,false,b.age/Battle.FLIGHT_SUBSTEPS,x,y);
  int id=PetProjectileData.ball(b.petSkill)-10005;
  if(id<0||id>=5||flight[id]==null)return false;
  c.img(flight[id],x-12,y-12);return true;
 }
 boolean impact(PhoneCanvas c,Battle.Blast b,int x,int y){
  if(b.petSkill>=100)return full.draw(c,b.petSkill,true,b.time,x,y);
  int i=PetProjectileData.impact(b.petSkill);if(i<0||blast[i]==null)return false;
  int frame=Math.min(PetProjectileData.COUNT[i]-1,b.time*PetProjectileData.FPS[i]/30);
  c.part(blast[i],frame%8*48,frame/8*48,48,48,x-24,y-24,false);return true;
 }
}

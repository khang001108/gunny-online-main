import javax.microedition.lcdui.Image;
/** Small page LRU shared by all actors; never retains every projectile in RAM. */
final class PetFullProjectileArt {
 private final Image[] cache=new Image[6];private final String[] keys=new String[6];private int next;
 void clear(){for(int i=0;i<cache.length;i++){cache[i]=null;keys[i]=null;}next=0;}
 Image page(PhoneCanvas c,boolean impact,int id,int page){
  String key="petfull-"+(impact?"impact-":"flight-")+id+"-"+page;
  for(int i=0;i<cache.length;i++)if(key.equals(keys[i]))return cache[i];
  Image im=c.combatRoomArt(key);cache[next]=im;keys[next]=key;next=(next+1)%cache.length;return im;
 }
 void prepare(PhoneCanvas c){
  clear();boolean[] seen=new boolean[PetFullProjectileData.IDS.length];
  for(int actor=0;actor<c.game.unitCount;actor++){
   PetCombat.Data p=c.game.units[actor].pet;if(p==null)continue;
   for(int slot=0;slot<p.skills.length;slot++){int skill=p.skills[slot];int i=PetFullProjectileData.index(skill);if(i<0||seen[i])continue;seen[i]=true;
    int id=PetFullProjectileData.IDS[i];page(c,false,id,0);id=PetFullProjectileData.BLAST[i];
    if(id>0){int count=PetFullProjectileData.count(id,true);for(int n=0;n<(count+15)/16;n++)page(c,true,id,n);}
   }
  }
 }
 boolean draw(PhoneCanvas c,int skill,boolean impact,int age,int x,int y){
  int i=PetFullProjectileData.index(skill);if(i<0)return false;int id=impact?PetFullProjectileData.BLAST[i]:PetFullProjectileData.IDS[i];if(id<0)return false;
  int count=PetFullProjectileData.count(id,impact);if(count<1)return false;int f=age*PetFullProjectileData.fps(id,impact)/30;
  f=impact?Math.min(count-1,f):f%count;int tile=impact?64:24,columns=256/tile,per=columns*columns;
  Image im=page(c,impact,id,f/per);if(im==null)return false;int index=f%per;
  c.part(im,index%columns*tile,index/columns*tile,tile,tile,x-tile/2,y-tile/2,false);return true;
 }
}

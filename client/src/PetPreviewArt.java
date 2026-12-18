import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.Sprite;
/** Native-resolution preview. At most one 128x128 logical atlas in memory. */
final class PetPreviewArt {
 private Image page;private int species=-1,action=-1,index=-1,density=-1;private boolean failed;
 void clear(){page=null;species=action=index=density=-1;failed=false;}
 boolean draw(PhoneCanvas c,int pet,int act,long age,int x,int y){
  if(pet<0||pet>=PetPreviewData.FRAMES.length||act<0||act>1)return false;
  int f=PetAnimationData.frame(pet,act,age,true);if(f<0)return false;
  int[] r=PetPreviewData.FRAMES[pet][act][f];
  if(species!=pet||action!=act||index!=r[0]||density!=c.s){
   clear();species=pet;action=act;index=r[0];density=c.s;
   try{page=c.combatRoomArt("petui-"+pet+"-"+act+"-"+index);}catch(OutOfMemoryError e){failed=true;}
  }
  if(failed||page==null)return false;
  int s=c.s;if((r[1]+r[3])*s>page.getWidth()||(r[2]+r[4])*s>page.getHeight())return false;
  c.g.drawRegion(page,r[1]*s,r[2]*s,r[3]*s,r[4]*s,Sprite.TRANS_NONE,c.ox+(x+r[5])*s,c.oy+(y+r[6])*s,Graphics.TOP|Graphics.LEFT);
  return true;
 }
}

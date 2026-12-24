/** Permission-gated icon picker; inventory grants use the normal durable Pet operation. */
final class PetFragmentCheats {
 final PhoneCanvas c;boolean opened;int selected;
 PetFragmentCheats(PhoneCanvas canvas){c=canvas;}
 int[] box(int i){return new int[]{26+(i%9)*30,69+(i/9)*32,26,27};}
 void draw(){
  c.panel(16,44,288,133);c.pcCenter("Mảnh Pet • Mỗi lần nhận 10 mảnh",160,51);
  for(int i=0;i<PetPcCatalog.COUNT;i++){int[] b=box(i);c.img(c.bag.pet.fragmentIcon(i),b[0]+2,b[1]+2);if(i==selected)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
  c.pcCenter(c.pcShort(PetPcCatalog.NAMES[selected],260),160,166);
  c.pcCenter("OK: nhận • Phím phải: trở về",160,185);
 }
 void grant(){if(!c.cheatAllowed())return;c.pets.submit("fragmentgrant",selected,0,10);if(!c.onlineAccount())c.message("Đã thêm 10 mảnh "+PetPcCatalog.NAMES[selected]);}
 void key(int key,int dir,boolean ok){if(key==-7){opened=false;return;}if(dir==1)selected=(selected+26)%27;if(dir==2)selected=(selected+1)%27;if(dir==4)selected=(selected+18)%27;if(dir==8)selected=(selected+9)%27;if(ok||key==-6)grant();}
 void pointer(int x,int y){for(int i=0;i<27;i++)if(BagScreen.contains(box(i),x,y)){selected=i;grant();return;}if(y>=180)opened=false;}
}

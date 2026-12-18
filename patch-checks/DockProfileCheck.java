import java.lang.reflect.Field;
import java.util.Arrays;
import sun.misc.Unsafe;
import javax.microedition.lcdui.Image;
public final class DockProfileCheck {
 static int assertions;
 static void check(boolean ok,String msg){assertions++;if(!ok)throw new AssertionError(msg);}
 static int cx(int[] r){return r[0]+r[2]/2;}
 static int cy(int[] r){return r[1]+r[3]/2;}
 static int bottom(int[] r){return r[1]+r[3];}
 static boolean overlap(int[] a,int[] b){return a[0]<b[0]+b[2]&&b[0]<a[0]+a[2]&&a[1]<b[1]+b[3]&&b[1]<a[1]+a[3];}
 static boolean inside(int[] a,int[] b){return a[0]>=b[0]&&a[1]>=b[1]&&a[0]+a[2]<=b[0]+b[2]&&bottom(a)<=bottom(b);}
 public static void main(String[] args)throws Exception{
  Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);Unsafe u=(Unsafe)f.get(null);
  PhoneCanvas c=(PhoneCanvas)u.allocateInstance(PhoneCanvas.class);
  c.mode=8;
  BagScreen b=new BagScreen(c);
  OnlineClient net=(OnlineClient)u.allocateInstance(OnlineClient.class);
  Field owner=OnlineClient.class.getDeclaredField("c");owner.setAccessible(true);owner.set(net,c);
  OnlineRooms browser=new OnlineRooms(net);
  RoomLoadout room=(RoomLoadout)u.allocateInstance(RoomLoadout.class);
  OnlineSocial social=new OnlineSocial(net);
  check(PetToolbar.IDS[2]==PetToolbar.TOOL&&PetToolbar.IDS[1]==42,"pet beside bag");
  check(PetToolbar.IDS[PetToolbar.IDS.length-1]==47,"exit remains last");
  for(int kind=0;kind<2;kind++){
   boolean waiting=kind==1;int[] centers=waiting?PetToolbar.ROOM_X:PetToolbar.BROWSER_X;int width=waiting?205:320;
   int end=0;
   for(int i=0;i<PetToolbar.IDS.length;i++){
    int id=PetToolbar.IDS[i],left=PetToolbar.cellLeft(i,waiting),w=PetToolbar.cellWidth(i,waiting);
    check(left==end&&w>0,"tile coverage");end=left+w;
    check(centers[i]>=left&&centers[i]<end,"center in its control");
    check(id==PetToolbar.TOOL||id==QuestScreen.TOOL||PetToolbar.art(id)>=0&&PetToolbar.art(id)<5,"valid art index");
    for(int x=left;x<end;x++){
     check(PetToolbar.hit(x,waiting)==id,"exact dock hit");
     check((waiting?room.toolbarHit(x,220):browser.toolHit(x,220))==id,"real toolbar input");
    }
   }
   check(end==width&&PetToolbar.hit(-1,waiting)==-1&&PetToolbar.hit(width,waiting)==-1,"dock bounds");
   check((waiting?room.toolbarHit(70,194):browser.toolHit(70,194))==-1,"above dock ignored");
  }
  int[] ids={0,1,2,3,4,5,6,7,10,11,12,13,14,15,16,17};
  for(int profile=0;profile<2;profile++){
   boolean wide=profile==1;c.wideLayout=wide?new Native360Layout(c):null;
   FriendProfileLayout l=new FriendProfileLayout(wide);int[] frame=l.frame(),cl=l.close(),toggle=l.toggle(),hero=l.portrait();
   check(inside(cl,frame)&&inside(toggle,frame)&&inside(hero,frame),"frame controls inside");
   check(!overlap(cl,toggle),"close/toggle not overlapping");
   check(bottom(hero)<=l.statsY(),"portrait above stats");
   check(social.infoToggleHit(cx(toggle),cy(toggle)),"profile toggle hit");
   check(!social.infoToggleHit(cx(cl),cy(cl)),"X not toggle");
   for(int i=0;i<ids.length;i++){
    int id=ids[i];int[] r=l.slot(id);
    check(inside(r,frame)&&bottom(r)<=l.statsY(),"slot above stats");
    check(r[1]>=l.nameY()+11,"slot clear of name");
    check(!overlap(r,hero),"slot clear of portrait");
    check(Arrays.equals(r,social.infoBox(id)),"same input layout");
    for(int j=i+1;j<ids.length;j++)check(!overlap(r,l.slot(ids[j])),"slot overlap "+id+" and "+ids[j]);
    if(id>=FriendProfileLayout.FIRST_RESERVED)check(!social.infoHas(id),"reserved never clickable");
   }
   Arrays.fill(social.infoIcons,(Image)u.allocateInstance(Image.class));social.infoWing=0;
   for(int id=0;id<=7;id++)check(social.infoHas(id),"real item inspectable");
   check(social.infoHas(10),"face inspectable");
   social.infoFocus=0;social.infoMove(8);check(social.infoFocus==1,"keyboard down hat to hair");
   social.infoFocus=0;social.infoMove(2);check(social.infoFocus==4,"keyboard right hat to glasses");
   social.infoFocus=5;social.infoMove(8);check(social.infoFocus==10,"keyboard down eyes to face");
   check(l.statsY()+3*l.statsStep()<=bottom(frame)-4,"stats fit bottom");
   if(!wide){
     int[] r=PcBagLayout.gridPanelExtension();
     int[] panel={3+r[0],8+r[1],r[2],r[4]};
     for(int i=0;i<BagScreen.PAGE;i++)check(inside(b.box(i),panel),"all 25 cells backed by panel");
     check(bottom(panel)>bottom(b.box(24))&&bottom(panel)<b.pageLabelY(),"frame border between grid and page");
   }
  }
  System.out.println("PASS "+assertions+" toolbar, profile, grid backing and hit assertions");
 }
}

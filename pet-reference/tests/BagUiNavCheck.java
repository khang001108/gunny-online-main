import java.lang.reflect.*;
public class BagUiNavCheck {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
  Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);sun.misc.Unsafe u=(sun.misc.Unsafe)f.get(null);
  PhoneCanvas c=(PhoneCanvas)u.allocateInstance(PhoneCanvas.class);c.mode=8;
  Field v=PhoneCanvas.class.getDeclaredField("vip");v.setAccessible(true);v.set(c,new VipSystem(c));Field ov=PhoneCanvas.class.getDeclaredField("offlineVip");ov.setAccessible(true);ov.set(c,new OfflineVip());Field l=PhoneCanvas.class.getDeclaredField("look");l.setAccessible(true);l.set(c,new int[6]);BagScreen b=new BagScreen(c);
  for(int wide=0;wide<2;wide++){
   Field w=PhoneCanvas.class.getDeclaredField("wideLayout");w.setAccessible(true);w.set(c,wide==1?new Native360Layout(c):null);
   for(int t=0;t<3;t++) {int[] box=b.tabBox(t);int id=t==2?44:25+t;int[] actual=b.box(id);for(int i=0;i<4;i++)ok(actual[i]==box[i],"same rect");
    for(int x=box[0];x<box[0]+box[2];x++)for(int y=box[1];y<box[1]+box[3];y++)ok(b.tabHit(x,y)==t,"hit");
    ok(b.tabHit(box[0]-1,box[1])==-1,"outside");
   }
   for(int row=0;row<5;row++){b.focus=4+row*5;b.move(2);ok(b.focus==(row<2?25:row<4?26:44),"grid to tab");}
   b.focus=25;b.move(8);ok(b.focus==26,"down 1");b.move(8);ok(b.focus==44,"down 2");b.move(4);ok(b.focus==26,"up 1");b.move(4);ok(b.focus==25,"up 2");
   b.focus=41;b.move(2);ok(b.focus==43,"wing to hide");b.move(2);ok(b.focus==(wide==1?37:42),"hide to face");b.move(1);ok(b.focus==43,"face to hide");b.move(1);ok(b.focus==41,"hide to wing");
  }
  System.out.println("PASS "+checks+" tab hit/navigation checks using actual BagScreen");
 }
}

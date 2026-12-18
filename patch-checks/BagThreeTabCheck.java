import java.lang.reflect.Field;
import sun.misc.Unsafe;
public final class BagThreeTabCheck {
 static int n;
 static void check(boolean ok,String msg){n++;if(!ok)throw new AssertionError(msg);}
 static boolean overlaps(int[] a,int[] b){return a[0]<b[0]+b[2]&&b[0]<a[0]+a[2]&&a[1]<b[1]+b[3]&&b[1]<a[1]+a[3];}
 public static void main(String[] args)throws Exception {
  Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);Unsafe u=(Unsafe)f.get(null);
  PhoneCanvas c=(PhoneCanvas)u.allocateInstance(PhoneCanvas.class);c.mode=8;
  BagScreen b=new BagScreen(c);
  for(int profile=0;profile<2;profile++){
   c.wideLayout=profile==0?null:new Native360Layout(c);int h=profile==0?240:180;
   int[] gear={31,32,33,34,35,36,37,41,42,43},fashion={31,32,33,34,35,36,42,43};
   for(int tab=0;tab<3;tab++){
    b.tab=tab;
    for(int id=0;id<=44;id++)if(b.valid(id)){
     int[] a=b.box(id);check(a[0]>=0&&a[1]>=0&&a[2]>0&&a[3]>0&&a[0]+a[2]<=320&&a[1]+a[3]<=h,"bounds "+profile+" "+tab+" "+id);
    }
    for(int t=0;t<3;t++){int[] a=b.tabBox(t);check(b.tabHit(a[0]+a[2]/2,a[1]+a[3]/2)==t,"tab hit");
       check(a[0]==285&&a[2]==30&&a[0]+a[2]<=320,"right edge");
       for(int cell=0;cell<25;cell++)check(!overlaps(a,b.box(cell)),"grid overlap");
       for(int id:new int[]{27,28,30,38})check(!overlaps(a,b.box(id)),"control overlap "+id);
       for(int other=0;other<3;other++)if(other!=t)check(!overlaps(a,b.tabBox(other)),"tabs overlap");
       for(int x=a[0];x<a[0]+a[2];x++)for(int y=a[1];y<a[1]+a[3];y++)check(b.tabHit(x,y)==t,"hit area");}
    check(b.tabBox(0)[1]<b.tabBox(2)[1]&&b.tabBox(2)[1]<b.tabBox(1)[1],"order");
    if(tab==0){for(int id:gear)check(b.valid(id),"gear visible");for(int id:new int[]{31,32,33,34,35,36,42})check(b.reservedSlot(id),"gear placeholder");}
    else if(tab==1){for(int id:fashion){check(b.valid(id),"fashion visible");check(!b.reservedSlot(id),"fashion real");}check(!b.valid(37)&&!b.valid(41),"no duplicate weapon/wing");}
    else for(int id:gear)check(!b.valid(id),"props hides gear");
    for(int id=31;id<=43;id++)if(b.valid(id))for(int j=id+1;j<=43;j++)if(b.valid(j))check(!overlaps(b.box(id),b.box(j)),"slots overlap "+id+","+j);
    if(tab==2)check(b.nearestWorn(b.box(0))==30,"props left focus safe");
   }
  }
  System.out.println("PASS "+n+" layout, hit and tab assertions");
 }
}

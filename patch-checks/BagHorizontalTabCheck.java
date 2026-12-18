import java.lang.reflect.Field;
import sun.misc.Unsafe;

public final class BagHorizontalTabCheck {
    static int assertions;
    static void check(boolean ok,String message) {
        assertions++;
        if(!ok)throw new AssertionError(message);
    }
    static boolean overlap(int[] a,int[] b) {
        return a[0]<b[0]+b[2]&&b[0]<a[0]+a[2]
            &&a[1]<b[1]+b[3]&&b[1]<a[1]+a[3];
    }
    static int idx(int tab) {return tab==2?44:25+tab;}
    public static void main(String[] args)throws Exception {
        Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        Unsafe u=(Unsafe)f.get(null);
        PhoneCanvas c=(PhoneCanvas)u.allocateInstance(PhoneCanvas.class);
        c.mode=8;
        BagScreen b=new BagScreen(c);
        int[] visual={0,2,1};
        for(int profile=0;profile<2;profile++){
            c.wideLayout=profile==0?null:new Native360Layout(c);
            int h=profile==0?240:180;
            for(int selected=0;selected<3;selected++){
                b.tab=selected;
                for(int t=0;t<3;t++){
                    int[] r=b.tabBox(t);
                    check(r[0]>=151&&r[0]+r[2]<=320&&r[1]>=0&&r[1]+r[3]<=h,"bounds");
                    check(r[2]>=52&&r[2]>r[3],"horizontal");
                    check(b.tabHit(r[0]+r[2]/2,r[1]+r[3]/2)==t,"center hit");
                    check(b.tabHit(r[0],r[1])==t,"first pixel hit");
                    check(b.tabHit(r[0]+r[2]-1,r[1]+r[3]-1)==t,"last pixel hit");
                    check(b.tabHit(r[0]+r[2],r[1])==-1,"right edge excluded");
                    check(b.tabHit(r[0],r[1]+r[3])==-1,"bottom edge excluded");
                    check(!overlap(r,b.box(30))&&!overlap(r,b.box(38)),"header or close collision");
                    for(int i=0;i<BagScreen.PAGE;i++)check(!overlap(r,b.box(i)),"inventory overlap");
                    for(int i=31;i<=43;i++)if(b.valid(i))check(!overlap(r,b.box(i)),"worn overlap");
                    for(int j=t+1;j<3;j++)check(!overlap(r,b.tabBox(j)),"tab overlap");
                    b.focus=idx(t);b.move(4);check(b.focus==30,"up to filter");
                    b.focus=idx(t);b.move(8);check(b.focus>=0&&b.focus<5,"down to top row");
                }
                check(b.tabBox(visual[0])[0]<b.tabBox(visual[1])[0]&&b.tabBox(visual[1])[0]<b.tabBox(visual[2])[0],"visual order");
                b.focus=25;b.move(2);check(b.focus==44,"equipment right to props");
                b.move(2);check(b.focus==26,"props right to fashion");
                b.move(1);check(b.focus==44,"fashion left to props");
                b.move(1);check(b.focus==25,"props left to equipment");
                for(int i=0;i<5;i++){
                    b.focus=i;b.move(4);
                    check(b.focus==25||b.focus==26||b.focus==44,"grid up to tabs");
                }
                b.focus=30;b.move(8);check(b.focus==idx(selected),"filter down to active");
            }
        }
        System.out.println("PASS "+assertions+" horizontal tab, bounds, touch and navigation assertions");
    }
}

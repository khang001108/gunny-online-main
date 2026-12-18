import java.lang.reflect.Field;
import java.util.Arrays;
import sun.misc.Unsafe;

/** Headless logical geometry and hit testing on both canvas profiles. */
public final class BagAlignmentCheck {
    static int assertions;
    static void check(boolean ok,String message){assertions++;if(!ok)throw new AssertionError(message);}
    static boolean overlap(int[] a,int[] b){return a[0]<b[0]+b[2]&&b[0]<a[0]+a[2]&&a[1]<b[1]+b[3]&&b[1]<a[1]+a[3];}
    static int bottom(int[] rect){return rect[1]+rect[3];}
    static int centerX(int[] rect){return rect[0]+rect[2]/2;}
    static int centerY(int[] rect){return rect[1]+rect[3]/2;}
    public static void main(String[] args)throws Exception{
        Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);
        PhoneCanvas c=(PhoneCanvas)((Unsafe)f.get(null)).allocateInstance(PhoneCanvas.class);
        c.mode=8;
        BagScreen b=new BagScreen(c);
        Ranking793 ranking=new Ranking793(c);
        int[] order={0,2,1}, gear={31,32,33,34,35,36,37,42,43}, fashion={31,32,33,34,35,36,41,42,43};
        for(int profile=0;profile<2;profile++){
            boolean wide=profile==1;int h=wide?180:240;
            c.wideLayout=wide?new Native360Layout(c):null;
            b.tab=0;
            int[][] gearBoxes=new int[gear.length][];
            for(int i=0;i<gear.length;i++)gearBoxes[i]=b.box(gear[i]);
            for(int t=0;t<3;t++){
                b.tab=t;
                int[] first=b.box(0),last=b.box(24),prev=b.box(27),next=b.box(28),label=b.box(30),close=b.box(38);
                check(b.tabBox(0)[1]==first[1],"top aligned");
                check(bottom(b.tabBox(1))==bottom(last),"bottom aligned");
                check(bottom(prev)<=first[1]&&bottom(next)<=first[1],"arrows above grid");
                check(prev[0]+prev[2]<=label[0]&&label[0]+label[2]<=next[0],"arrows flank title");
                check(b.pageLabelY()>bottom(last)&&b.pageLabelY()+(wide?8:11)<h-3,"page label clear of last row");
                check(b.touchHit(centerX(prev),centerY(prev))==27,"previous hit");
                check(b.touchHit(centerX(next),centerY(next))==28,"next hit");
                check(b.touchHit(centerX(close),centerY(close))==38,"close hit");
                check(Arrays.equals(close,PcBagLayout.closeBox(wide,false)),"bag and pet close box shared");
                check(close[0]+close[2]<311&&close[1]>(wide?2:8),"close inside frame");
                for(int id=0;id<=44;id++)if(b.valid(id)){
                    int[] r=b.box(id);
                    check(r[0]>=0&&r[1]>=0&&r[2]>0&&r[3]>0&&r[0]+r[2]<=320&&bottom(r)<=h,"bounds "+id);
                    for(int j=id+1;j<=44;j++)if(b.valid(j))check(!overlap(r,b.box(j)),"controls overlap "+id+","+j);
                }
                for(int k=0;k<3;k++){
                    int tab=order[k];int[] r=b.tabBox(tab);
                    check(r[0]>last[0]+last[2]&&r[0]+r[2]<314,"right side");
                    check(b.tabHit(r[0],r[1])==tab&&b.tabHit(r[0]+r[2]-1,bottom(r)-1)==tab,"tab edges");
                    check(b.tabHit(r[0]+r[2],r[1])==-1&&b.tabHit(r[0],bottom(r))==-1,"tab edge exclusive");
                    if(k<2)check(b.tabBox(order[k+1])[1]==bottom(r)+1,"even gap");
                }
                for(int id:t==1?fashion:gear)check(b.valid(id),"expected slot "+id);
                if(t==1){
                    int[] eye=b.box(36),wing=b.box(41),face=b.box(42);
                    check(!b.valid(37)&&!b.reservedSlot(41)&&"Cánh".equals(b.slotLabel(41)),"fashion wing");
                    check(wing[0]==eye[0]&&wing[1]>eye[1]&&wing[1]-eye[1]==face[1]-wing[1],"wing directly under eye, face below");
                }else{
                    check(!b.valid(41),"no wing in gear or props");
                    for(int i=0;i<gear.length;i++)check(Arrays.equals(gearBoxes[i],b.box(gear[i])),"props same gear layout");
                    check(b.reservedSlot(31)&&b.reservedSlot(42),"reserved accessories");
                }
                b.focus=25;b.move(8);check(b.focus==44,"down to props");b.move(8);check(b.focus==26,"down to fashion");
                b.move(4);check(b.focus==44,"up to props");b.move(4);check(b.focus==25,"up to equip");
                b.focus=0;b.move(4);check(b.focus==27,"keyboard previous");
                b.focus=4;b.move(4);check(b.focus==28,"keyboard next");
                for(int i=4;i<25;i+=5){
                    int y=centerY(b.box(i));int expected=b.tabHit(b.tabBox(0)[0],y);
                    b.focus=i;b.move(2);
                    check(b.focus==(expected==0?25:expected==2?44:26),"keyboard grid to aligned tab "+i);
                }
            }
            int[] rc=PcBagLayout.closeBox(wide,true);
            ranking.opened=true;ranking.pointer(centerX(rc),centerY(rc));check(!ranking.opened,"ranking close touch");
        }
        System.out.println("PASS "+assertions+" geometry, alignment, slot, hit and keyboard assertions");
    }
}

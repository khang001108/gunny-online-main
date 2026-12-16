import java.util.Arrays;
public class GenderOutfitsCheck {
 static int n; static void check(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args){
  int[] a=GenderOutfits.empty(); int[] male={10,12,13,4,15,2}; int[] female={20,22,23,6,25,3};
  GenderOutfits.capture(a,0,0,253,male);
  GenderOutfits.capture(a,1,0,253,female);
  int[] m=GenderOutfits.restore(a,0,0,252,female,(k,id)->true);
  int[] f=GenderOutfits.restore(a,1,0,253,male,(k,id)->true);
  check(m[1]==252);check(Arrays.equals(Arrays.copyOfRange(m,2,8),male));check(Arrays.equals(Arrays.copyOfRange(f,2,8),female));check(f[1]==253);
  m=GenderOutfits.restore(a,0,0,253,female,(k,id)->id==0||k!=2);check(m[2]==0);check(m[3]==12);check(a[2]==10);
  GenderOutfits.capture(a,0,3,3,male);m=GenderOutfits.restore(a,0,0,252,female,(k,id)->true);check(m[0]==3&&m[1]==2);
  CloudStore.Profile p=new CloudStore.Profile("test","test");p.gender=0;p.wornMask=125;p.look=new int[]{0,0,0,0,0,0};
  CloudStore.Memory store=new CloudStore.Memory();store.switchGender(p,1);check(p.gender==1&&p.genderOutfits[1]==124);store.switchGender(p,0);check(p.gender==0&&p.wornMask==125);
  System.out.println("PASS "+n+" outfit checks");
 }
}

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
  // First visit must preserve hidden state of compatible/shared suit.
  int[] first=GenderOutfits.restore(GenderOutfits.empty(),1,14,127,male,true,(k,id)->true);
  check(first[0]==14&&first[1]==127&&first[8]==1);
  // A round trip restores original IDs even if not owned by the other gender.
  int[] both=GenderOutfits.empty();GenderOutfits.capture(both,0,14,255,male,true);
  int[] other=GenderOutfits.restore(both,1,14,255,male,true,(k,id)->k==1||id==0);
  GenderOutfits.capture(both,1,other[0],other[1],Arrays.copyOfRange(other,2,8),other[8]!=0);
  int[] back=GenderOutfits.restore(both,0,other[0],other[1],Arrays.copyOfRange(other,2,8),other[8]!=0,(k,id)->true);
  check(back[0]==14&&back[1]==255&&back[8]==1&&Arrays.equals(Arrays.copyOfRange(back,2,8),male));
  System.out.println("PASS "+n+" outfit checks");
 }
}

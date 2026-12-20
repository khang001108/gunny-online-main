/** Shared 27-family source catalog; stable original species indices. */
final class PetPcCatalog {
 static final int COUNT=27,UNLOCK=25,MAX_LEVEL=60,MAX_HUNGER=10000;
 static final int[] BASE=PetFullCatalog.BASE,XP={0,55,243,757,1924,4201,8193,14656,24511,38848,58936,86233,122391,169270,228945,303708,396087,508848,645004,782522,933792,1100189,1283225,1484566,1706040,1949661,2217645,2512427,2836688,3177161,3534658,3910030,4304171,4718018,5152558,5608825,6087906,6590940,7119126,7652594,8191396,8735587,9285219,9840348,10401028,10967315,11539265,12116934,12700380,13289661,13937869,14650899,15435231,16297996,17247038,18290985,19439325,20702500,22091993,23620435};
 static final String[] NAMES=PetFullCatalog.NAMES;
 static final String[][] FORMS=PetFullCatalog.FORMS;
 static final int[] ATTACK_AUDIO={170,171,172,173,0,0,0,0,0,0,0,0,0,0,0,0,0,0,609,603,0,615,621,0,0,0,0};
 static final int[] SKILL_ID=PetFullCatalog.SKILL_ID,MP=PetFullCatalog.MP,COOLDOWN=PetFullCatalog.COOLDOWN;
 static final String[] SKILL_NAME=PetFullCatalog.SKILL_NAME,DESCRIPTION=PetFullCatalog.DESCRIPTION;
 static final int[][] RULES=PetFullCatalog.RULES;
 static int level(int gp){int i=0;while(i+1<XP.length&&gp>=XP[i+1])i++;return i+1;}
 static int form(int lv){return lv>=50?2:lv>=40?1:0;}
 static int slots(int lv){return lv>=50?4:lv>=30?3:lv>=20?2:1;}
 static boolean active(int id){return PetSpecialSkills.isActive(id);}
 static int index(int id){int lo=0,hi=SKILL_ID.length-1;while(lo<=hi){int mid=(lo+hi)/2;if(SKILL_ID[mid]==id)return mid;if(SKILL_ID[mid]<id)lo=mid+1;else hi=mid-1;}return -1;}
 static int tree(int species){return species==18?1:species==19?0:species==21?2:species==22?3:species;}
 static int[] learned(int species,int lv){species=tree(species);int[] tmp=new int[40];int n=0;for(int i=0;i<RULES.length;i++){int[] r=RULES[i];if(r[0]!=species||r[1]>lv)continue;for(int j=3;j<r.length;j++)for(int k=n-1;k>=0;k--)if(tmp[k]==r[j]){for(int h=k;h<n-1;h++)tmp[h]=tmp[h+1];n--;}tmp[n++]=r[2];}int[] out=new int[n];System.arraycopy(tmp,0,out,0,n);return out;}
 static boolean knows(int species,int lv,int id){int[] a=learned(species,lv);for(int i=0;i<a.length;i++)if(a[i]==id)return true;return false;}
}

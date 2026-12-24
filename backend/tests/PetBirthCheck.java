import java.util.Arrays;

/** Starting rarity, source thresholds and preservation of existing saved pets. */
public final class PetBirthCheck {
 static int checks;
 static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  PetState state=new PetState();int money=999999;
  for(int i=0;i<27;i++){
   money=state.change("adopt",i,0,1,70,money);
   ok(state.level(i)==1&&state.stars[i]==1&&state.starExp[i]==0,"all newly adopted pets begin at level one and one star");
   for(int j=0;j<5;j++)ok(state.stat(i,j)==PetState.growthStat(i,j,1,1),"birth uses source one-star base without level growth");
  }
  ok(state.stat(0,0)==117&&state.stat(0,1)==2&&state.stat(0,2)==3,"starter source one-star base values");
  state.items[3]=1000;state.change("star",0,3,1000,70,money);
  ok(state.stars[0]==2&&state.starExp[0]==0&&state.items[3]==952,"one to two consumes only 48 dew for 480 EXP");
  state.change("star",0,3,952,70,money);
  ok(state.stars[0]==3&&state.items[3]==752,"two to three costs 2000 EXP and stops at next rank");
  state.items[3]=2000;state.change("star",0,3,1000,70,money);
  ok(state.stars[0]==3&&state.starExp[0]==10000,"existing three to four progression stays unchanged");
  state.change("star",0,3,1000,70,money);ok(state.stars[0]==4&&state.items[3]==0,"three to four still costs 20000 EXP");
  state.stars[14]=5;state.gp[14]=PetPcCatalog.XP[49];state.upgradeSkills(14,1);
  byte[] saved=state.encode();PetState restored=new PetState();restored.decode(saved);
  ok(Arrays.equals(saved,restored.encode())&&restored.stars[14]==5&&restored.level(14)==50,"saved rarity and progression are preserved exactly");
  System.out.println("PASS PetBirthCheck: "+checks+" checks");
 }
}

import java.util.*;
/** Exercises real authority handlers, not just catalog presence or icon lookup. */
public final class FullPetCoverageCheck {
 static final class Flat implements Battle.Ground {public boolean solid(int x,int y){return y>=280;}public int surface(int x,int y){return 280;}public void crater(int x,int y,int r){}}
 public static void main(String[] args)throws Exception{
  int active=0,used=0;List<Integer> missing=new ArrayList<>();
  for(int skill:PetPcCatalog.SKILL_ID){
   if(skill<100||!PetPcCatalog.active(skill))continue;
   int species=-1,level=1;for(int[] rule:PetPcCatalog.RULES)if(rule[2]==skill){species=rule[0];level=rule[1];break;}
   if(species<0)throw new AssertionError("Missing species "+skill);
   Battle b=new Battle(new Flat());b.start(true);b.active=0;b.countdown=9999;b.units[0].hp=b.units[0].maxHp=30000;b.units[1].hp=b.units[1].maxHp=30000;
   PetState state=new PetState();state.change("adopt",species,0,1,70,999999);state.active=species;state.gp[species]=PetPcCatalog.XP[Math.max(0,level-1)];Arrays.fill(state.equipped[species],0);state.equipped[species][0]=skill;PetCombat.bind(b,0,state);
   b.units[0].hp=b.units[0].maxHp=30000;PetCombat.Data p=b.units[0].pet;p.mp=100;p.full.fury=3;p.full.shield=15000;p.full.phaseLeft=4;
   active++;if(PetCombat.use(b,0))used++;else missing.add(skill);
  }
  System.out.println("Active source skills exercised: "+used+" / "+active+"; unresolved: "+missing);
  if(!missing.isEmpty())throw new AssertionError("Incomplete authoritative skill coverage");
 }
}

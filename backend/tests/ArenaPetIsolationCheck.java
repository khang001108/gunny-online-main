import java.util.Arrays;
import java.io.*;
import java.util.HexFormat;

/** Arena suppresses runtime pets without changing ownership or other modes. */
public final class ArenaPetIsolationCheck {
 static int checks;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static final class Flat implements Battle.Ground {
  public boolean solid(int x,int y){return y>=280;}
  public int surface(int x,int y){return 280;}
  public void crater(int x,int y,int radius){}
 }
 public static void main(String[] args)throws Exception {
  PetState equipped=new PetState();equipped.fragments[0]=10;
  equipped.change("adopt",0,0,1,50,10000);
  equipped.change("toggle",0,0,1,50,10000);
  equipped.auxiliary=BattleProps.AEGIS;
  byte[] saved=equipped.encode();
  Battle arena=new Battle(new Flat());arena.start(true);arena.petsDisabled=true;
  for(int actor=0;actor<2;actor++){
   Battle.Unit unit=arena.units[actor];unit.experience=Progression.experienceForLevel(50);
   int hp=unit.maxHp,attack=unit.attackBonus,defense=unit.defense;
   PetCombat.bind(arena,actor,equipped);
   check(unit.pet==null,"Arena has no runtime pet for either actor");
   check(unit.maxHp==hp&&unit.attackBonus==attack&&unit.defense==defense,"No pet stats or passive bonuses in Arena");
   check(unit.auxiliary==BattleProps.AEGIS,"Unrelated auxiliary equipment remains usable");
  }
  BotSupportAI.bind(arena,1,0);
  check(arena.units[1].pet==null,"AI cannot inject a pet into Arena");
  // Even a stale/injected runtime skill cannot cast when Arena policy is set.
  PetCombat.Data stale=PetCombat.data(arena.units[arena.active]);stale.species=0;stale.mp=100;stale.skills[0]=37;
  check(!PetCombat.use(arena,0),"Arena rejects active pet skills");
  check(PetCombat.blocked(arena,0)!=null,"Arena reports pet skills disabled");
  check(Arrays.equals(saved,equipped.encode()),"Equipped pet and account data remain byte-identical");
  arena.start(true);
  check(!arena.petsDisabled,"Starting another mode resets Arena-only policy");
  arena.units[0].experience=Progression.experienceForLevel(50);
  PetCombat.bind(arena,0,equipped);
  check(arena.units[0].pet!=null,"Same equipped pet works normally outside Arena");
  check(Arrays.equals(saved,equipped.encode()),"Leaving Arena never unequips pet");
  CloudStore.Profile profile=new CloudStore.Profile("arena-test","Opponent");profile.wins=12;profile.hiddenAccessories=2;profile.forgeLevels[0]=5;profile.jewelry.ids[0]=JewelryCatalog.IDS[23];profile.jewelry.gear[0]=0;profile.jewelry.rank[0]=7;profile.petState=HexFormat.of().formatHex(saved);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();ArenaServer.writeProfileDetails(profile,new DataOutputStream(bytes));DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));check(in.readUnsignedByte()==2&&in.readInt()==12,"Profile trailer preserves hidden accessories and recorded wins");for(int i=0;i<ForgeRules.SLOTS;i++)check(in.readUnsignedByte()==(i==0?5:0),"Exact forge rank");check(in.readShort()==23&&in.readUnsignedByte()==7,"Actual equipped ring and its rank");for(int i=1;i<5;i++)check(in.readShort()==-1&&in.readUnsignedByte()==0,"Unoccupied jewelry slots");check(in.readByte()==BattleProps.AEGIS&&in.available()==0,"Auxiliary item and exact packet length");check(profile.petState.equals(HexFormat.of().formatHex(saved)),"Inspection retains equipped account Pet");
  System.out.println("PASS ArenaPetIsolationCheck: "+checks+" checks");
 }
}

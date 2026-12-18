import java.io.*;
/** Optional snapshot extension, negotiated through TCP API frame kind 3. */
final class PetWire {
 static void write(DataOutputStream out,Battle b)throws IOException{
  out.writeByte(b.unitCount);
  for(int a=0;a<b.unitCount;a++){
   Battle.Unit u=b.units[a];PetCombat.Data p=u.pet;out.writeBoolean(p!=null);if(p==null)continue;
   out.writeInt(u.attackBonus);out.writeInt(u.defense);out.writeInt(u.luck);out.writeShort(u.maxHp);
   out.writeByte(p.species);out.writeByte(p.level);out.writeByte(p.mp);out.writeInt(p.turns);out.writeInt(p.usedTurn);out.writeInt(p.fireTurn);out.writeInt(p.endTurn);
   out.writeByte(p.projectile);out.writeByte(p.anger);out.writeByte(p.armorStacks);out.writeShort(p.armorBonus);out.writeByte(p.initialMp);out.writeByte(p.fx);out.writeByte(p.fxTicks);
   for(int i=0;i<4;i++){out.writeByte(p.skills[i]);out.writeByte(p.cooldown[i]);}
   for(int i=0;i<8;i++){PetCombat.Buff f=p.buffs[i];out.writeBoolean(f!=null);if(f==null)continue;
    int[] v={f.id,f.left,f.attack,f.defense,f.luck,f.hp,f.heal,f.percent,f.reflect,f.reduce,f.stacks,f.immune,f.root,f.friendArmor,f.friendPower};for(int j=0;j<v.length;j++)out.writeShort(v[j]);}
  }
  for(int i=0;i<b.ballCount;i++)out.writeByte(b.balls[i].petSkill);
 }
 static void read(DataInputStream in,Battle b)throws IOException{
  if(in.readUnsignedByte()!=b.unitCount)throw new IOException("Pet actors");
  for(int a=0;a<b.unitCount;a++){
   Battle.Unit u=b.units[a];if(!in.readBoolean()){u.pet=null;continue;}PetCombat.Data p=PetCombat.data(u);
   u.attackBonus=in.readInt();u.defense=in.readInt();u.luck=in.readInt();u.maxHp=in.readUnsignedShort();
   p.species=in.readByte();p.level=in.readUnsignedByte();p.mp=in.readUnsignedByte();p.turns=in.readInt();p.usedTurn=in.readInt();p.fireTurn=in.readInt();p.endTurn=in.readInt();
   p.projectile=in.readUnsignedByte();p.anger=in.readUnsignedByte();p.armorStacks=in.readUnsignedByte();p.armorBonus=in.readUnsignedShort();p.initialMp=in.readUnsignedByte();p.fx=in.readUnsignedByte();p.fxTicks=in.readUnsignedByte();
   if(p.species< -1||p.species>3||p.mp>100||p.level>50||u.maxHp>30000)throw new IOException("Pet battle state");
   for(int i=0;i<4;i++){p.skills[i]=in.readUnsignedByte();p.cooldown[i]=in.readUnsignedByte();if(p.skills[i]!=0&&(p.species<0||!PetPcCatalog.knows(p.species,p.level,p.skills[i])))throw new IOException("Pet skill state");}
   for(int i=0;i<8;i++){if(!in.readBoolean()){p.buffs[i]=null;continue;}PetCombat.Buff f=p.buffs[i];if(f==null)p.buffs[i]=f=new PetCombat.Buff();
    f.id=in.readShort();f.left=in.readShort();f.attack=in.readShort();f.defense=in.readShort();f.luck=in.readShort();f.hp=in.readShort();f.heal=in.readShort();f.percent=in.readShort();f.reflect=in.readShort();f.reduce=in.readShort();f.stacks=in.readShort();f.immune=in.readShort();f.root=in.readShort();f.friendArmor=in.readShort();f.friendPower=in.readShort();if(f.left<1||f.left>32767)throw new IOException("Pet effect timer");}
  }
  for(int i=0;i<b.ballCount;i++)b.balls[i].petSkill=in.readUnsignedByte();
 }
}

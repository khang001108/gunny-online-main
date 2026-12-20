import java.io.*;
/** Optional snapshot extension, negotiated through TCP API frame kind 3. */
final class PetWire {
 static void number(DataOutputStream out,int n,boolean full)throws IOException{if(full)out.writeShort(n);else out.writeByte(n);}
 static int legacyId(int id,boolean full){return full||id<100?id:0;}
 static int number(DataInputStream in,boolean full)throws IOException{return full?in.readUnsignedShort():in.readUnsignedByte();}
 static void write(DataOutputStream out,Battle b)throws IOException{write(out,b,false);}
 static void write(DataOutputStream out,Battle b,boolean effects)throws IOException{write(out,b,effects,false);}
 static void write(DataOutputStream out,Battle b,boolean effects,boolean full)throws IOException{
  out.writeByte(b.unitCount);
  for(int a=0;a<b.unitCount;a++){
   Battle.Unit u=b.units[a];PetCombat.Data p=u.pet;boolean visible=p!=null&&(full||u.npc==0);out.writeBoolean(visible);if(!visible)continue;
   out.writeInt(u.attackBonus);out.writeInt(u.defense);out.writeInt(u.luck);if(full)out.writeInt(u.maxHp);else out.writeShort(u.maxHp);
   out.writeByte(full||p.species<4?p.species:-1);out.writeByte(full?p.level:Math.min(50,p.level));out.writeByte(p.mp);out.writeInt(p.turns);out.writeInt(p.usedTurn);out.writeInt(p.fireTurn);out.writeInt(p.endTurn);
   number(out,legacyId(p.projectile,full),full);out.writeByte(p.anger);out.writeByte(p.armorStacks);out.writeShort(p.armorBonus);out.writeByte(p.initialMp);number(out,full||p.species<4?legacyId(p.fx,full):0,full);number(out,full?p.fxTicks:p.species<4&&p.fx<100?Math.min(255,p.fxTicks):0,full);
   for(int i=0;i<4;i++){number(out,full||p.species<4?legacyId(p.skills[i],full):0,full);out.writeByte(p.cooldown[i]);}
   for(int i=0;i<8;i++){PetCombat.Buff f=p.buffs[i];out.writeBoolean(f!=null);if(f==null)continue;
    int[] v={f.id,f.left,f.attack,f.defense,f.luck,f.hp,f.heal,f.percent,f.reflect,f.reduce,f.stacks,f.immune,f.root,f.friendArmor,f.friendPower};for(int j=0;j<v.length;j++){if(full)out.writeInt(v[j]);else out.writeShort(v[j]);}if(full)out.writeByte(f.owner);}
  }
  if(full)for(int a=0;a<b.unitCount;a++)if(b.units[a].pet!=null)b.units[a].pet.full.write(out);
  for(int i=0;i<b.ballCount;i++)number(out,legacyId(b.balls[i].petSkill,full),full);
  if(effects){for(int i=0;i<b.blastCount;i++)number(out,legacyId(b.blasts[i].petSkill,full),full);for(int a=0;a<b.unitCount;a++)out.writeBoolean(b.units[a].pet!=null&&b.units[a].pet.castWait&&(full||b.units[a].npc==0&&b.units[a].pet.species<4&&b.units[a].pet.fx<100));}
 }
 static void read(DataInputStream in,Battle b)throws IOException{read(in,b,false);}
 static void read(DataInputStream in,Battle b,boolean effects)throws IOException{read(in,b,effects,false);}
 static void read(DataInputStream in,Battle b,boolean effects,boolean full)throws IOException{
  if(in.readUnsignedByte()!=b.unitCount)throw new IOException("Pet actors");
  for(int a=0;a<b.unitCount;a++){
   Battle.Unit u=b.units[a];if(!in.readBoolean()){u.pet=null;continue;}PetCombat.Data p=PetCombat.data(u);
   u.attackBonus=in.readInt();u.defense=in.readInt();u.luck=in.readInt();u.maxHp=full?in.readInt():in.readUnsignedShort();
   p.species=in.readByte();p.level=in.readUnsignedByte();p.mp=in.readUnsignedByte();p.turns=in.readInt();p.usedTurn=in.readInt();p.fireTurn=in.readInt();p.endTurn=in.readInt();
   p.projectile=number(in,full);p.anger=in.readUnsignedByte();p.armorStacks=in.readUnsignedByte();p.armorBonus=in.readUnsignedShort();p.initialMp=in.readUnsignedByte();p.fx=number(in,full);p.fxTicks=number(in,full);
   if(p.species< -1||p.species>=(full?PetPcCatalog.COUNT:4)||p.mp>100||p.level>(full?PetPcCatalog.MAX_LEVEL:50)||u.maxHp<1||u.npc==0&&u.maxHp>30000)throw new IOException("Pet battle state");
   for(int i=0;i<4;i++){p.skills[i]=number(in,full);p.cooldown[i]=in.readUnsignedByte();if(p.skills[i]!=0&&(p.species<0||!PetPcCatalog.knows(p.species,p.level,p.skills[i])))throw new IOException("Pet skill state");}
   for(int i=0;i<8;i++){if(!in.readBoolean()){p.buffs[i]=null;continue;}PetCombat.Buff f=p.buffs[i];if(f==null)p.buffs[i]=f=new PetCombat.Buff();
    f.id=full?in.readInt():in.readShort();f.left=full?in.readInt():in.readShort();f.attack=full?in.readInt():in.readShort();f.defense=full?in.readInt():in.readShort();f.luck=full?in.readInt():in.readShort();f.hp=full?in.readInt():in.readShort();f.heal=full?in.readInt():in.readShort();f.percent=full?in.readInt():in.readShort();f.reflect=full?in.readInt():in.readShort();f.reduce=full?in.readInt():in.readShort();f.stacks=full?in.readInt():in.readShort();f.immune=full?in.readInt():in.readShort();f.root=full?in.readInt():in.readShort();f.friendArmor=full?in.readInt():in.readShort();f.friendPower=full?in.readInt():in.readShort();f.owner=full?in.readByte():-1;if(f.left<1||f.left>32767)throw new IOException("Pet effect timer");}
  }
  if(full)for(int a=0;a<b.unitCount;a++)if(b.units[a].pet!=null)b.units[a].pet.full.read(in);
  for(int i=0;i<b.ballCount;i++)b.balls[i].petSkill=number(in,full);
  for(int i=0;i<b.blastCount;i++)b.blasts[i].petSkill=effects?number(in,full):0;
  for(int a=0;a<b.unitCount;a++){boolean waiting=effects&&in.readBoolean();if(b.units[a].pet!=null)b.units[a].pet.castWait=waiting;else if(waiting)throw new IOException("Pet action actor");}
 }
}

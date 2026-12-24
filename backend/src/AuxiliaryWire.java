import java.io.*;
/** Optional protocol-6 extension; old clients retain their original snapshot. */
final class AuxiliaryWire {
 static void write(DataOutputStream out,Battle b)throws IOException{out.writeByte(1);out.writeByte(b.unitCount);for(int a=0;a<b.unitCount;a++){out.writeByte(b.units[a].auxiliary);for(int i=0;i<b.units[a].propCooldown.length;i++)out.writeByte(b.units[a].propCooldown[i]);}}
 static void read(DataInputStream in,Battle b)throws IOException{if(in.readUnsignedByte()!=1||in.readUnsignedByte()!=b.unitCount)throw new IOException("Auxiliary snapshot");for(int a=0;a<b.unitCount;a++){int id=in.readByte();if(id!=-1&&!AngelRules.stock(id))throw new IOException("Auxiliary item");b.units[a].auxiliary=id;for(int i=0;i<b.units[a].propCooldown.length;i++){int n=in.readUnsignedByte();if(n>2)throw new IOException("Item cooldown");b.units[a].propCooldown[i]=n;}}}
}

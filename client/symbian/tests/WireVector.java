import java.io.*;
final class WireVector {
 public static void main(String[] args)throws Exception {
  DataOutputStream out=new DataOutputStream(new FileOutputStream(args[0]));
  out.writeInt(GameRelease.WIRE_MAGIC);out.writeByte(1);out.writeInt(0x01020304);
  out.writeUTF(new String(new char[]{0,65,0x1ebf,0xd83d,0xde00}));
  out.writeByte(1);out.writeByte(2);out.writeByte(255);
  out.writeInt(3);out.write(new byte[]{0,(byte)128,(byte)255});out.close();
 }
}

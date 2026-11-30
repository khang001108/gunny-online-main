/** Offline EXP record: retain the existing EXP/wins offsets and payout receipt. */
final class ExperienceRecord {
 static final int CURVE=0x58503530, RECEIPT=0x51525033;
 static int get(byte[] b,int at){return (b[at]&255)<<24|(b[at+1]&255)<<16|(b[at+2]&255)<<8|b[at+3]&255;}
 static void put(byte[] b,int at,int v){b[at]=(byte)(v>>>24);b[at+1]=(byte)(v>>>16);b[at+2]=(byte)(v>>>8);b[at+3]=(byte)v;}
 static byte[] migrate(byte[] b){
  if(b==null||b.length<4)throw new IllegalArgumentException("Invalid EXP record");
  int receipt=b.length>=12&&get(b,b.length-8)==RECEIPT?8:0, len=b.length-receipt;
  if(len>=12&&get(b,8)==CURVE)return b;
  if(len!=4&&len!=8)throw new IllegalArgumentException("Unknown EXP record format");
  byte[] next=new byte[12+receipt];put(next,0,Progression.migrateLegacy(get(b,0)));if(len>=8)put(next,4,get(b,4));put(next,8,CURVE);
  if(receipt!=0)System.arraycopy(b,len,next,12,8);return next;
 }
}

/** Shared roster. IDs 0..7 remain compatible with existing profiles. */
final class BotRoster {
 static final String[] NAMES={"Minh Anh","Tuấn Phong","Hoàng Nam","Gia Huy","Ngọc Linh","Thu Hà","Mai Chi","Bảo Ngọc","Lôi Vũ","Thiên Phong","Hắc Long","Tiểu Vy","Băng Nhi","Mộc Lan","Tiểu Tân","Hải Yến","Phong Lôi","Ngân Hà","Thiên Vũ","Ngưu Vương","Huấn Hoa Hồng","Phú Lê","Trường Con","Khá Bảnh"};
 static final int[] SEX={0,0,0,0,1,1,1,1,0,0,0,1,1,1,1,1,1,1,1,1,0,0,0,0};
 static final int[] SKIN={1,3,5,7,0,2,4,6,8,9,2,3,5,7,15,11,14,10,13,12,0,0,0,0};
 // ID 6 (bow) was retired from the catalog and handset assets.
 static final int[] WEAPON={9,0,3,5,2,4,7,1,8,5,8,5,2,9,10,11,12,17,18,19,19,10,11,13};
 static final int[] LEVEL={1,5,10,15,20,60,65,70,55,25,70,35,45,65,8,18,30,44,58,70,70,67,63,60};
 static final int COUNT=NAMES.length, MASK=125;
 // Separate clothing, full hair, eyes and face accessories. No complete suit.
 static final int[][] NEW_LOOKS={{20,0,24,12,0,1},{18,0,25,20,0,6},{31,0,20,15,0,8},{33,0,14,25,0,9},{34,0,22,24,0,5},{41,0,12,3,0,19},
  {35,0,19,4,0,13},{41,0,0,3,0,19},{29,0,25,1,6,16},{8,0,25,16,0,12}};
 static int[] look(int id){
  if(id>=14&&id<COUNT){int[] p=new int[6];System.arraycopy(NEW_LOOKS[id-14],0,p,0,6);return p;}
  return new int[]{id%5,(id+2+id/5)%5,(id+4)%5,(id+1+id/5)%5,(id+3)%5,0};
 }
 static boolean custom(int id){return true;}
 // Phu Le: weapon, clothing, eyes, face accessory; no equipped hair (bit 4).
 static int mask(int id){return id==21?(1|4|32|128):id==22?253:id>=14&&id<COUNT?181:MASK;}
 static int style(int id){return id%4;}
 // Distinct, valid loadouts. Stealth belongs to evasive profiles, not every bot.
 static final int[][] KITS={{2,4,5},{1,2,5},{4,5,2},{0,2,4},{3,2,5},{1,4,5}};
 static final int[][] NEW_KITS={{2,14,13},{4,7,10},{1,7,11},{14,10,13},{7,12,10},{9,11,12},{7,11,12},{9,10,13},{7,8,12},{9,4,11}};
 static int item(int id,int slot){return id>=14&&id<COUNT?NEW_KITS[id-14][slot]:KITS[Math.max(0,id)%KITS.length][slot];}
 static String resource(String name){
  return name;
 }
}

/** Shared roster. IDs 0..7 remain compatible with existing profiles. */
final class BotRoster {
 static final String[] NAMES={"Minh Anh","Tuấn Phong","Hoàng Nam","Gia Huy","Ngọc Linh","Thu Hà","Mai Chi","Bảo Ngọc","Lôi Vũ","Thiên Phong","Hắc Long","Tiểu Vy","Băng Nhi","Mộc Lan"};
 static final int[] SEX={0,0,0,0,1,1,1,1,0,0,0,1,1,1};
 static final int[] SKIN={1,3,5,7,0,2,4,6,8,9,2,3,5,7};
 // ID 6 (bow) was retired from the catalog and handset assets.
 static final int[] WEAPON={9,0,3,5,2,4,7,1,8,5,8,5,2,9};
 static final int[] LEVEL={1,5,10,15,20,60,65,70,55,25,70,35,45,65};
 static final int COUNT=NAMES.length, MASK=125;
 static int[] look(int id){return new int[]{id%5,(id+2+id/5)%5,(id+4)%5,(id+1+id/5)%5,(id+3)%5};}
}

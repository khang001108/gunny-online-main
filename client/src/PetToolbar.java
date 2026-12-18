/** Common navigation for the existing home, room-browser and waiting-room docks. */
final class PetToolbar {
 static final int TOOL=49;
 static final int[] IDS={41,42,TOOL,48,45,46,47};
 static final int[] BROWSER_X={23,68,113,158,203,248,293};
 static final int[] ROOM_X={16,45,74,103,132,161,190};
 static int art(int id){switch(id){case 41:return 0;case 42:return 1;case 45:return 2;case 46:return 3;case 47:return 4;default:return -1;}}
 static String title(int id,boolean room){switch(id){case 41:return "Shop (Z)";case 42:return "Túi (X)";case TOOL:return "Thú cưng";case 48:return "Nhiệm vụ (C)";case 45:return "Bạn bè (V)";case 46:return "Thiết lập (B)";case 47:return room?"Rời phòng (N)":"Về sảnh (N)";default:return "";}}
 static int hit(int x,boolean room){int[] xs=room?ROOM_X:BROWSER_X;int right=room?205:320;if(x<0||x>=right)return -1;for(int i=0;i<xs.length-1;i++)if(x<(xs[i]+xs[i+1]+1)/2)return IDS[i];return IDS[IDS.length-1];}
 static int cellLeft(int i,boolean room){int[] xs=room?ROOM_X:BROWSER_X;return i==0?0:(xs[i-1]+xs[i]+1)/2;}
 static int cellWidth(int i,boolean room){int end=i==IDS.length-1?(room?205:320):cellLeft(i+1,room);return end-cellLeft(i,room);}
 static void open(PhoneCanvas c){c.openBag();c.bag.openPet();}
}

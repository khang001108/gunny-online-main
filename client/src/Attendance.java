import java.io.*;
/** Explicit daily check-in; server date is authoritative for Online. */
final class Attendance {
 static final int CALLBACK=194;final QuestScreen q;final PhoneCanvas c;int today=-1,last=-1,count;boolean loaded,busy;
 Attendance(QuestScreen screen){q=screen;c=q.c;}
 void open(){q.attendanceMode=true;q.error="";if(busy)return;loaded=false;if(c.onlineAccount()){if(!c.net.attendanceCap){c.message("Cập nhật máy chủ điểm danh.");return;}if(c.net.roomId!=0){c.message("Về sảnh để điểm danh.");return;}busy=true;loaded=false;if(!c.net.request("questattendstatus"))busy=false;return;}status(QuestBook.day(System.currentTimeMillis()),q.local.book.attendanceDay,q.local.book.attendanceCount);}
 void status(int now,int signedDay,int signedCount){today=now;last=signedDay;count=signedCount;loaded=true;busy=false;q.chooseAttendanceDay(today>last?nextDay():Math.max(1,displayCount()));}
 boolean claimable(){return loaded&&!busy&&today>last&&(!c.onlineAccount()||c.net.roomId==0);}
 int displayCount(){return loaded&&last>=0&&today<=last&&count==0?7:count;}
 int nextDay(){int done=displayCount();return done>=7?7:done+1;}
 void claim(){if(busy)return;if(!loaded){open();return;}if(c.onlineAccount()){if(!claimable()){c.message("Hôm nay đã điểm danh.");return;}busy=true;if(!c.net.request("questattendance"))busy=false;return;}int day=QuestBook.day(System.currentTimeMillis());QuestBook b=q.local.book;if(!DailyRewards.due(b,day)){status(day,b.attendanceDay,b.attendanceCount);c.message("Hôm nay đã điểm danh.");return;}QuestBook old=b.copy();boolean seventh=DailyRewards.seventh(b);int[] reward=new int[12];if(seventh)reward[9]=1;try{q.gifts.payout.prepare(reward,seventh?2:-1);DailyRewards.checkIn(b,day,Progression.level(c.experience));q.local.grantLocal(reward);if(seventh)b.stageBox(2);if(!q.local.save())throw new IOException("Chưa lưu được điểm danh");status(day,b.attendanceDay,b.attendanceCount);}catch(Exception e){q.local.book=old;status(day,old.attendanceDay,old.attendanceCount);c.popup.notice("Điểm danh",e.getMessage());return;}if(!q.gifts.payout.recover()){q.gifts.blocked();return;}c.bag.list();done(b.attendanceCount,seventh);}
 void done(int count,boolean seventh){busy=false;loaded=true;c.popup.notice("Điểm danh thành công","Đã nhận hòm xu và hòm đá trong Túi.\n"+(seventh?"Đủ 7 ngày: Hộp tài lộc + thẻ VIP 100 EXP.":"Tiến độ: "+count+"/7 ngày."));}
 String rewardLine(int day){return day==7?"Hộp tài lộc + VIP 100":"Hòm xu + Hòm đá";}
 void read(String op,DataInputStream in)throws IOException{int now=in.readInt(),signedDay=in.readInt(),signedCount=in.readUnsignedByte();boolean awarded=in.readBoolean();int vip=in.readInt();if(signedCount>6||vip<0||vip>999999)throw new IOException("Sai điểm danh");c.vip.cards[0]=vip;q.gifts.loaded=false;c.gifts.invalidateStock();status(now,signedDay,signedCount);if(op.equals("questattendance")&&awarded)done(signedCount,signedCount==0);}
}

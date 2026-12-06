/** Offline fictional bot dialogue. Context and characteristic lines rotate independently. */
final class BotDialogue {
 static final int FIRST=20;
 static final int PRIVATE=0;
 static final int INVITE_PB=1;
 static final int INVITE_PVP=2;
 static final int INVITE_PLAY=3;
 static final int REPLY_PUBLIC=4;
 static final int JOIN=5;
 static final int READY=6;
 static final int GO=7;
 static final int CHALLENGE=8;
 static final int BOAST=9;
 static final int TEAM=10;
 static final int WAIT=11;
 static final int READY_GO=12;
 static final int MISS_INSULT=13;
 static final int MISS_SARCASTIC=14;
 static final int BATTLE_BOAST=15;
 static final int LOSE=16;
 static final int WIN=17;
 static final int START=18;
 static final int PLAYER_PRECISE=19;
 static final int HURT=20;
 static final int CRIT=21;
 static final int HIT=22;
 static final int RESCUED=23;
 static final int OWN_POW=24;
 static final int ENEMY_TRIPLE=25;
 static final int FINISH=26;
 static final int TEAM_WIN=27;
 static final int FALL=28;
 static final int HEAL=29;
 static final int ENEMY_POW=30;
 static final int REWARD=31;
 static final int HURT_CRIT=32;
 static final int BIG_HURT=33;
 static final int CORNER=34;
 static final int FRIENDLY_FIRE=35;
 static final int BRICK=36;
 static final int LOW_HP=37;
 static final int ENEMY_BUFF=38;
 static final int ALLY_HIT=39;
 static final int SELF_HIT=40;
 static final int DRAW=41;
 static final String[][] CONTEXT={
  {"Chào bạn! Chơi cùng mình nhé!","Chào bạn, chơi chung với mình nha!","Hi bạn! Làm vài trận với mình nhé?","Chào nhé, vào chơi cùng mình nào!","Bạn ơi, chơi với mình một trận nha!","Hello bạn! Cùng chơi nhé!"},
  {"Có ai đánh phó bản không?","Ai muốn đi phó bản cùng mình?","Có bạn nào đi viễn chinh không?","Đi phó bản với mình nhé!","Ai rảnh vào đánh phó bản nào!","Có ai muốn cùng vượt ải không?"},
  {"Có ai không? Vào phòng chơi với mình nhé!","Ai rảnh vào phòng chơi cùng mình nào!","Có bạn nào muốn đấu chung không?","Vào phòng làm vài trận nhé!","Ai muốn chơi cùng thì vào phòng nha!","Có ai chơi không? Mình đang chờ trong phòng!"},
  {"Ahihi, vào chơi với mình nhé!","Hihi, vào phòng chơi chung nào!","Hehe, vào chơi cùng mình nha!","Ahihi, ai chơi cùng mình không?","Hihi, làm một trận cùng mình nhé!","Hehe, vào phòng mình chơi nào!"},
  {"Ahihi, vào chơi cùng mình nhé!","Hihi, qua phòng mình chơi nha!","Hehe, vào làm một trận nhé!","Vào chơi với mình nào, hihi!","Ahihi, cùng chơi một trận nào!","Hehe, sang phòng mình nhé!"},
  {"Chào mọi người!","Hello cả phòng!","Hi mọi người nhé!","Chào cả nhà!","Mình chào cả phòng nha!","Xin chào mọi người!"},
  {"Sẵn sàng rồi!","Mình sẵn sàng rồi!","Chuẩn bị xong rồi!","Mình đã sẵn sàng!","Xong hết rồi nhé!","Mình chuẩn bị xong nha!"},
  {"Chiến thôi!","Vào trận nào!","Bắt đầu chiến thôi!","Lên nào, chiến thôi!","Cùng chiến nào!","Vào đánh thôi!"},
  {"Ai bắn hay nhất nào?","Xem ai bắn chuẩn nhất!","Ai là tay bắn giỏi nhất nhỉ?","Thử xem ai ngắm chuẩn nào!","Ai bắn đỉnh nhất đây?","Xem tài bắn của ai hơn nhé!"},
  {"Ahihi, chấp hết!","Hihi, mình chấp hết!","Hehe, ai cũng chơi được!","Ahihi, cân hết nhé!","Hihi, không ngán ai!","Hehe, chấp tất cả!"},
  {"Cố lên đồng đội!","Đồng đội ơi, cố lên!","Cả đội cùng cố gắng nhé!","Cố lên cả đội!","Anh em cố lên nào!","Cùng cố gắng nhé đồng đội!","Cố lên, cố lên, sắp tới rồi!"},
  {"Chờ đủ 6 người nhé!","Đợi đủ 6 người nha!","Đủ 6 người rồi hãy chơi!","Chờ thêm cho đủ 6 nhé!","Đợi đủ đội hình 6 người!","Còn thiếu người, chờ đủ 6!"},
  {"Sẵn sàng rồi, chiến thôi!","Xong rồi, vào trận nào!","Chuẩn bị xong, chiến nhé!","Mình sẵn sàng, bắt đầu thôi!","Sẵn sàng cả rồi, vào đánh!","Xong hết rồi, chiến nào!"},
  {"Đồ ăn hại!","Bắn gì tệ thế!","Bắn kiểu gì vậy trời!","Ngắm kém thế!","Bắn vậy mà cũng bắn!","Bắn trượt tệ quá!","Bạn ơi, làm cái gì khó coi quá!"},
  {"Sợ quá cơ! Ahihi","Ui, sợ ghê cơ! Hihi","Ahihi, sợ quá đi!","Hihi, làm mình sợ quá!","Hehe, khiếp quá cơ!","Ôi, đáng sợ quá nhỉ!","Không có đâu!","Nhờn à? Hahaha!"},
  {"Chấp hết!","Cân hết nhé!","Không ngán ai!","Chấp tất cả!","Ai cũng chiến được!","Một mình chấp hết!","Trình là gì mà trình ai chấm?"},
  {"Lần sau sẽ phục thù!","Trận sau sẽ gỡ lại!","Hẹn lần sau trả đũa!","Lần tới sẽ phục thù!","Đợi trận sau mình gỡ!","Lần sau quyết gỡ lại!","Ơi là trời, sao sống nổi vậy trời!"},
  {"Chỉ có thế thôi sao?","Vậy thôi à?","Có vậy thôi hả?","Chỉ được thế này thôi sao?","Thế là hết rồi à?","Tưởng hơn thế chứ!","Ui dời ơi, dễ vãi!"},
  {"Chiến thôi!","Vào trận nào!"},
  {"Ảo thật đấy!","10 điểm, không có nhưng!"},
  {"Ôi bạn ơi!","Đã có ai làm gì đâu!","Ủa gì dợ?","Á, mày chết, tao mách mẹ!"},
  {"Cũng ra gì đấy!","Ghê chưa, ghê chưa!"},
  {"Uy tín luôn!","Ghê chưa, ghê chưa!"},
  {"Được, hảo hán!","Cảm ơn đồng đội nhé!"},
  {"Rồi rồi, mày xong rồi!","Bpow tới đây!"},
  {"Chậm thôi, từ từ thôi Phong ơi!","Ba tia luôn à?"},
  {"Mày không thoát được đâu con trai!","Cẩn thận nhé!"},
  {"Các trưởng lão vất vả quá!","Cả đội làm tốt lắm!"},
  {"Ối dồi ôi!","Rơi mất rồi!"},
  {"Ăn ba tô cơm!","Hồi máu cái đã!"},
  {"Chạy đi các cháu ơi, nổ rồi!","Ui sợ quá, sợ quá!"},
  {"Khoái khoái, chảy nước miếng!","Quà ngon đấy!"},
  {"Cái gì vậy bà nội?","Chí mạng luôn à!"},
  {"Sao mà đỡ được!","Đau thật đấy!"},
  {"Chết mẹ, bị dính bẫy rồi!","Dồn vào góc rồi!"},
  {"Tao lạy mày!","Đồng đội ơi, nhầm rồi!"},
  {"Gạch ống nè!","Ăn gạch nè!"},
  {"Trời ơi, cứu tui với!","Còn ít máu quá!"},
  {"Ui sợ quá, sợ quá!","Lại buff nữa à!"},
  {"Đúng này, hợp lý!","Đồng đội bắn hay!"},
  {"Trời ơi, cái quần què gì đây!","Tự bắn mình rồi!"},
  {"Hòa rồi, trận sau nhé!","Ngang tài ngang sức!"}
 };
 // User-supplied character lines and fictional paraphrases, never new attributed quotations.
 static final String[][] LINES={
  {"Cần cù thì bù siêng năng.","Chỉ có làm thì mới có ăn.","Liều thì ăn nhiều, không liều thì ăn ít.","Không làm mà đòi có ăn thì ăn đầu buồi, ăn cứt.","Đến khi nào mình tự lo được cho bản thân mình rồi muốn yêu ai thì yêu.","Cứ cần cù, cứ siêng năng mà làm.","Muốn có cái ăn thì phải chịu làm.","Dám liều thì ăn nhiều, không liều ăn ít.","Không chịu làm thì đừng đòi có ăn.","Lo được cho mình rồi hãy tính chuyện yêu đương.","Siêng năng mới bù được, phải cần cù.","Có làm mới có cái mà ăn.","Liều nhiều ăn nhiều, ít liều ăn ít.","Đừng mong có ăn khi chẳng chịu làm.","Tự nuôi được bản thân rồi yêu ai cũng được."},
  {"Khổ trước sướng sau thế mới giàu.","Có tiền mới có anh em.","Tiền là thứ quan trọng nhất.","Chịu khổ trước, hưởng sướng sau mới giàu.","Có tiền thì mới có anh em bên cạnh.","Quan trọng nhất vẫn là tiền.","Muốn giàu thì phải khổ trước sướng sau.","Tiền có thì anh em mới có.","Tiền mới là thứ quan trọng hàng đầu.","Vất vả trước, sung sướng sau mới giàu.","Phải có tiền mới có anh em.","Thứ quan trọng nhất chính là tiền."},
  {"Mâm cơm nhỏ, hạnh phúc to.","Chơi gì cũng được, không được chơi đá, chơi cỏ, chơi kẹo, chơi ke, không bao giờ nghiện.","Mâm cơm tuy nhỏ mà hạnh phúc lớn.","Vui chơi gì cũng được, tránh xa đá, cỏ, kẹo, ke, đừng nghiện.","Bữa cơm giản dị, hạnh phúc thật to.","Chơi thì chơi, tuyệt đối không chơi đá, cỏ, kẹo, ke.","Cơm nhỏ thôi mà niềm vui lớn.","Giải trí là được, đừng dính đá, cỏ, kẹo, ke hay nghiện ngập.","Mâm cơm đơn sơ, hạnh phúc vẫn đầy.","Chơi gì cũng được nhưng nói không với đá, cỏ, kẹo, ke.","Một mâm cơm nhỏ, niềm hạnh phúc lớn.","Vui chơi thì được, không chơi ma túy, không để mình nghiện."},
  {"Mày đánh em tao, thì tao đánh mày, thế thôi.","Ở cái xã hội này không có chuyện đúng sai.","Chỉ có kẻ yếu và mạnh, thế thôi.","Vất cả tỷ vào việc chính đáng.","Đánh em tao thì tao đánh lại, đơn giản vậy thôi.","Xã hội này làm gì có chuyện đúng hay sai.","Chỉ phân ra kẻ mạnh với kẻ yếu thôi.","Việc chính đáng thì bỏ cả tỷ cũng được.","Mày đánh em tao thì tao trả lại, thế thôi.","Ở xã hội này, đúng sai không phải chuyện để nói.","Chẳng có gì ngoài kẻ mạnh và kẻ yếu.","Việc chính đáng, cả tỷ cũng bỏ ra."}
 };
 static final String[][] SHORT={
  {"Cần cù thì bù siêng năng.","Chỉ có làm thì mới có ăn.","Liều thì ăn nhiều, không liều thì ăn ít.","Không làm mà đòi có ăn...","Tự lo được rồi muốn yêu ai thì yêu.","Cứ cần cù, siêng năng.","Muốn có cái ăn thì phải chịu làm.","Dám liều ăn nhiều, không liều ăn ít.","Không chịu làm thì đừng đòi có ăn.","Tự lo được rồi hãy yêu.","Siêng năng mới bù được, phải cần cù.","Có làm mới có cái mà ăn.","Liều nhiều ăn nhiều, ít liều ăn ít.","Đừng mong có ăn khi chẳng chịu làm.","Tự lo được rồi yêu ai cũng được."},
  {"Khổ trước sướng sau thế mới giàu.","Có tiền mới có anh em.","Tiền là thứ quan trọng nhất.","Chịu khổ trước, hưởng sướng sau mới giàu.","Có tiền thì mới có anh em bên cạnh.","Quan trọng nhất vẫn là tiền.","Muốn giàu thì phải khổ trước sướng sau.","Tiền có thì anh em mới có.","Tiền mới là thứ quan trọng hàng đầu.","Vất vả trước, sung sướng sau mới giàu.","Phải có tiền mới có anh em.","Thứ quan trọng nhất chính là tiền."},
  {"Mâm cơm nhỏ, hạnh phúc to.","Không chơi đá, cỏ, kẹo, ke!","Mâm cơm tuy nhỏ mà hạnh phúc lớn.","Tránh xa đá, cỏ, kẹo, ke!","Bữa cơm giản dị, hạnh phúc thật to.","Tuyệt đối không chơi đá, cỏ, kẹo, ke.","Cơm nhỏ thôi mà niềm vui lớn.","Đừng dính đá, cỏ, kẹo, ke!","Mâm cơm đơn sơ, hạnh phúc vẫn đầy.","Nói không với đá, cỏ, kẹo, ke.","Một mâm cơm nhỏ, niềm hạnh phúc lớn.","Không ma túy, không nghiện!"},
  {"Mày đánh em tao, thì tao đánh mày, thế thôi.","Ở cái xã hội này không có chuyện đúng sai.","Chỉ có kẻ yếu và mạnh, thế thôi.","Vất cả tỷ vào việc chính đáng.","Đánh em tao thì tao đánh lại.","Xã hội này làm gì có chuyện đúng hay sai.","Chỉ phân ra kẻ mạnh với kẻ yếu thôi.","Việc chính đáng thì bỏ cả tỷ cũng được.","Đánh em tao thì tao trả lại.","Ở xã hội này, đúng sai không phải chuyện để nói.","Chẳng có gì ngoài kẻ mạnh và kẻ yếu.","Việc chính đáng, cả tỷ cũng bỏ ra."}
 };
 final byte[][] contextTurns=new byte[BotRoster.COUNT][CONTEXT.length];
 final int[] turns=new int[4],next=new int[4];
 String variant(int bot,int event){
  String[] lines=CONTEXT[event];
  if(bot<0||bot>=contextTurns.length)return lines[0];
  String extra=bot==FIRST&&event==START?"Cần cù thì bù siêng năng!":bot==FIRST&&event==REWARD?"Có làm thì mới có ăn!":bot==FIRST+2&&event==HEAL?"Mâm cơm nhỏ, hạnh phúc to!":null;
  int size=lines.length+(extra==null?0:1),n=contextTurns[bot][event];
  contextTurns[bot][event]=(byte)((n+1)%size);
  int at=(bot+event+n)%size;
  return at==lines.length?extra:lines[at];
 }
 String pickContext(int bot,int event,boolean bubble){
  String line=pick(bot,null,bubble);return line==null?variant(bot,event):line;
 }
 String pick(int bot,String fallback,boolean bubble){
  int i=bot-FIRST;if(i<0||i>=LINES.length)return fallback;
  boolean special=(turns[i]&1)==0;turns[i]=(turns[i]+1)&1;
  if(!special)return fallback;
  int at=next[i];next[i]=(at+1)%LINES[i].length;
  return (bubble?SHORT:LINES)[i][at];
 }
}

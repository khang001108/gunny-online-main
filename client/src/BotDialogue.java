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
  {"Vào solo không, hay rén?","Rảnh không, làm ván xem trình nào!","Qua phòng tao, thiếu bao cát.","Có dám đấu với bố không?","Vào đây, tao tặng ít kinh nghiệm.","Solo đi, đừng chỉ gáy."},
  {"Thiếu một đứa biết bắn, vào nhanh!","Đi phó bản kiếm đồ nào!","Ai gánh được boss thì vào!","Vào đánh kiến, đừng làm gánh nặng.","Đi PB không, mang theo não nhé!","Kiếm đồng đội, không tuyển bao cát."},
  {"Có thằng nào đủ trình solo không?","Vào phòng bố phát hành miễn phí.","Ai thích ăn hành thì vào!","Có kèo nào khó hơn không?","Tuyển đối thủ, không tuyển khán giả.","Đừng đứng sảnh gáy, vào đấu đi!"},
  {"Vào đây thử trình nào!","Làm ván đi, sợ gì?","Đừng rén, bố bắn nhẹ thôi.","Vào phòng đi, đứng ngắm gì?","Qua đây làm tí EXP nào!","Mạnh miệng thì vào đấu!"},
  {"Qua phòng tao, nói ít thôi.","Gáy đủ chưa? Vào đấu!","Được, xem trình mày đến đâu.","Vào đây phân cao thấp.","Đấu một ván rồi hãy nói.","Tao chờ trong phòng, nhanh!"},
  {"Phòng này toàn gà thế?","Chào mấy bao cát!","Có ai biết bắn không đấy?","Ồ, đông đủ để ăn hành rồi à?","Hôm nay bố phải gánh ai đây?","Chào các cao thủ bàn phím!"},
  {"Bắt đầu mẹ đi!","Xong rồi, nhanh lên!","Ready rồi, đừng ngâm nữa.","Bố chờ nãy giờ!","Chuẩn bị xong, chiến!","Còn đợi cái gì nữa?"},
  {"Vào đây bố dạy bắn!","Phát hành thôi!","Lên nào, đừng có rén.","Xem ai về sảnh trước!","Đánh nhanh, bố còn việc.","Bắt đầu, cấm đổ tại gió!"},
  {"Thằng nào thích ăn hành?","Có trình thì thể hiện đi!","Ai dám solo với bố?","Gáy to chưa chắc bắn chuẩn.","Đừng để kiến còn bắn hay hơn.","Đấu đi, nói mồm làm gì!"},
  {"Bố chấp cả lò!","Cân cả phòng vẫn được.","Đông thì đông, bố ngán gì.","Mấy khẩu +15 dọa ai?","Trình này bố chấp nửa lực.","Cứ kéo thêm người đi!"},
  {"Bắn tử tế hộ bố cái!","Đừng bắt tao gánh cả map!","Cố lên, đừng thành bao cát.","Nhìn gió trước khi bắn hộ cái.","Anh em tập trung, đừng phá.","Thắng ván này rồi tha hồ gáy.","Đừng để boss cười vào mặt!"},
  {"Chờ đủ 6 rồi đánh!","Thiếu bao cát, đợi tí.","Đủ sáu người rồi hãy gáy.","Tuyển thêm người biết bắn nào.","Còn thiếu slot, bình tĩnh.","Đợi đủ đội hình, đừng giục!"},
  {"Ready rồi, bấm bắt đầu đi!","Xong hết, vào phát hành!","Đủ đồ rồi, chiến thôi.","Bố sẵn sàng từ đời nào rồi.","Vào trận, đừng đứng tạo dáng.","Nhanh, tao nóng tay rồi!"},
  {"Mày bắn bằng chân à?","Bắn chim hay bắn người đấy?","Đạn miễn phí nên bắn bừa à?","Tao đứng im mà còn trượt?","Vũ khí +15, kỹ năng +0.","Mia nhìn mày bắn chắc xin nghỉ.","Kiến phó bản còn ngắm chuẩn hơn!"},
  {"Ui, sợ quá cơ, suýt trúng trời!","Đạn đi du lịch à?","Gió có tội đéo gì đâu.","Tao né bằng cách đứng im đấy.","Bắn tiếp đi, bố chưa thấy đau.","Mày đang đào đất hộ tao à?","Đấy là cảnh cáo cái cây à?","Nhắm mắt còn chuẩn hơn!"},
  {"Bố cân cả map!","Trình không bán trong shop đâu.","Cánh đẹp đấy, thế còn trình?","Cứ buff đi, bố đợi.","Bố chưa nóng máy đâu.","Một mình tao đủ rồi.","Đừng gáy bằng chỉ số trang bị!"},
  {"Địt mẹ, game như cứt!","Gió đổi kiểu đéo gì thế?","Lag đúng lúc bố bắn, hay thật.","Bố chấp đấy, đừng tưởng bở.","Ván sau biết tay tao.","Đồng đội như cứt, gánh sao nổi.","Thắng bot mà gáy như vô địch!"},
  {"Tuổi lồn đòi ăn bố!","Cảm ơn túi EXP di động.","Về sảnh tập bắn lại đi.","Tưởng cao thủ, hóa ra cao su.","Bố còn chưa dùng hết sức.","Tắt máy đi, đỡ tốn điện.","Ui dời, dễ vãi!"},
  {"Vào đây bố dạy bắn!","Gáy đủ rồi, vào việc!"},
  {"Chó ngáp phải ruồi!","Được đấy, xem lượt sau nào!"},
  {"Địt, đau vãi!","Bố nhường một phát đấy.","Bắn được tí đã gáy à?","Gió bênh mày thôi!"},
  {"Nổ tung cái mõm!","Chí mạng đấy, cay chưa?"},
  {"Há mồm ra ăn đạn!","Chuẩn từng pixel, học đi!"},
  {"Được, bố công nhận mày có ích!","Cứu đẹp đấy, tao nợ một lượt."},
  {"POW đây, về sảnh nhé con!","Bố tặng mày một vé hồi làng!"},
  {"Địt, ba tia luôn à?","Bắn ba viên mà trượt thì nhục!"},
  {"Cút về sảnh!","Hết giờ gáy rồi con!"},
  {"Không có tao thì thua lâu rồi!","Đội này cuối cùng cũng biết bắn!"},
  {"Địt mẹ cái map!","Ủa, đất đâu hết rồi?"},
  {"Bố còn lâu mới chết!","Hồi máu xong lại phát hành!"},
  {"Có POW cũng đéo chắc trúng!","Bình tĩnh, đừng nổ vào chân mình!"},
  {"Quà ngon, đánh cũng đáng công!","Lật thẻ xem game có thương bố không!"},
  {"Hack may mắn à thằng kia?","Chí mạng kiểu gì đau vãi!"},
  {"Địt, sát thương ảo vãi!","Đau thế, tưởng đạn giấy cơ mà!"},
  {"Chơi chó thế nhỉ!","Dồn bố vào góc à? Đợi đấy!"},
  {"Mày ngu hay mày bán độ?","Mày bên tao hay bên địch?"},
  {"Viên gạch vào mõm!","Ăn gạch đi, khỏi cần xây nhà!"},
  {"Hồi máu cho bố nhanh!","Còn tí máu, đừng để bố về sảnh!"},
  {"Buff lắm thế, sợ thua à?","Cứ buff đi, nhớ bắn trúng nhé!"},
  {"Cuối cùng cũng làm được việc!","Được đấy, lượt này không ăn hại!"},
  {"Địt mẹ cái tay phản chủ!","Bố tự hủy, cấm cười!"},
  {"Bố nhường mà đéo biết điều!","Hòa à? Ván sau phân thắng thua!"}
 };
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

import java.io.*;import javax.microedition.rms.RecordStore;
/** Non-blocking discovery lessons; independent from the mandatory training tour. */
final class FeatureGuide {
 static final int BAG=0,SHOP=1,FORGE=2,DUNGEON=3,RANK=4,FUSION=7,TRANSFER=8,PROPS=9,ATTENDANCE=10,REWARDS=11;
 final QuestScreen q;final PhoneCanvas c;int feature=-1,onlineMask,replaySuppress=-1;String account="",lastEmail,lastEndpoint;
 FeatureGuide(QuestScreen owner){q=owner;c=owner.c;}
 void account(){if(c.net.email.equals(lastEmail)&&c.net.endpoint.equals(lastEndpoint))return;lastEmail=c.net.email;lastEndpoint=c.net.endpoint;account=lastEndpoint+"|"+lastEmail;onlineMask=0;try{RecordStore r=RecordStore.openRecordStore(store(),true);try{if(r.getNumRecords()>0)onlineMask=new DataInputStream(new ByteArrayInputStream(r.getRecord(1))).readInt();}finally{r.closeRecordStore();}}catch(Exception ignored){}}
 String store(){return "gunny-guide-on-"+Integer.toHexString(account.hashCode());}
 int flag(int f){return f==SHOP?5:f==FORGE?6:f;}
 boolean seen(int f){f=flag(f);if(!c.onlineAccount())return (q.local.book.storySeen&(1L<<(28+f)))!=0;account();return (onlineMask&(1<<f))!=0;}
 void finish(){if(feature<0)return;int f=flag(feature);feature=-1;if(!c.onlineAccount()){long old=q.local.book.storySeen;q.local.book.storySeen|=1L<<(28+f);if(!q.local.save())q.local.book.storySeen=old;return;}account();int old=onlineMask;onlineMask|=1<<f;try{ByteArrayOutputStream b=new ByteArrayOutputStream();new DataOutputStream(b).writeInt(onlineMask);byte[] data=b.toByteArray();RecordStore r=RecordStore.openRecordStore(store(),true);try{if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);}finally{r.closeRecordStore();}}catch(Exception e){onlineMask=old;}}
 int currentFeature(){
  if(q.opened)return q.attendanceMode?ATTENDANCE:-1;
  if(c.mode==18)return c.forge.tab==1?FUSION:c.forge.tab==2?TRANSFER:FORGE;
  if(c.mode==8)return c.bag.pet.opened?-1:BAG;
  if(c.mode==6)return c.shop.tab==3?PROPS:SHOP;
  if(c.mode==19&&!c.offlineDungeon.picker&&!c.offlineDungeon.searching){if(c.dungeon.rewardsOpen)return REWARDS;return PROPS;}
  if(c.mode==10||c.mode==0&&c.offlineLobby.waiting&&!c.offlineLobby.searching)return PROPS;
  if(c.mode==16&&c.net.logged&&c.net.roomId>0&&c.net.phase==0&&!c.net.soloSearching()&&!c.net.matchQueued&&!c.dungeon.picker){if(c.dungeon.rewardsOpen)return REWARDS;return PROPS;}
  if(c.mode==0&&c.ranking.opened)return RANK;
  if(c.mode==0&&c.offlineLobby.browser()&&c.offlineLobby.tab==2||c.mode==16&&c.net.logged&&c.net.dungeonBrowser&&c.net.roomId==0)return DUNGEON;
  return -1;
 }
 void tick(){if(q.guide.opened||q.practice.active||q.guide.tour.active()||c.presentation.settings||c.popup.opened||c.typing.active()||c.net.chat.opened||c.net.chat.roomSpeech.modal()||c.offlineLobby.chat||c.offlineLobby.friendsOverlay||c.net.social.opened||c.net.create.opened||c.net.inBattle||c.net.homeAfterLogin||c.net.choosingCharacter||c.presentation.boot!=2)return;
  if(!c.onlineAccount()&&(q.local.book.storySeen&TutorialTour.DONE)==0)return;
  int f=currentFeature();if(f!=replaySuppress)replaySuppress=-1;if(f<0||f==replaySuppress||seen(f))return;
  feature=f;q.guide.id=-1;q.guide.npc=f==FORGE||f==FUSION||f==TRANSFER||f==PROPS?1:0;q.guide.replay=true;q.guide.show(lesson(f));
 }
 static final int HALL=12,TRAIN=13,QUESTS=14,VIP=15,WINGS=16,PROPS_SHOP=17;
 static final int[] REPLAY={HALL,TRAIN,SHOP,PROPS_SHOP,BAG,VIP,WINGS,FORGE,TRANSFER,FUSION,PROPS,QUESTS,ATTENDANCE,DUNGEON,REWARDS,RANK};
 static final String[] REPLAY_NAMES={"Sảnh chiến đấu","Góc, lực, gió và BPOW","Shop - Trang bị / Thời trang","Shop - Mua đạo cụ","Túi đồ","VIP và thẻ EXP VIP","Cánh và điều kiện mua","Cường hóa","Dịch chuyển","Dung luyện","Đạo cụ trong chiến đấu","Nhiệm vụ và nhận thưởng","Điểm danh 7 ngày","Ải Viễn Chinh","Quà thưởng phó bản","Bảng xếp hạng"};
 void readAgain(int f){
  if(c.net.roomId!=0||c.net.inBattle||q.practice.active||q.guide.tour.active()){c.message("Về sảnh và kết thúc hướng dẫn hiện tại trước.");return;}
  if((f==QUESTS||f==ATTENDANCE)&&q.loading){c.message("Đang tải nhiệm vụ. Thử lại sau.");return;}
  q.closeBoard();q.view=0; q.guide.completed=-1;feature=-1;
  if(c.mode!=0||c.offlineLobby.opened)c.openLobby();
  int who=0;String text=lesson(f);
  switch(f){
   case SHOP:c.openShop();break;
   case PROPS_SHOP:c.openShop();c.shop.selectTab(3);c.shop.focus=0;text=TutorialTour.shop()+"|"+propsLesson();who=1;break;
   case BAG:case VIP:c.bagTab=0;c.openBag();if(f==VIP)c.bag.switchTab(2);if(f==VIP)text=TutorialTour.bag()+"|"+GuideData.STORY[19]+"|"+shopLesson();else text=TutorialTour.bag();break;
   case WINGS:c.openShop();c.shop.selectTab(1);c.shop.chooseCategory(8);c.shop.focus=0;text=shopLesson();break;
   case FORGE:case TRANSFER:case FUSION:c.forge.open();if(f!=FORGE)c.forge.changeTab(f==TRANSFER?2:1);who=1;break;
   case HALL:if(c.onlineAccount())c.net.open();else c.offlineLobby.open(0);text=c.onlineAccount()?TutorialTour.TEXT[1]:TutorialTour.TEXT[3];break;
   case TRAIN:case PROPS:q.opened=true;q.npc=1;q.lab.open();if(q.view!=3){q.opened=false;return;}who=1;if(f==TRAIN){StringBuffer b=new StringBuffer("Mình là Mia! Đây là phòng luyện tập tự do. Chọn Bắt đầu để thử bắn.");for(int i=0;i<GuideDialog.COACH.length;i++)b.append('|').append(GuideDialog.COACH[i]);b.append('|').append(GuideData.STORY[4]).append("|Trong trận H: đổi bên bắn; D: chọn đạo cụ thử.");text=b.toString();}break;
   case QUESTS:case ATTENDANCE:q.openBoard();if(!q.opened)return;if(f==ATTENDANCE)q.attendance.open();else{who=2;text=TutorialTour.quests();}break;
   case DUNGEON:case REWARDS:if(c.onlineAccount()){c.net.openDungeon();if(c.mode!=16||!c.net.dungeonBrowser)return;if(f==REWARDS)text="Vào một phòng viễn chinh rồi chọn ô quà để mở bảng tỷ lệ thưởng.|"+text;}else if(f==REWARDS){c.offlineDungeon.open();c.dungeon.openRewards(false);}else c.offlineLobby.open(2);break;
   case RANK:c.ranking.open();break;
  }
  replaySuppress=currentFeature();q.guide.id=-1;q.guide.npc=who;q.guide.replay=true;q.guide.manualReplay=true;q.guide.show(text);
 }
 String lesson(int f){
  if(f==BAG)return "Đây là túi đồ của bạn. Mình cùng xem qua nhé!|~"+c.keyBindings.name('p')+": Trang bị. "+c.keyBindings.name('l')+": Thời trang. #: Đổi tab, gồm Đạo cụ.|Bạn chọn món đồ, nhấn OK để nhấc. Di chuyển rồi OK để đặt hoặc mặc nhé.|Phím mềm trái: xem thông tin. Thẻ EXP VIP giúp tăng cấp VIP.";
  if(f==SHOP)return shopLesson();if(f==FORGE)return forgeLesson();if(f==FUSION)return fusionLesson();if(f==TRANSFER)return transferLesson();if(f==PROPS)return propsLesson();
  if(f==ATTENDANCE)return "Bạn hãy ghé điểm danh mỗi ngày nhé!|Chọn ngày đang mở rồi nhấn Nhận thưởng. Mỗi ngày nhận một hòm xu và một hòm đá.|Đủ 7 ngày nhận thêm Hộp tài lộc và thẻ VIP 100 EXP. Hôm sau bắt đầu vòng mới.|Offline và Online có tiến độ riêng.";
  if(f==REWARDS)return "Đây là phần thưởng của ải và mức độ đang chọn.|Chọn ô quà để xem thông tin bằng phím mềm trái. Vượt ải rồi lật thẻ nhận thưởng.|Túi quà phó bản có cấp theo độ khó. Các hộp đạo cụ, đá, tài lộc và thời trang còn có thể nhận từ nhiệm vụ hoặc PvP.";
  if(f==DUNGEON)return "Đây là Ải Viễn Chinh, nơi có nhiều cuộc phiêu lưu thú vị đấy!|~Lv15: Huyệt Ma Kiến. Lv30: Tà Thần.|Bạn chọn độ khó vừa sức rồi rủ đồng đội nhé. Vượt ải sẽ được lật thẻ nhận quà!|Trong phòng, chọn ô quà để xem phần thưởng của độ khó hiện tại.";
  return "Mình giới thiệu bảng xếp hạng với bạn nhé!|Bạn có thể xem cấp độ, sát thương và số trận thắng. Số thắng Online tính như bảng xếp hạng, gồm cả phó bản.|Thua và hòa được ghi nhận riêng từ hệ thống PvP mới.";
 }
 String fusionLesson(){return "Mình sẽ hướng dẫn bạn dung luyện đá!|Chọn đá Lv1 đến Lv4. Mỗi lần cần 4 đá cùng cấp và 1 Ngưng Tụ.|Thành công nhận 1 đá cấp kế tiếp. Thất bại mất 2 đá, giữ lại 2 đá.|Bùa vàng 25% là tùy chọn, cộng 25 điểm % vào tỷ lệ thành công, tối đa 100%.|Phí mặc định 1.000 xu/lần. Ngưng Tụ, bùa đã chọn và phí vẫn tiêu hao khi thất bại.|Xem thanh tỷ lệ trước khi nhấn Dung luyện. Q: chọn số lần. P/L: chuyển tab tiệm rèn.";}
 String transferLesson(){return "Di chuyển giúp bạn chuyển cấp cường hóa sang món đồ khác cùng loại.|Chọn trang bị nguồn đã rèn, nhấn OK. Sau đó chọn món nhận có cấp thấp hơn.|Ví dụ vũ khí +10 chuyển sang vũ khí +3: nguồn về +1, món nhận thành +10.|Tiến độ rèn về 0. Không cộng dồn cấp, không đổi ngược hay hoàn lại đá.|Phí 40.000 xu. Kiểm tra đúng hai món rồi xác nhận. P/L: chuyển tab.";}
 String propsLesson(){StringBuffer b=new StringBuffer("Mình là Mia. Đạo cụ giúp bạn thay đổi chiến thuật!|Trong phòng, chọn đạo cụ để trang bị vào 3 ô Z/X/C. Trong trận, dùng phím tương ứng hoặc chạm icon.|Mỗi đạo cụ tốn thể lực. Đạo cụ đặc biệt cần có trong túi và có giới hạn sử dụng.|Đạo cụ thường: tàng hình, đóng băng, hồi máu đồng đội, ẩn cả đội, dẫn hướng và tăng nộ. Xem mô tả từng món trước khi chọn.");for(int i=0;i<AngelRules.COUNT;i++){b.append("|~").append(AngelRules.NAMES[i]).append(": ").append(AngelRules.description(i)).append(" Tốn ").append(Battle.ITEM_COST[AngelRules.IDS[i]]).append(" TL.");}b.append("|Thiên sứ cần ném trúng mục tiêu. Nguyên tử và Thiên sứ không ghép với buff khác trong cùng lượt.|Phím mềm trái: xem mô tả và điều kiện sử dụng trước khi vào trận.");return b.toString();}
 String shopLesson(){return TutorialTour.shop()+"|Mỗi trang bị có một vai trò riêng nhé!|~Vũ khí tăng Công và sát thương khi bắn.|Áo và mũ thiên về Thủ, giúp giảm sát thương nhận vào.|Kính tăng May mắn, hỗ trợ chống chí mạng. Đồ thời trang chủ yếu đổi ngoại hình và có chỉ số cơ bản.|Cánh cộng thêm HP khi đeo. Cánh Bướm cần VIP 1, Thiên Thần VIP 3, Ác Ma VIP 5, Phượng Hoàng VIP 8, Huyền Thoại VIP 9.|Bạn có thể kiếm thẻ VIP1 từ nhiệm vụ và thẻ thưởng tổ đội 3v3. Mở quà nhiệm vụ rồi dùng thẻ trong túi để nhận EXP VIP.|~Một thẻ VIP1 = 100 EXP VIP. VIP 1 cần 200 EXP, tức hai thẻ VIP1.|"+(c.onlineAccount()?"Khi đủ cấp VIP và tiền mua sắm, thử cánh rồi nhấn OK lần nữa để chọn mua. Mở túi để đeo cánh.":"Ở Offline bạn cũng có thể mua và đeo cánh khi đủ cấp VIP và tiền mua sắm.")+"|~B: xem giỏ hàng. Cánh và đạo cụ có giỏ riêng theo tab. Mở túi đồ để mặc trang bị sau khi mua.";}
 String forgeLesson(){return "Đây là tiệm rèn! Bạn có thể nâng vũ khí, áo, mũ và kính đến +15.|~Bước 1: Chọn trang bị cần rèn, nhấn OK.|Bước 2: Chọn đá Lv1 đến Lv5 đang có, nhấn OK. Chọn số lượng từ 1 đến 3 viên cùng cấp.|Bước 3: Xem tỷ lệ thành công. Đá cấp cao và nhiều viên cho tỷ lệ cao hơn.|~Chọn checkbox May 15%, May 25% và Bảo vệ. Hai bùa may mắn dùng chung được.|Ví dụ tỷ lệ 40% dùng cả hai bùa sẽ thành 56%. P/L: chuyển tab tiệm rèn.|Rèn thành công tăng 1 cấp. Thất bại khi đang +5 trở lên có thể tụt 1 cấp nếu không có bùa bảo vệ.|Bước 4: Chọn nút cường hóa và xác nhận. Đá và bùa đã dùng sẽ bị tiêu hao.|Bạn có thể kiếm đá và bùa ở viễn chinh, nhiệm vụ hoặc cửa hàng đá. Chọn cấp đá phù hợp, đừng vội rèn bằng hết tài nguyên nhé!";}
}

import javax.microedition.lcdui.Image;
/** Original static portraits and an allocation-free, preloaded 19-frame arrow. */
final class GuideDialog {
 final PhoneCanvas c;final QuestScreen q;boolean opened,replay,preview;int previewIndex;int completed=-1;int id,npc,page,talkCounter;String[][] pages;long started;Image arrow;String[] coachLines;int coachStep=-1;
 static final String[] COACH={"Di chuyển sang trái hoặc phải ít nhất 6 bước.","Đổi góc bắn ít nhất 5 độ. Quan sát hướng gió ở trên.","Giữ rồi thả nút bắn để căn lực và phóng đạn.","Bắn trúng Bot. Nếu trượt, tiếp tục căn góc, lực và gió.","Liên kích, tăng công và tam liên kích ở thanh đạo cụ. Nhấn * để xem BPOW.","Nộ đủ 100 mới bật được BPOW. Dùng đúng lúc để xoay chuyển trận đấu. Nhấn * hoàn tất."};
 GuideDialog(PhoneCanvas canvas,QuestScreen screen){c=canvas;q=screen;}
 void open(int story,boolean again){if(c.mode==0)q.opened=false;id=story;npc=GuideData.NPC[id];replay=again;show(GuideData.STORY[id]);}
 void greet(int who,boolean random){id=-1;npc=who;replay=true;show(random?GuideData.RANDOM[(int)((System.currentTimeMillis()/1000+(++talkCounter)*17L)%GuideData.RANDOM.length)]:GuideData.GREET[who]);}
 void show(String text){String[] lines=q.wrap(text,193);int n=Math.max(1,(lines.length+5)/6);pages=new String[n][];for(int p=0;p<n;p++){int count=Math.min(6,lines.length-p*6);pages[p]=new String[count];System.arraycopy(lines,p*6,pages[p],0,count);}page=0;opened=true;started=System.currentTimeMillis();q.preload();}
 int previewCount(){return GuideData.STORY.length+COACH.length+GuideData.GREET.length+GuideData.RANDOM.length;}
 void startPreview(){completed=-1;preview=true;previewIndex=0;showPreview();}
 void showPreview(){int n=previewIndex;id=-1;replay=true;
  if(n<GuideData.STORY.length){npc=GuideData.NPC[n];show(GuideData.STORY[n]);return;}n-=GuideData.STORY.length;
  if(n<COACH.length){npc=1;show(COACH[n]);return;}n-=COACH.length;
  if(n<GuideData.GREET.length){npc=n;show(GuideData.GREET[n]);return;}n-=GuideData.GREET.length;
  npc=n%GuideData.ROLES.length;show(GuideData.RANDOM[n]);
 }
 void previewMove(int delta){previewIndex=(previewIndex+delta+previewCount())%previewCount();showPreview();}
 void previewKey(int key,int dir,boolean ok){if(key==-7||key=='0'){close();c.message("Đã thoát test NPC; tiến trình không đổi");}else if(dir==1||dir==4)previewMove(-1);else if(dir==2||dir==8)previewMove(1);else if(ok||key==-6)next();}
 void previewPointer(int x,int y){int vy=panelY()==3?121:75;if(y>=vy+27&&y<vy+49){if(x<104)previewMove(-1);else if(x<214)previewMove(1);else close();}else if(y>=panelY()&&y<panelY()+115)next();}
 void close(){opened=false;preview=false;pages=null;}
 void confirmed(int story){completed=story;}
 void tick(){if(completed<0||opened||c.offlineLobby.opened||c.mode==19||c.net.busy||c.net.pending.length()>0)return;int story=completed;completed=-1;q.awaiting=false;if(story==0){if(q.available(1)&&!q.seen(1))open(1,false);return;}navigate(GuideData.TARGET[story]);}
 int target(){if(preview||id<0||c.mode!=0||c.offlineLobby.opened||q.opened||c.net.chat.opened||c.presentation.settings)return 0;
  switch(id){case 1:return GuideData.HALL;case 5:case 12:return GuideData.BAG;case 6:return GuideData.SHOP;case 7:case 8:case 14:case 21:case 22:return GuideData.FORGE;case 9:case 11:return GuideData.QUEST;case 13:case 16:case 23:return GuideData.DUNGEON;default:return 0;}}
 int targetX(){int t=target();return t==GuideData.HALL?163:t==GuideData.BAG?64:t==GuideData.SHOP?22:t==GuideData.FORGE?83:t==GuideData.DUNGEON?236:t==GuideData.QUEST?286:-1;}
 int targetY(){int t=target();return t==GuideData.HALL?91:t==GuideData.BAG||t==GuideData.SHOP?216:t==GuideData.FORGE?79:t==GuideData.DUNGEON?161:t==GuideData.QUEST?63:-1;}
 int panelY(){return targetY()>=150?3:125;}
 void navigate(int target){if(c.onlineBattle()||c.net.roomId!=0)return;q.opened=false;q.directBoard=false;if(target==GuideData.BAG||target==GuideData.VIP||target==GuideData.WING){c.bagTab=target==GuideData.WING?1:0;c.openBag();if(target==GuideData.BAG){for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==BagScreen.QUEST_GIFT_KIND){c.bag.selected=i;c.bag.page=i/BagScreen.PAGE;c.bag.focus=i%BagScreen.PAGE;break;}}if(target==GuideData.WING){c.bag.tab=1;c.bag.list();}return;}if(target==GuideData.SHOP){c.openShop();return;}if(target==GuideData.FORGE){c.forge.open();return;}if(c.mode!=0)c.openLobby();if(target==GuideData.HALL){c.lobbySelection=2;c.home.activate();}else if(target==GuideData.DUNGEON){if(c.onlineAccount())c.net.openDungeon();else c.offlineDungeon.open();}else if(target==GuideData.TRAIN){if(c.onlineAccount()){c.message("Nhấn O ở sảnh để chuyển Offline và luyện tập.");q.openNpc(1);}else q.practice.start(true,false,PhoneCanvas.ACTIVE_WEAPONS[q.weapon],q.map);}else q.openBoard();}
 int letters(){int n=0;for(int i=0;i<pages[page].length;i++)n+=pages[page][i].length();return n;}
 void next(){if(page+1<pages.length){page++;started=System.currentTimeMillis();return;}if(preview){previewMove(1);return;}int story=id;if(story>=0&&!replay&&!q.seen(story)){if(q.scope==1){if(q.request("queststory",story))close();}else{q.local.book.storySeen|=1L<<story;if(q.local.save()){close();confirmed(story);}else c.message("Chưa lưu được câu chuyện. Hãy thử lại.");}}else {close();if(story>=0)confirmed(story);}}
 // NPC dialogue uses the same white / lavender speech style as battle dialogue.
 void bubble(int x,int y,int w,int h,int tailX,int tailY,String[] lines,int visible){
  c.g.setColor(0x302d2e);c.g.fillRoundRect(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s,12*c.s,12*c.s);
  c.g.fillTriangle(c.ox+(x+3)*c.s,c.oy+(y+h/2-7)*c.s,c.ox+(x+3)*c.s,c.oy+(y+h/2+8)*c.s,c.ox+tailX*c.s,c.oy+tailY*c.s);
  c.g.setColor(0xc6cfee);c.g.fillRoundRect(c.ox+(x+1)*c.s,c.oy+(y+1)*c.s,(w-2)*c.s,(h-2)*c.s,11*c.s,11*c.s);
  c.g.setColor(0xffffff);c.g.fillRoundRect(c.ox+(x+3)*c.s,c.oy+(y+3)*c.s,(w-6)*c.s,(h-6)*c.s,8*c.s,8*c.s);
  c.g.fillTriangle(c.ox+(x+4)*c.s,c.oy+(y+h/2-5)*c.s,c.ox+(x+4)*c.s,c.oy+(y+h/2+6)*c.s,c.ox+(tailX+3)*c.s,c.oy+tailY*c.s);
  if(c.speechFont==null)c.speechFont=c.combatRoomArt("font-dungeon-speech");
  for(int r=0;r<lines.length;r++){String line=lines[r];int tx=x+8,n=Math.max(0,Math.min(visible,line.length()));for(int i=0;i<n;i++){int g=c.glyph(line.charAt(i));c.part(c.speechFont,g%16*8,g/16*10,8,10,tx,y+7+r*11,false);tx+=(c.widths[g]*8+5)/11;}visible-=line.length();}
 }
 void draw(){if(!opened)return;q.preload();int py=panelY();if(preview){int vy=py==3?121:75;c.rect(5,vy,310,49,0x372b18);c.pcCenter("TEST NPC "+(previewIndex+1)+"/"+previewCount(),160,vy+4);String label=previewIndex<GuideData.CHAPTERS.length?GuideData.CHAPTERS[previewIndex]:previewIndex<GuideData.STORY.length+COACH.length?"Hướng dẫn thực hành":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length?"Lời chào":"Lời thoại ngẫu nhiên";c.pcCenter(c.pcShort(label,300),160,vy+16);c.pcCenter("< Trước",53,vy+34);c.pcCenter("Sau >",160,vy+34);c.pcCenter("Thoát",267,vy+34);}
  Image face=q.portraits[npc];if(face!=null)c.img(face,11+(87-face.getWidth()/c.s)/2,py+14+(82-face.getHeight()/c.s));
  c.pcText(GuideData.ROLES[npc],104,py+6);String[] lines=pages[page];int available=(int)Math.min(10000L,(System.currentTimeMillis()-started)/22);
  bubble(100,py+20,212,Math.max(28,lines.length*11+14),85,py+49,lines,available);
  c.pcText((page+1)+"/"+pages.length+"  OK: tiếp tục",108,py+96);int x=targetX(),y=targetY();if(x>=14&&x<=306&&y>=42&&y<240)arrow(x,y);
 }
 void arrow(int x,int y){if(arrow==null)arrow=c.combatRoomArt("quest-arrow");int frame=(int)(System.currentTimeMillis()/40%19);c.part(arrow,frame*28,0,28,42,x-14,y-42,false);}
 boolean coachHit(int x,int y){return x>=54&&x<288&&y>=49&&y<105;}
 void drawCoach(){QuestPractice p=q.practice;if(!p.active||!p.lesson||c.mode!=1||c.game.active!=0||!c.battleControlsVisible()||c.freeCamera||c.powCutinTicks>0||c.combatTitles.size>0)return;int s=q.local.book.tutorialStep;if(s<0||s>=6)return;if(coachStep!=s){coachStep=s;coachLines=q.wrap(COACH[s],176);}c.img(q.heads[1],56,52);bubble(91,49,197,Math.max(28,coachLines.length*11+14),82,65,coachLines,10000);
  int x=-1,y=-1;if(s==0||s==3){int actor=s==0?0:1;if(c.game.units[actor].hp>0){x=c.game.units[actor].x-c.cameraX;y=c.game.units[actor].y-c.cameraY-29;}}else if(s==1){x=20;y=PhoneCanvas.HUD_DIAL_Y+20;}else if(s==2){x=153;y=227;}else if(s==4){x=307-1;y=79;}else if(s==5&&c.game.units[0].rage>=100){x=292;y=216;}
  if(x>=14&&x<=306&&y>=42&&y<240)arrow(x,y);
 }
}

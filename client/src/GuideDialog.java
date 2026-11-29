import javax.microedition.lcdui.Image;
/** Original static portraits and an allocation-free, preloaded 19-frame arrow. */
final class GuideDialog {
 final PhoneCanvas c;final QuestScreen q;boolean opened,replay,preview;int previewIndex;int id,npc,page,talkCounter;String[][] pages;long started;Image arrow;String[] coachLines;int coachStep=-1;
 static final String[] COACH={"Di chuyển sang trái hoặc phải ít nhất 6 bước.","Đổi góc bắn ít nhất 5 độ. Quan sát hướng gió ở trên.","Giữ rồi thả nút bắn để căn lực và phóng đạn.","Bắn trúng Bot. Nếu trượt, tiếp tục căn góc, lực và gió.","Liên kích, tăng công và tam liên kích ở thanh đạo cụ. Nhấn * để xem BPOW.","Nộ đủ 100 mới bật được BPOW. Dùng đúng lúc để xoay chuyển trận đấu. Nhấn * hoàn tất."};
 GuideDialog(PhoneCanvas canvas,QuestScreen screen){c=canvas;q=screen;}
 void open(int story,boolean again){id=story;npc=GuideData.NPC[id];replay=again;show(GuideData.STORY[id]);}
 void greet(int who,boolean random){id=-1;npc=who;replay=true;show(random?GuideData.RANDOM[(int)((System.currentTimeMillis()/1000+(++talkCounter)*17L)%GuideData.RANDOM.length)]:GuideData.GREET[who]);}
 void show(String text){String[] lines=q.wrap(text,205);int n=Math.max(1,(lines.length+5)/6);pages=new String[n][];for(int p=0;p<n;p++){int count=Math.min(6,lines.length-p*6);pages[p]=new String[count];System.arraycopy(lines,p*6,pages[p],0,count);}page=0;opened=true;started=System.currentTimeMillis();q.preload();}
 int previewCount(){return GuideData.STORY.length+COACH.length+GuideData.GREET.length+GuideData.RANDOM.length;}
 void startPreview(){preview=true;previewIndex=0;showPreview();}
 void showPreview(){int n=previewIndex;id=-1;replay=true;
  if(n<GuideData.STORY.length){npc=GuideData.NPC[n];show(GuideData.STORY[n]);return;}n-=GuideData.STORY.length;
  if(n<COACH.length){npc=1;show(COACH[n]);return;}n-=COACH.length;
  if(n<GuideData.GREET.length){npc=n;show(GuideData.GREET[n]);return;}n-=GuideData.GREET.length;
  npc=n%GuideData.ROLES.length;show(GuideData.RANDOM[n]);
 }
 void previewMove(int delta){previewIndex=(previewIndex+delta+previewCount())%previewCount();showPreview();}
 void previewKey(int key,int dir,boolean ok){if(key==-7||key=='0'){close();c.message("Đã thoát test NPC; tiến trình không đổi");}else if(dir==1||dir==4)previewMove(-1);else if(dir==2||dir==8)previewMove(1);else if(ok||key==-6)next();}
 void previewPointer(int x,int y){if(y>=102&&y<124){if(x<104)previewMove(-1);else if(x<214)previewMove(1);else close();}else if(y>=125)next();}
 void close(){opened=false;preview=false;pages=null;}
 int letters(){int n=0;for(int i=0;i<pages[page].length;i++)n+=pages[page][i].length();return n;}
 void next(){if(System.currentTimeMillis()-started<letters()*22L){started=0;return;}if(page+1<pages.length){page++;started=System.currentTimeMillis();return;}if(preview){previewMove(1);return;}if(id>=0&&!replay&&!q.seen(id)){if(q.scope==1){if(q.request("queststory",id))close();}else{q.local.book.storySeen|=1L<<id;if(q.local.save())close();else c.message("Chưa lưu được câu chuyện. Hãy thử lại.");}}else close();}
 void draw(){if(!opened)return;q.preload();if(preview){c.rect(5,75,310,49,0x372b18);c.pcCenter("TEST NPC "+(previewIndex+1)+"/"+previewCount(),160,79);String label=previewIndex<GuideData.CHAPTERS.length?GuideData.CHAPTERS[previewIndex]:previewIndex<GuideData.STORY.length+COACH.length?"Hướng dẫn thực hành":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length?"Lời chào":"Lời thoại ngẫu nhiên";c.pcCenter(c.pcShort(label,300),160,91);c.pcCenter("< Trước",53,109);c.pcCenter("Sau >",160,109);c.pcCenter("Thoát",267,109);}c.img(q.dialog,5,125);Image face=q.portraits[npc];if(face!=null)c.img(face,11+(87-face.getWidth()/c.s)/2,139+(82-face.getHeight()/c.s));c.pcText(GuideData.ROLES[npc],104,134);int available=(int)Math.min(10000L,(System.currentTimeMillis()-started)/22);String[] lines=pages[page];for(int i=0;i<lines.length;i++){int n=Math.max(0,Math.min(available,lines[i].length()));c.pcText(lines[i].substring(0,n),103,151+i*11);available-=lines[i].length();}c.pcText((page+1)+"/"+pages.length+"  OK: tiếp tục",108,221);}
 void arrow(int x,int y){if(arrow==null)arrow=c.combatRoomArt("quest-arrow");int frame=(int)(System.currentTimeMillis()/40%19);c.part(arrow,frame*28,0,28,42,x-14,y-42,false);}
 boolean coachHit(int x,int y){return x>=54&&x<288&&y>=49&&y<105;}
 void drawCoach(){QuestPractice p=q.practice;if(!p.active||!p.lesson||c.mode!=1||c.game.active!=0||!c.game.input()||c.powCutinTicks>0||c.combatTitles.size>0)return;int s=q.local.book.tutorialStep;if(s>=6)return;if(coachStep!=s){coachStep=s;coachLines=q.wrap(COACH[s],186);}c.rect(54,49,234,Math.max(42,coachLines.length*11+8),0x372b18);c.img(q.heads[1],56,52);for(int i=0;i<coachLines.length;i++)c.pcText(coachLines[i],90,53+i*11);if(s==0)arrow(Battle.clamp(c.game.units[0].x-c.cameraX,16,286),Battle.clamp(c.game.units[0].y-c.cameraY-29,95,185));else if(s==1)arrow(26,211);else if(s==2)arrow(153,227);else if(s==3){int x=c.game.units[1].x-c.cameraX,y=c.game.units[1].y-c.cameraY-30;if(x>=16&&x<=286&&y>=45&&y<190)arrow(x,y);else arrow(285,43);}else if(s==4)arrow(307,79);else arrow(295,216);}
}

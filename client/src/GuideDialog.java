import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
import java.util.Vector;
/** Original static portraits and an allocation-free, preloaded 19-frame arrow. */
final class GuideDialog {
 final PhoneCanvas c;final QuestScreen q;final TutorialTour tour;boolean[] emphasis;boolean opened,replay,preview,manualReplay;int previewIndex;int completed=-1;int id,npc,page,talkCounter;String[][] pages;long started;Image arrow;String[] coachLines;String coachText;int coachStep=-1;
 static final String[] COACH={"~Bạn dùng trái / phải để di chuyển nhé. Di chuyển sẽ tốn thể lực.","~Bạn thử dùng lên / xuống để chỉnh góc, nhớ quan sát gió nhé.","~Bạn giữ Enter để căn lực, thả ra để bắn nhé.","Không sao đâu, bạn thử lại nhé! Bot sẽ đợi đến khi bạn bắn trúng.","~R: hồi 10% máu, tốn 150 thể lực.","~Q: liên kích; W: ba tia; E: +50% công. Mỗi buff tốn thể lực.","Hay quá! Bạn thử hạ Bot bằng kỹ năng vừa học nhé."};
 GuideDialog(PhoneCanvas canvas,QuestScreen screen){c=canvas;q=screen;tour=new TutorialTour(c,q,this);}
 void open(int story,boolean again){if(c.mode==0)q.opened=false;id=story;npc=GuideData.NPC[id];replay=again;show(tour.story(id));if(target()==GuideData.HALL)c.lobbySelection=2;}
 void greet(int who,boolean random){id=-1;npc=who;replay=true;show(random?GuideData.RANDOM[(int)((System.currentTimeMillis()/1000+(++talkCounter)*17L)%GuideData.RANDOM.length)]:GuideData.GREET[who]);}
 void show(String text){Vector groups=new Vector(),marks=new Vector();int start=0;while(start<=text.length()){int end=text.indexOf('|',start);if(end<0)end=text.length();String sentence=text.substring(start,end);boolean strong=sentence.startsWith("~");if(strong)sentence=sentence.substring(1);String[] lines=strong?wrapStrong(sentence,180):q.wrap(sentence,180);int n=Math.max(1,(lines.length+3)/4);for(int p=0;p<n;p++){int count=Math.min(4,lines.length-p*4);String[] row=new String[count];System.arraycopy(lines,p*4,row,0,count);groups.addElement(row);marks.addElement(new Boolean(strong));}if(end==text.length())break;start=end+1;}pages=new String[groups.size()][];groups.copyInto(pages);emphasis=new boolean[pages.length];for(int i=0;i<pages.length;i++)emphasis[i]=((Boolean)marks.elementAt(i)).booleanValue();page=0;opened=true;started=System.currentTimeMillis();q.preload();}
 int previewCount(){return GuideData.STORY.length+COACH.length+GuideData.GREET.length+GuideData.RANDOM.length+TutorialTour.TEXT.length+1+5;}
 void startPreview(){completed=-1;preview=true;previewIndex=0;showPreview();}
 void showPreview(){int n=previewIndex;id=-1;replay=true;
  if(n<GuideData.STORY.length){npc=GuideData.NPC[n];show(tour.story(n));return;}n-=GuideData.STORY.length;
  if(n<COACH.length){npc=1;show(COACH[n]);return;}n-=COACH.length;
  if(n<GuideData.GREET.length){npc=n;show(GuideData.GREET[n]);return;}n-=GuideData.GREET.length;
  if(n<GuideData.RANDOM.length){npc=n%GuideData.ROLES.length;show(GuideData.RANDOM[n]);return;}n-=GuideData.RANDOM.length;if(n<TutorialTour.TEXT.length){npc=TutorialTour.TEXT_NPC[n];show(TutorialTour.TEXT[n]);return;}n-=TutorialTour.TEXT.length;if(n==0){npc=0;show(TutorialTour.dungeon());return;}int[] extra={FeatureGuide.FUSION,FeatureGuide.TRANSFER,FeatureGuide.PROPS,FeatureGuide.ATTENDANCE,FeatureGuide.REWARDS};int f=extra[n-1];npc=n<=3?1:0;show(q.features.lesson(f));
 }
 void previewMove(int delta){previewIndex=(previewIndex+delta+previewCount())%previewCount();showPreview();}
 void previewKey(int key,int dir,boolean ok){if(key==-7||key=='0'){close();c.message("Đã thoát test NPC; tiến trình không đổi");}else if(dir==1||dir==4)previewMove(-1);else if(dir==2||dir==8)previewMove(1);else if(ok||key==-6)next();}
 void previewPointer(int x,int y){int vy=previewY();if(y>=vy+27&&y<vy+49){if(x<104)previewMove(-1);else if(x<214)previewMove(1);else close();}else if(y>=panelY()&&y<panelY()+115)next();}
 void close(){opened=false;preview=false;manualReplay=false;pages=null;q.features.feature=-1;}
 void confirmed(int story){completed=story;}
 void tick(){if(completed<0||opened||c.offlineLobby.opened||c.mode==19||c.net.busy||c.net.pending.length()>0)return;int story=completed;completed=-1;q.awaiting=false;if(story==1&&!replay){if(c.onlineAccount())tour.onlineHall=true;else tour.begin();}if(story==0){if(q.available(1)&&!q.seen(1))open(1,false);return;}if(story==1)navigate(GuideData.TARGET[story]);}
 int target(){if(preview||id<0||c.mode!=0||c.offlineLobby.opened||q.opened||c.net.chat.opened||c.presentation.settings)return 0;
  switch(id){case 1:return GuideData.HALL;default:return 0;}}
 int targetX(){int t=target();if(t==GuideData.HALL&&c.home.studioArt.active())return c.home.studioArt.center(2,true)/c.s;return t==GuideData.HALL?163:t==GuideData.BAG?64:t==GuideData.SHOP?22:t==GuideData.FORGE?83:t==GuideData.DUNGEON?236:t==GuideData.QUEST?108:-1;}
 int targetY(){int t=target();if(t==GuideData.HALL&&c.home.studioArt.active())return c.home.studioArt.center(2,false)/c.s;return t==GuideData.HALL?91:t==GuideData.BAG||t==GuideData.SHOP?216:t==GuideData.FORGE?79:t==GuideData.DUNGEON?161:t==GuideData.QUEST?200:-1;}
 int panelY(){return targetY()>=150?3:c.wideLayout!=null?68:125;}
 int previewY(){return panelY()==3?121:c.wideLayout!=null?8:75;}
 void navigate(int target){if(c.onlineBattle()||c.net.roomId!=0)return;q.opened=false;q.directBoard=false;if(target==GuideData.BAG||target==GuideData.VIP||target==GuideData.WING){c.bagTab=0;c.openBag();c.bag.switchTab(target==GuideData.WING?1:2);if(target==GuideData.BAG){for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==BagScreen.QUEST_GIFT_KIND){c.bag.selected=i;c.bag.page=i/BagScreen.PAGE;c.bag.focus=i%BagScreen.PAGE;break;}}if(target==GuideData.WING){c.bag.switchTab(1);}return;}if(target==GuideData.SHOP){c.openShop();return;}if(target==GuideData.FORGE){c.forge.open();return;}if(c.mode!=0)c.openLobby();if(target==GuideData.HALL){c.lobbySelection=2;c.home.activate();}else if(target==GuideData.DUNGEON){if(c.onlineAccount())c.net.openDungeon();else c.offlineDungeon.open();}else if(target==GuideData.TRAIN){if(c.onlineAccount()){c.message("Nhấn O ở sảnh để chuyển Offline và luyện tập.");q.openNpc(1);}else q.practice.start(true,false,PhoneCanvas.ACTIVE_WEAPONS[q.weapon],q.map);}else q.openBoard();}
 int letters(){int n=0;for(int i=0;i<pages[page].length;i++)n+=pages[page][i].length();return n;}
 void next(){if(page+1<pages.length){page++;started=System.currentTimeMillis();return;}if(preview){previewMove(1);return;}if(q.features.feature>=0){q.features.finish();close();return;}int story=id;if(story>=0&&!replay&&!q.seen(story)){if(q.scope==1){if(q.request("queststory",story))close();}else{q.local.book.storySeen|=1L<<story;if(q.local.save()){close();confirmed(story);}else c.message("Chưa lưu được câu chuyện. Hãy thử lại.");}}else {close();if(story>=0)confirmed(story);}}
 // NPC dialogue uses the same white / lavender speech style as battle dialogue.
 String[] wrapStrong(String value,int width){Vector out=new Vector();int start=0;while(start<value.length()){int end=start,last=-1;while(end<value.length()){if(value.charAt(end)==' ')last=end;if(c.army.width(value.substring(start,end+1),ArmyFont.BOLD)>width)break;end++;}if(end<value.length()&&last>start)end=last;if(end==start)end++;out.addElement(value.substring(start,end));start=end;while(start<value.length()&&value.charAt(start)==' ')start++;}String[] lines=new String[out.size()];out.copyInto(lines);return lines;}
 int lineHeight(boolean strong){return 11;}
 void bubble(int x,int y,int w,int h,int tailX,int tailY,String[] lines,int visible){bubble(x,y,w,h,tailX,tailY,lines,visible,false);}
 void bubble(int x,int y,int w,int h,int tailX,int tailY,String[] lines,int visible,boolean strong){bubble(x,y,w,h,tailX,tailY,lines,visible,strong,null);}
 void bubble(int x,int y,int w,int h,int tailX,int tailY,String[] lines,int visible,boolean strong,String title){
  c.g.setColor(0x302d2e);c.g.fillRoundRect(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s,12*c.s,12*c.s);
  c.g.fillTriangle(c.ox+(x+3)*c.s,c.oy+(y+h/2-7)*c.s,c.ox+(x+3)*c.s,c.oy+(y+h/2+8)*c.s,c.ox+tailX*c.s,c.oy+tailY*c.s);
  c.g.setColor(0xc6cfee);c.g.fillRoundRect(c.ox+(x+1)*c.s,c.oy+(y+1)*c.s,(w-2)*c.s,(h-2)*c.s,11*c.s,11*c.s);
  c.g.setColor(0xffffff);c.g.fillRoundRect(c.ox+(x+3)*c.s,c.oy+(y+3)*c.s,(w-6)*c.s,(h-6)*c.s,8*c.s,8*c.s);
  c.g.fillTriangle(c.ox+(x+4)*c.s,c.oy+(y+h/2-5)*c.s,c.ox+(x+4)*c.s,c.oy+(y+h/2+6)*c.s,c.ox+(tailX+3)*c.s,c.oy+tailY*c.s);
  int cx=c.g.getClipX(),cy=c.g.getClipY(),cw=c.g.getClipWidth(),ch=c.g.getClipHeight();c.g.clipRect(c.ox+(x+6)*c.s,c.oy+(y+3)*c.s,(w-12)*c.s,(h-6)*c.s);
  int titleSpace=0;
  if(title!=null){
   c.army.draw(c.pcShort(title,w-16),x+8,y+6,ArmyFont.SMALL,c.army.image(ArmyFont.SMALL,ArmyFont.INK));
   c.g.setColor(0xc6cfee);c.g.drawLine(c.ox+(x+8)*c.s,c.oy+(y+18)*c.s,c.ox+(x+w-8)*c.s,c.oy+(y+18)*c.s);
   titleSpace=17;
  }
  Image face=c.army.image(strong?ArmyFont.BOLD:ArmyFont.SMALL,strong?ArmyFont.GREEN:ArmyFont.INK);
  for(int r=0;r<lines.length;r++){String line=lines[r];int n=Math.max(0,Math.min(visible,line.length()));c.army.draw(line,x+8,y+titleSpace+(strong?5:7)+r*11,strong?ArmyFont.BOLD:ArmyFont.SMALL,face,n);visible-=line.length();}
  c.g.setClip(cx,cy,cw,ch);
 }
 void draw(){if(!opened)return;q.preload();if(c.wideLayout!=null){draw360();return;}int py=panelY();if(preview){int vy=previewY();c.rect(5,vy,310,49,0x372b18);c.pcCenter("TEST NPC "+(previewIndex+1)+"/"+previewCount(),160,vy+4);String label=previewIndex<GuideData.CHAPTERS.length?GuideData.CHAPTERS[previewIndex]:previewIndex<GuideData.STORY.length+COACH.length?"Hướng dẫn thực hành":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length?"Lời chào":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length+GuideData.RANDOM.length?"Lời thoại ngẫu nhiên":"Hướng dẫn mới";c.pcCenter(c.pcShort(label,300),160,vy+16);c.pcCenter("< Trước",53,vy+34);c.pcCenter("Sau >",160,vy+34);c.pcCenter("Thoát",267,vy+34);}
  Image face=q.portraits[npc];if(face!=null)c.img(face,11+(87-face.getWidth()/c.s)/2,py+14+(82-face.getHeight()/c.s));
  c.pcText(GuideData.ROLES[npc],104,py+6);String[] lines=pages[page];int available=(int)Math.min(10000L,(System.currentTimeMillis()-started)/22);
  bubble(100,py+20,212,Math.max(28,lines.length*lineHeight(emphasis!=null&&emphasis[page])+14),85,py+49,lines,available,emphasis!=null&&emphasis[page]);
  c.pcText((page+1)+"/"+pages.length+"  Tiếp tục",108,py+96);int x=targetX(),y=targetY();if(page==pages.length-1&&x>=14&&x<=306&&y>=42&&y<240)tour.marker(x-14,y,28,Math.min(28,240-y));
 }

 void draw360(){
  Native360Layout layout=c.wideLayout;boolean previous=layout.direct;layout.direct=true;
  try{
   int py=panelY();
   if(preview){int vy=previewY();c.rect(5,vy,310,49,0x372b18);c.pcCenter("TEST NPC "+(previewIndex+1)+"/"+previewCount(),160,vy+4);String label=previewIndex<GuideData.CHAPTERS.length?GuideData.CHAPTERS[previewIndex]:previewIndex<GuideData.STORY.length+COACH.length?"Hướng dẫn thực hành":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length?"Lời chào":previewIndex<GuideData.STORY.length+COACH.length+GuideData.GREET.length+GuideData.RANDOM.length?"Lời thoại ngẫu nhiên":"Hướng dẫn mới";c.pcCenter(c.pcShort(label,300),160,vy+16);c.pcCenter("< Trước",53,vy+34);c.pcCenter("Sau >",160,vy+34);c.pcCenter("Thoát",267,vy+34);}
   Image face=q.portraits[npc];
   if(face!=null)c.img(face,11+(87-face.getWidth()/c.s)/2,py+88-face.getHeight()/c.s);
   String[] lines=pages[page];boolean strong=emphasis!=null&&emphasis[page];
   int available=(int)Math.min(10000L,(System.currentTimeMillis()-started)/22);
   int h=Math.max(45,lines.length*lineHeight(strong)+31);
   bubble(100,py+7,212,h,85,py+37,lines,available,strong,GuideData.ROLES[npc]);
   c.pcText((page+1)+"/"+pages.length+"  Tiếp tục",108,py+10+h);
   int x=targetX(),y=targetY();
   if(page==pages.length-1&&x>=14&&x<=306&&y>=42&&y<240){
    // The home island is fitted uniformly and centered, the toolbar is not.
    if(target()==GuideData.HALL&&c.home.studioArt.active()){ /* native island coordinate */ }else if(target()==GuideData.HALL||target()==GuideData.FORGE||target()==GuideData.DUNGEON){x=Home360Art.x(x);y=Home360Art.y(y);}
    else y=Home360Art.TOOL_BOTTOM-33;
    tour.marker360(x-14,y,28,Math.min(28,180-y));
   }
  }finally{layout.direct=previous;}
 }
 void arrow(int x,int y){if(arrow==null)arrow=c.combatRoomArt("quest-arrow");if(arrow==null)return;int frame=c.lite?0:(int)(System.currentTimeMillis()/40%19);c.part(arrow,frame*28,0,28,42,x-14,y-42,false);}
 boolean coachHit(int x,int y){return x>=54&&x<288&&y>=49&&y<105;}
 void drawCoach(){QuestPractice p=q.practice;if(!p.active||!p.lesson||c.mode!=1||c.game.active!=0||!c.battleControlsVisible()||c.freeCamera||c.powCutinTicks>0||c.combatTitles.size>0)return;int s=p.step;String hint=p.hint();if(hint==null)return;if(coachStep!=s||!hint.equals(coachText)){coachStep=s;coachText=hint;coachLines=wrapStrong(hint,176);}boolean direct=c.wideLayout!=null&&c.wideLayout.direct;if(c.wideLayout!=null)c.wideLayout.direct=true;
  try{c.img(q.heads[1],56,52);bubble(91,49,197,Math.max(28,coachLines.length*lineHeight(true)+14),82,65,coachLines,10000,true);}finally{if(c.wideLayout!=null)c.wideLayout.direct=direct;}
  p.drawTarget();
 }
}

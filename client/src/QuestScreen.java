import java.io.*;import java.util.Vector;import javax.microedition.lcdui.Image;
/** Three permanent NPCs and an eight-row, server-fed mission browser. */
final class QuestScreen {
 final PhoneCanvas c;final Attendance attendance;final OfflineQuests local=new OfflineQuests();final QuestPractice practice;final PracticeLab lab;final FeatureGuide features;final GuideDialog guide;final QuestInventory gifts;
 final Image[] portraits=new Image[3],heads=new Image[3];Image frame,dialog,scroll,bookIcon;Image boardSkin,catSkin,scopeSkin,rowSkin,claimSkin,markSkin,markDetail,markCategory,avatarSkin,avatarSmall,avatarTiny,dockSkin,rewardSkin,closeSkin,npcButton,giftSkin,modeSkin,pagePrevious,pageNext;final Image[] rewardArt=new Image[QuestBook.REWARDS];final boolean[] rewardTried=new boolean[QuestBook.REWARDS];final int[] rewardIds=new int[QuestBook.REWARDS+2];final String[][] rowLabels=new String[8][],wideRowLabels=new String[8][];int rewardCount,rewardPage;boolean directBoard;boolean opened,loading,autoChecked,onlineLoaded,awaiting;int npc,view,action,scope,category,page,selected,total,count,weapon,map,claimSlot,storyId;String claimTicket="",error="";final QuestBook.Row[] rows=new QuestBook.Row[8];final int[] onlineReady=new int[5];long onlineSeen,onlineAvailable;int cycleCap=12,cycleClaims,lastMode=-1,lastProfileStamp=0x80000000,pendingStory=-1;String[] detail=new String[0],rewardLines=new String[0],titleLines=new String[0];
 QuestScreen(PhoneCanvas canvas){c=canvas;attendance=new Attendance(this);practice=new QuestPractice(c,local);lab=new PracticeLab(c);guide=new GuideDialog(c,this);gifts=new QuestInventory(c,this);features=new FeatureGuide(this);}
 void refreshLocal(){if(c.onlineAccount())return;local.playerLevel=Progression.level(c.experience);local.refresh();QuestGear gear=new QuestGear();for(int k=0;k<=7;k++)for(int item=0;item<GarmentCatalog.count(c.gender,k);item++)if((k!=0||ShopCatalog.weapon(item))&&c.inventory.owns(k,item))gear.item(k,ForgeRules.allowed(k)?ForgeRules.rank(c.economy.ranks(),c.gender,k,item):0);gear.apply(local.book); }
 void preload(){prepareAvatars();if(frame!=null)return;frame=c.combatRoomArt("quest-frame");dialog=c.combatRoomArt("quest-dialog");scroll=c.combatRoomArt("quest-scroll");bookIcon=c.combatRoomArt("quest-book");if(guide.arrow==null)guide.arrow=c.combatRoomArt("quest-arrow");for(int i=0;i<3;i++){if(portraits[i]==null)portraits[i]=c.combatRoomArt("quest-npc"+i);if(heads[i]==null)heads[i]=c.combatRoomArt("quest-head"+i);}}
 void prepareAvatars(){if(avatarSkin==null)avatarSkin=c.combatRoomArt("quest-ui-avatars32");if(avatarSmall==null)avatarSmall=c.combatRoomArt("quest-ui-avatars22");if(avatarTiny==null)avatarTiny=c.combatRoomArt("quest-ui-avatars16");}
 void prepareBoard(){if(boardSkin!=null)return;prepareAvatars();boardSkin=c.combatRoomArt("quest-ui-board");catSkin=c.combatRoomArt("quest-ui-cats");scopeSkin=c.combatRoomArt("quest-ui-scopes");rowSkin=c.combatRoomArt("quest-ui-rows");claimSkin=c.combatRoomArt("quest-ui-claim");markSkin=c.combatRoomArt("quest-ui-marks-list");markDetail=c.combatRoomArt("quest-ui-marks-detail");markCategory=c.combatRoomArt("quest-ui-mark-category");rewardSkin=c.combatRoomArt("quest-ui-reward");giftSkin=c.combatRoomArt("quest-gifts");modeSkin=c.combatRoomArt("mode-switch");closeSkin=c.combatRoomArt("bag715-close");npcButton=NativeUi.fit(c.combatRoomArt("popup751-button"),42*c.s,18*c.s,4*c.s);pagePrevious=c.combatRoomArt("shop716-previous");pageNext=c.combatRoomArt("shop716-next");}
 void clearBoardArt(){questScrollArt=null;questScrollDrag=treeTouch=false;wideBoard=wideCats=wideRows=wideMarks=wideAvatars=wideClaim=null;boardSkin=catSkin=scopeSkin=rowSkin=claimSkin=markSkin=markDetail=markCategory=avatarSkin=avatarSmall=avatarTiny=dockSkin=rewardSkin=closeSkin=npcButton=giftSkin=modeSkin=pagePrevious=pageNext=null;}
 static int badge(QuestBook.Row r){return r.claimed?0:r.ready()?2:r.progress==0?1:-1;}
 static int priority(QuestBook.Row r){return r.ready()?0:r.claimed?2:1;}
 final int[] catOrder={0,1,2,3,4},catRank={1,1,1,1,1};int onlineDoneMask;boolean openTopPending,attendanceMode;int attendanceDay=1,attendanceFirst=1;
 int categoryPriority(int cat){if(scope==1)return onlineReady[cat]>0?0:(onlineDoneMask&(1<<cat))!=0?2:1;boolean any=false,unfinished=false;for(int i=0;i<local.book.rows.length;i++){QuestBook.Row r=local.book.rows[i];if(r==null||r.category!=cat)continue;any=true;if(r.ready())return 0;if(!r.claimed)unfinished=true;}return any&&!unfinished?2:1;}
 void sortCategories(){int n=0;for(int cat=0;cat<5;cat++)catRank[cat]=categoryPriority(cat);for(int rank=0;rank<3;rank++)for(int cat=0;cat<5;cat++)if(catRank[cat]==rank)catOrder[n++]=cat;}
 int categoryIndex(int cat){for(int i=0;i<5;i++)if(catOrder[i]==cat)return i;return 0;}
 void drawBadge(int status,int x,int y,int w,int h){if(status<0)return;boolean detail=w>=44;int iw=detail?44:32,ih=detail?30:23;c.part(detail?markDetail:markSkin,status==1?iw:0,0,iw,ih,x+(w-iw)/2,y+(h-ih)/2,false); }
 void drawStatusDot(int x,int y,int boxW,int boxH,int color){int size=6;int cx=x+(boxW-size)/2,cy=y+(boxH-size)/2;c.g.setColor(0x432719);c.g.fillArc(c.ox+cx*c.s,c.oy+cy*c.s,(size+2)*c.s,(size+2)*c.s,0,360);c.g.setColor(color);c.g.fillArc(c.ox+(cx+1)*c.s,c.oy+(cy+1)*c.s,size*c.s,size*c.s,0,360);}

 int relatedNpc(){if(attendanceMode)return 0;if(count==0||rows[selected]==null)return scope==0?1:2;return QuestData.npc(rows[selected].id,rows[selected].metric);}
 void avatar(int who,int size,int x,int y){c.part(size==16?avatarTiny:size==22?avatarSmall:avatarSkin,who*size,0,size,size,x,y,false);}
 static final int CLAIM_X=173,CLAIM_Y=199,CLAIM_W=90,CLAIM_H=27;
 static final int TREE_TOP=49,CATEGORY_HEIGHT=18,QUEST_HEIGHT=21,VISIBLE_QUESTS=3;
 static final int ATTEND_CATEGORY_H=CATEGORY_HEIGHT,ATTEND_DAY_H=QUEST_HEIGHT;
 int categoryHeight(){return attendanceMode?ATTEND_CATEGORY_H:CATEGORY_HEIGHT;}
 int attendanceRowsY(){return TREE_TOP+ATTEND_CATEGORY_H;}
 int categoryY(int cat){int pos=categoryIndex(cat);return attendanceMode?attendanceRowsY()+VISIBLE_QUESTS*ATTEND_DAY_H+pos*ATTEND_CATEGORY_H:TREE_TOP+(pos+1)*CATEGORY_HEIGHT+(pos>categoryIndex(category)?VISIBLE_QUESTS*QUEST_HEIGHT:0);}
 void chooseAttendanceDay(int day){attendanceDay=Math.max(1,Math.min(7,day));if(attendanceDay<attendanceFirst)attendanceFirst=attendanceDay;else if(attendanceDay>=attendanceFirst+VISIBLE_QUESTS)attendanceFirst=attendanceDay-VISIBLE_QUESTS+1;}
 void leaveAttendance(){attendanceMode=false;page=0;load();}
 int firstVisible(){return Math.max(0,selected-VISIBLE_QUESTS+1);}
 int questListY(){return categoryY(category)+CATEGORY_HEIGHT;}
 boolean claimEnabled(){if(attendanceMode)return attendance.claimable()&&attendanceDay==attendance.nextDay();if(loading||count==0||scope==1&&c.net.roomId!=0)return false;QuestBook.Row r=rows[selected];return r.ready()&&(r.category!=3||cycleClaims<cycleCap);}
 boolean hasCompleted(){for(int i=0;i<5;i++)if(c.onlineAccount()?onlineReady[i]>0:local.book.ready(i)>0)return true;return false;}
 static int glowFrame(long now){int phase=(int)(Math.max(0L,now)/140%8);return phase<4?phase:7-phase;}
 void clearRewardArt(){for(int i=0;i<QuestBook.REWARDS;i++){rewardArt[i]=null;rewardTried[i]=false;}}
 void beforeBattle(){if(!practice.active){opened=false;directBoard=false;guide.close();}gifts.releaseArt();clearRewardArt();clearBoardArt();frame=dialog=scroll=bookIcon=null;for(int i=0;i<3;i++){portraits[i]=null;if(i!=1||!practice.active||!practice.lesson)heads[i]=null;}if(!practice.active||!practice.lesson)guide.arrow=null;}
 void releaseArt(){if(opened||guide.opened||practice.active)return;clearRewardArt();clearBoardArt();frame=dialog=scroll=bookIcon=guide.arrow=null;for(int i=0;i<3;i++)portraits[i]=heads[i]=null;}
 void sessionEnded(){if(lab.active){lab.active=lab.itemsOpen=lab.swapPending=false;c.game.combatObserver=null;c.releaseBattleArt();c.mode=0;}c.game.laboratory=false;clearRewardArt();clearBoardArt();opened=loading=onlineLoaded=false;guide.close();if(practice.active){practice.active=false;c.game.combatObserver=null;c.game.cheatAim=practice.savedAim;}homeReady();}
 void homeReady(){attendanceMode=false;attendance.loaded=attendance.busy=false;badgeResetOnline();features.feature=-1;gifts.reset();guide.completed=-1;guide.tour.reset();lastProfileStamp=0x80000000;pendingStory=-1;autoChecked=false;awaiting=false;onlineLoaded=false;onlineSeen=onlineAvailable=0;for(int i=0;i<5;i++)onlineReady[i]=0;onlineDoneMask=0;sortCategories();}
 boolean available(int story){long flags=scope==1?onlineAvailable:local.book.storyAvailable;return (flags&(1L<<story))!=0;}
 boolean seen(int story){return ((scope==1?onlineSeen:local.book.storySeen)&(1L<<story))!=0;}
 void tick(){if(c.battleAchievements.opened)return;scope=c.onlineAccount()?1:0;badgeTick();gifts.tick();guide.tick();if(c.mode==9||guide.preview)return;practice.tick();if(guide.tour.tick())return;features.tick();if(c.mode!=lastMode){if(c.mode==0){autoChecked=false;awaiting=false;}lastMode=c.mode;}if(c.mode!=0||c.offlineLobby.opened||c.offlineLobby.friendsOverlay||opened||guide.opened||c.popup.opened||c.presentation.settings||c.net.homeAfterLogin||c.net.choosingCharacter||c.net.inBattle||c.presentation.boot!=2)return;
  scope=c.onlineAccount()?1:0;if(scope==0)local.playerLevel=Progression.level(c.experience);if(c.onlineAccount()){int stamp=c.experience+c.owned*31+c.vip.experience*997+c.vip.owned*7919+(int)(c.economy.vipUntil^(c.economy.vipUntil>>>32));if(stamp!=lastProfileStamp){lastProfileStamp=stamp;autoChecked=false;}}
  if(c.onlineAccount()&&System.currentTimeMillis()>=nextOnlineBadgeCheck&&!loading)autoChecked=false;
  if(!autoChecked){if(c.onlineAccount()){if(!c.net.questsCap||c.net.busy||c.net.pending.length()>0)return;scope=1;category=0;page=0;if(!request("quests",0))return;nextOnlineBadgeCheck=System.currentTimeMillis()+60000L;}else {scope=0;refreshLocal();}autoChecked=true;}
  if(c.onlineAccount()&&!onlineLoaded)return;if(pendingStory>=0&&seen(0)&&seen(1)){int id=pendingStory;pendingStory=-1;if((id==13||id==16)&&available(id)&&!seen(id)){guide.open(id,false);awaiting=true;return;}}if(awaiting)return;int next=-1;int[] priorities={0,1,13,16};for(int i=0;i<priorities.length;i++){int id=priorities[i];if(!(scope==0&&id<2&&(local.book.storySeen&TutorialTour.DONE)!=0)&&available(id)&&!seen(id)){next=id;break;}}if(next>=0){guide.open(next,false);awaiting=true;}
 }
 void openNpc(int who){if(c.presentation.boot!=2||c.net.homeAfterLogin)return;if(c.net.roomId!=0||c.net.inBattle){c.message("Về sảnh để gặp NPC.");return;}if(c.net.choosingCharacter)return;c.typing.cancel();c.pressTouch=-1;c.held=c.fireKey=0;if(!c.net.logged)c.net.startupTried=true;preload();opened=true;directBoard=false;view=0;npc=who;action=0;error="";scope=c.onlineAccount()?1:0;if(scope==0)refreshLocal();if(scope==1&&!onlineLoaded)request("quests",0);}
 boolean achievementEntry;
 void openBoard(){openBoard(false);}
 void openAchievements(){openBoard(true);}
 void openBoard(boolean achievement){if(loading){c.message("Đang tải nhiệm vụ. Thử lại sau.");return;}if(c.net.inBattle||c.offlineLobby.searching||c.net.soloSearching()||c.net.matchQueued||c.presentation.boot!=2||c.net.homeAfterLogin||c.net.choosingCharacter)return;category=page=selected=questTreeOffset=0;c.typing.cancel();c.pressTouch=-1;c.held=c.fireKey=0;opened=true;npc=c.onlineAccount()?2:1;directBoard=true;achievementEntry=achievement;board(c.onlineAccount()?1:0);ackBadge();}
 void board(int group){if(group!=(c.onlineAccount()?1:0)){c.message(group==1?"Nhấn O ở sảnh để chơi Online.":"Về Offline để làm nhiệm vụ Offline.");return;}scope=group;view=1;attendanceMode=false;treeCollapsed=false;questTreeOffset=0;openTopPending=scope==1&&!achievementEntry;prepareBoard();if(scope==0)refreshLocal();sortCategories();category=achievementEntry?4:catOrder[0];achievementEntry=false;page=selected=0;load();}
 void closeBoard(){treeTouch=false;if(opened)ackBadge();attendanceMode=false;opened=false;directBoard=false;openTopPending=false;clearRewardArt();if(c.lite)releaseArt();}
 void openNpcMenu(){if(c.net.roomId!=0||c.offlineLobby.waiting||c.mode==19||c.mode==10){c.message("Về sảnh để gặp NPC.");return;}npc=relatedNpc();view=0;action=0;directBoard=false;}
 void nextRewards(){int pages=(rewardCount+3)/4;if(pages>1)rewardPage=(rewardPage+1)%pages;}

 boolean request(String op,int arg){if(!c.net.logged||!c.net.questsCap){error="Máy chủ cần cập nhật nhiệm vụ.";c.message(error);return false;}if(loading)return false;if(op.startsWith("queststory"))storyId=arg;boolean accepted=c.net.request(c.net.questParcelsCap?op+"3":c.net.questRewardsCap?op+"2":op);if(accepted){loading=true;error="";}return accepted;}
 void write(String op,DataOutputStream out)throws IOException{if(op.startsWith("questattend"))return;out.writeByte(op.startsWith("questparcel")?0:category);out.writeByte(op.startsWith("questparcel")?0:page);if(op.startsWith("questparcel")){gifts.write(op,out);return;}if(op.startsWith("questclaim")){out.writeByte(claimSlot);out.writeUTF(claimTicket);}else if(op.startsWith("queststory"))out.writeByte(storyId);}
 void read(String op,DataInputStream in)throws IOException{if(op.startsWith("questattend")){attendance.read(op,in);return;}int wire=in.readUnsignedByte();if(wire<1||wire>3)throw new IOException("Sai nhiệm vụ");int cat=in.readUnsignedByte(),pg=in.readUnsignedByte();in.readInt();in.readInt();cycleCap=in.readUnsignedByte();cycleClaims=in.readUnsignedByte();long previousAvailable=onlineAvailable;boolean hadOnline=onlineLoaded;onlineSeen=in.readLong();onlineAvailable=in.readLong();if(hadOnline){long fresh=onlineAvailable&~previousAvailable&~onlineSeen;for(int i=24;i>=8;i--)if((fresh&(1L<<i))!=0){pendingStory=i;break;}}for(int i=0;i<5;i++)onlineReady[i]=in.readUnsignedByte();int coins=in.readInt(),exp=in.readInt(),stone=in.readInt();int[] materials=new int[6];for(int i=0;i<4;i++)materials[i]=in.readInt();materials[4]=in.readInt();materials[5]=in.readInt();int vip=in.readInt(),gifts=in.readInt();int money=wire>=2?in.readInt():c.shoppingMoney;int nTotal=in.readUnsignedByte(),n=in.readUnsignedByte();if(cat>4||pg>(QuestBook.ROWS-1)/8||n>8||nTotal>QuestBook.ROWS)throw new IOException("Quá nhiều nhiệm vụ");QuestBook.Row[] incoming=new QuestBook.Row[8];for(int i=0;i<n;i++)incoming[i]=QuestBook.Row.read(in,wire);
  c.coins=coins;c.shoppingMoney=money;c.experience=exp;c.economy.onlineStones=stone;System.arraycopy(materials,0,c.economy.onlineMaterials,0,6);c.economy.giftBags=gifts;c.vip.cards[0]=vip;badgeOnline(cat,pg,incoming,nTotal);onlineLoaded=true;loading=false;error="";if(scope==1&&category==cat&&page==pg){count=n;total=nTotal;for(int i=0;i<8;i++)rows[i]=incoming[i];selected=Math.min(selected,Math.max(0,count-1));details();}if(wire>=3){this.gifts.read(op,in);if(in.available()>=2&&in.readUnsignedByte()==0x51){onlineDoneMask=in.readUnsignedByte()&31;if(in.available()>=2){c.owned=in.readUnsignedShort();if(in.available()>=2)c.owned|=in.readUnsignedShort()<<16;}}}boolean claimKnown=false,claimApplied=false;if(op.startsWith("questclaim")&&in.available()>=2&&in.readUnsignedByte()==0x52){claimKnown=true;claimApplied=in.readBoolean();}sortCategories();if(openTopPending&&opened&&view==1&&scope==1&&op.startsWith("quests")){openTopPending=false;if(category!=catOrder[0]){int previous=category;category=catOrder[0];page=0;if(request("quests",0)){count=total=selected=0;details();}else category=previous;}}if(op.startsWith("questclaim"))c.gifts.invalidateStock();if(op.startsWith("questclaim"))c.message(!claimKnown?"Đã cập nhật nhiệm vụ. Kiểm tra túi quà.":!claimApplied?"Phần thưởng này đã được nhận trước đó.":claimSlot==QuestData.SPEAR_QUEST+12?"Đã nhận VIP Thương Cổ":"Đã nhận vật phẩm nhiệm vụ");if(op.startsWith("queststory"))guide.confirmed(storyId);}
 void failed(String op,String message){if(!op.startsWith("quest"))return;if(op.startsWith("questattend"))attendance.busy=false;if(op.startsWith("questparcel"))gifts.failed();loading=false;error=message;c.message(message);}
 void load(){selected=0;error="";scope=c.onlineAccount()?1:0;if(scope==0)local.playerLevel=Progression.level(c.experience);if(scope==1){count=total=0;details();request("quests",0);return;}refreshLocal();sortCategories();total=0;count=0;for(int i=0;i<8;i++)rows[i]=null;for(int rank=0;rank<3;rank++)for(int i=0;i<QuestBook.ROWS;i++){QuestBook.Row r=local.book.rows[i];if(r==null||r.category!=category||priority(r)!=rank)continue;if(total>=page*8&&count<8){r.ticket="";rows[count++]=r;}total++;}cycleClaims=local.book.cycleClaims;cycleCap=12;details();}
 void details(){QuestBook.Row r=count>0?rows[selected]:null;titleLines=wrap(r==null?"":r.name,143);detail=wrap(r==null?"Chưa có nhiệm vụ. Hãy chọn nhóm khác.":r.description,177);rewardLines=wrap(r==null?"":QuestBook.rewardText(r),177);rewardCount=rewardPage=0;for(int i=0;i<8;i++){rowLabels[i]=i<count?wrap(rows[i].name,badge(rows[i])>=0?48:81):null;wideRowLabels[i]=c.wideLayout!=null&&i<count?wrap(rows[i].name,badge(rows[i])>=0?83:115):null;}if(r!=null){if(QuestData.rewardWeapon(r.id)>=0)rewardIds[rewardCount++]=-2;for(int i=0;i<QuestBook.REWARDS;i++)if(r.reward[i]>0||r.rewardMax[i]>0){rewardIds[rewardCount++]=i;if(view==1&&opened)loadReward(i);}if(DailyRewards.mission(r.category,r.roll)>=0&&!r.claimed&&(scope==0||c.net.attendanceCap))rewardIds[rewardCount++]=-1;}}
 void loadReward(int id){if(rewardTried[id])return;rewardTried[id]=true;String name=id==0?"wallet-coin":id==1?null:id<=8?"craft-material-"+(id-2):id==9?"vip-card-0":id==10?"gift786-1":"wallet-money";if(name!=null){Image im=c.combatRoomArt(name);if(im==null)return;int w=im.getWidth(),h=im.getHeight(),mw=22*c.s,mh=21*c.s;if(w>mw||h>mh){int dw=Math.min(mw,w*mh/h),dh=Math.max(1,h*dw/w);im=NativeUi.fit(im,Math.max(1,dw),dh,0);}rewardArt[id]=im;}}
 static final String[] BOARD_CATS={"Cố định","Ngày","Tuần","Tuần hoàn","Thành tựu"};
 static final String[] REWARD_NAMES={"Xu","EXP","Đá Lv1","Đá Lv2","Đá Lv3","Đá Lv4","Đá Lv5","May mắn","Bảo vệ","Thẻ VIP1","Túi quà","Tiền"};
 void rewardCell(int id,int amount,int x,int y){QuestBook.Row r=rows[selected];if(id<0){c.img(rewardSkin,x,y);int box=DailyRewards.mission(r.category,r.roll),weapon=QuestData.rewardWeapon(r.id);c.img(id==-1?c.gifts.boxIcon(box):c.weapons[weapon],x+1,y+1);String name=id==-1?GiftBoxRules.NAMES[box]:QuestData.weaponName(r.id);String[] lines=wrap(name,60);for(int i=0;i<Math.min(2,lines.length);i++)c.pcText(c.pcShort(lines[i],60),x+26,y+(lines.length==1?7:2+i*10));return;}int icon=r.icons[id];c.img(rewardSkin,x,y);Image im=rewardArt[id];if(icon>0&&giftSkin!=null)c.part(giftSkin,(icon-1)*22,0,22,22,x+1,y,false);else if(im!=null)c.img(im,x+2+(23-im.getWidth()/c.s)/2,y+(23-im.getHeight()/c.s)/2);else{c.rect(x+3,y+4,20,15,0x49351c);c.pcCenter(id==1?"EXP":"?",x+13,y+7);}String[] label=wrap(QuestGifts.label(id,icon),60);if(label.length==1)c.pcText(c.pcShort(label[0],60),x+26,y+7);else for(int j=0;j<Math.min(2,label.length);j++)c.pcText(c.pcShort(label[j],60),x+26,y+2+j*10);}



 String[] wrap(String value,int width){Vector lines=new Vector();int pos=0;while(pos<value.length()&&lines.size()<64){int end=pos,last=-1;while(end<value.length()){if(value.charAt(end)==' ')last=end;if(c.pcWidth(value.substring(pos,end+1))>width)break;end++;}if(end<value.length()&&last>pos)end=last;if(end==pos)end++;lines.addElement(value.substring(pos,end));pos=end;while(pos<value.length()&&value.charAt(pos)==' ')pos++;}String[] result=new String[lines.size()];lines.copyInto(result);return result;}
 void wallet(){guide.npc=1;guide.id=-1;guide.replay=true;guide.show("Túi thưởng Offline: "+QuestBook.rewardText(local.book.wallet)+". Hòm và lì xì ở trong Túi; mở để nhận xu, EXP hoặc vật phẩm Offline.");}
 void claim(){if(attendanceMode){if(!attendance.loaded&&!attendance.busy){attendance.open();return;}if(claimEnabled())attendance.claim();else if(!attendance.busy)c.message(attendanceState(attendanceDay)==2?"Đã nhận phần thưởng ngày này.":"Chưa đến ngày nhận thưởng.");return;}if(loading||count==0)return;if(scope==1&&c.net.roomId!=0){c.message("Về sảnh để nhận thưởng nhiệm vụ.");return;}QuestBook.Row r=rows[selected];if(!r.ready()){c.message(r.claimed?"Đã nhận phần thưởng.":"Chưa hoàn thành nhiệm vụ.");return;}try{if(scope==0){gifts.claimLocal(r);if(QuestData.rewardWeapon(r.id)>=0){c.owned|=local.book.unlockedWeapons();c.saveSettings();}load();c.message(local.failed?"Chưa lưu được. Giữ máy mở và thử lại.":QuestData.rewardWeapon(r.id)>=0?"Đã nhận "+QuestData.weaponName(r.id):"Đã nhận vật phẩm nhiệm vụ");}else{if(!c.net.questParcelsCap){c.message("Cập nhật máy chủ để nhận quà nhiệm vụ vào túi.");return;}claimSlot=r.slot;claimTicket=r.ticket;request("questclaim",0);}}catch(Exception e){if(scope==0)load();c.message(e.getMessage());}}
 void changeCategory(int delta){treeCollapsed=false;int pos=attendanceMode?0:categoryIndex(category)+1;int next=(pos+delta+6)%6;if(next==0){attendance.open();return;}attendanceMode=false;category=catOrder[next-1];page=0;load();}
 void changeScope(){c.message("Nhiệm vụ theo chế độ chơi. Nhấn O ở sảnh để đổi.");}
 void nextRow(int dir){if(count==0)return;int n=selected+dir;if(n>=0&&n<count){selected=n;treeCollapsed=false;int y=qListY()+n*QROW;if(y<treeTop()+questTreeOffset)questTreeOffset=y-treeTop();else if(y+QROW>treeTop()+questTreeOffset+treeHeight())questTreeOffset=y+QROW-treeTop()-treeHeight();details();return;}int pages=(total+7)/8;if(pages>1){page=(page+(dir>0?1:pages-1))%pages;load();}}
 void activate(){if(view==1){claim();return;}if(view==2){if(action>=0&&action<FeatureGuide.REPLAY.length)features.readAgain(FeatureGuide.REPLAY[action]);return;}
  if(npc==0){if(action==0){guide.greet(0,false);}else if(action==1){view=2;action=0;}else if(action==2){board(c.onlineAccount()?1:0);}else guide.greet(0,true);}
  else if(npc==1){if(action==0){board(0);}else if(action==1){local.book.tutorialStep=0;local.save();practice.start(true,false,PhoneCanvas.ACTIVE_WEAPONS[weapon],map);}else if(action==2||action==3)practice.start(false,action==3,PhoneCanvas.ACTIVE_WEAPONS[weapon],map);else if(action==4){view=2;action=0;}else if(action==6)lab.open();else guide.greet(1,true);}
  else{if(action==0)board(1);else if(action==1||action==2){if(!c.onlineAccount()){c.message("Đăng nhập để chinh chiến.");return;}opened=false;if(action==1)c.net.open();else c.net.openDungeon();}else if(action==3){view=2;action=0;}else guide.greet(2,true);}
 }
 int actions(){return npc==0?4:npc==1?7:5;}
 int storyCount(){return FeatureGuide.REPLAY.length;}
 int replayFirst(){return action/6*6;}
 void replayPage(int delta){int pages=(storyCount()+5)/6;action=((action/6+delta+pages)%pages)*6;}
 void key(int key,int dir,boolean ok){if(guide.opened&&guide.manualReplay){if(key==-7||key=='0')guide.close();else if(ok||key==-6)guide.next();return;}if(view==3&&opened){lab.roomKey(key,dir,ok);return;}if(guide.opened){if(guide.preview)guide.previewKey(key,dir,ok);else if(ok||!guide.tour.active()&&guide.id!=0&&guide.id!=1&&(key==-6||key==-7||key=='0'))guide.next();return;}if(practice.active&&c.mode==5){if(practice.lesson){c.net.results.key(key,dir,ok);return;}if(ok||key==-7||key=='0'){if(local.failed&&!local.save()){c.message("Chưa lưu được. Hãy thử lại.");return;}practice.leave();}return;}if(practice.active&&c.mode==1&&key=='*'){if(c.game.active!=0||!c.game.input())return;c.message("Hãy thực hiện thao tác mà Mia đang hướng dẫn.");return;}
  if(view==0&&npc==1&&key=='*'){wallet();return;}if(key==-7||key=='0'||view==1&&directBoard&&(key=='c'||key=='C')){if(view==1&&directBoard)closeBoard();else if(view>0){view=0;action=0;}else closeBoard();return;}if(loading&&view==1)return;
  if(view==1){if(key=='7'){attendance.open();return;}if(key=='m'||key=='M'){openNpcMenu();return;}if(key=='9'){if(!attendanceMode)nextRewards();return;}if(key=='*'&&count>0&&!attendanceMode){guide.npc=relatedNpc();guide.id=-1;guide.replay=true;QuestBook.Row r=rows[selected];guide.show(r.name+". "+r.description+". Xem thông tin quà trong túi đồ sau khi nhận.");return;}if(key=='#'){changeScope();return;}if(key>='1'&&key<='5'){attendanceMode=false;category=catOrder[key-'1'];page=0;load();return;}if(dir==1||dir==2){treeCollapsed=dir==1;revealTreeFocus();return;}if(dir==4||dir==8){if(treeCollapsed){moveCollapsed(dir==4?-1:1);return;}if(attendanceMode){chooseAttendanceDay(attendanceDay+(dir==4?-1:1));}else if(dir==4&&selected==0&&page==0&&categoryIndex(category)==0){attendance.open();}else nextRow(dir==4?-1:1);revealTreeFocus();return;}if(ok||key==-6){if(treeCollapsed){treeCollapsed=false;revealTreeFocus();}else claim();}return;}
  if(view==2){if(dir==1||dir==2)replayPage(dir==1?-1:1);else if(dir==4||dir==8)action=(action+(dir==4?-1:1)+storyCount())%storyCount();else if(ok||key==-6)activate();return;}
  if(key=='7'&&npc==1){weapon=(weapon+1)%PhoneCanvas.ACTIVE_WEAPONS.length;return;}if(key=='9'&&npc==1){map=(map+1)%PhoneCanvas.PVP_MAP_COUNT;return;}if(dir==1||dir==2){npc=(npc+(dir==1?2:1))%3;action=0;scope=c.onlineAccount()?1:0;return;}if(dir==4||dir==8)action=(action+(dir==4?actions()-1:1))%actions();else if(ok||key==-6)activate();}
 void pointer(int x,int y){if(guide.opened&&guide.manualReplay){guide.next();return;}if(view==3&&opened){lab.roomPointer(x,y);return;}if(guide.opened){if(guide.preview)guide.previewPointer(x,y);else if(!guide.tour.active()&&guide.id!=0&&guide.id!=1||x>=5&&x<315&&y>=guide.panelY()&&y<guide.panelY()+115)guide.next();return;}if(practice.active&&c.mode==5){if(practice.lesson)c.net.results.pointer(x,y);else key(-7,0,false);return;}if(practice.active&&c.mode==1){if(guide.coachHit(x,y))key('*',0,false);return;}if(x>=293&&y<25){closeBoard();return;}if(loading&&view==1)return;if(view==1){if(c.wideLayout!=null&&x==120&&y>=500){if(y<507)chooseAttendanceDay(y-499);else if(y>=510&&y<510+count){selected=y-510;details();}return;}if(c.wideLayout!=null&&x==121&&y>=240){int py=y-240;if(py<51||py>=160)scrollTree(py<51?-QROW:QROW);else{questScrollDrag=true;seekQuest360(py);}return;}if(x>=248&&x<293&&y<25||x>=276&&x<313&&y>=50&&y<88){openNpcMenu();return;}if(y>=25&&y<46){if(x>=8&&x<60)changeScope();return;}if(x>=7&&x<120){if(y>=TREE_TOP&&y<TREE_TOP+categoryHeight()){if(attendanceMode)leaveAttendance();else attendance.open();return;}if(attendanceMode&&y>=attendanceRowsY()&&y<attendanceRowsY()+VISIBLE_QUESTS*ATTEND_DAY_H){int day=attendanceFirst+(y-attendanceRowsY())/ATTEND_DAY_H;if(day==attendanceDay){if(day==attendanceFirst&&day>1)day--;else if(day==attendanceFirst+VISIBLE_QUESTS-1&&day<7)day++;}chooseAttendanceDay(day);return;}for(int cat=0;cat<5;cat++){int cy=categoryY(cat);if(y>=cy&&y<cy+categoryHeight()){boolean changed=attendanceMode||cat!=category;attendanceMode=false;if(changed){category=cat;page=0;load();}return;}}int top=questListY();if(!attendanceMode&&y>=top&&y<top+VISIBLE_QUESTS*QUEST_HEIGHT){int at=firstVisible()+(y-top)/QUEST_HEIGHT;if(at<count){selected=at;details();}return;}}if(!attendanceMode&&x>=124&&y>=88&&y<139){key('*',0,false);return;}if(!attendanceMode&&x>=124&&y>=139&&y<153){nextRewards();return;}if(y>=CLAIM_Y&&y<CLAIM_Y+CLAIM_H&&x>=CLAIM_X&&x<CLAIM_X+CLAIM_W){claim();return;}return;}
  if(view==0&&y>=28&&y<71){npc=Math.min(2,x/107);action=0;scope=c.onlineAccount()?1:0;return;}if(npc==1&&view==0&&x<160&&y>=195&&y<209){wallet();return;}if(npc==1&&view==0&&y>=209){if(x<160)key('7',0,false);else key('9',0,false);return;}if(view==2&&y>=197&&y<219&&x>=104){replayPage(x<205?-1:1);return;}if(x>=102&&y>=82&&(view!=2||y<196)){int at=(view==2?replayFirst():0)+(y-82)/(npc==1&&view==0?16:19);if(at<(view==2?storyCount():actions())){action=at;activate();}}}
 int marker(int who){if(who==1){for(int cat=0;cat<5;cat++)if(local.book.ready(cat)>0)return 2;}else if(c.onlineAccount()){for(int i=0;i<5;i++)if(onlineReady[i]>0)return 2;}long a=who==1||!c.onlineAccount()?local.book.storyAvailable:onlineAvailable,b=who==1||!c.onlineAccount()?local.book.storySeen:onlineSeen;for(int i=0;i<25;i++)if(GuideData.NPC[i]==who&&(a&~b&(1L<<i))!=0)return 1;return 0;}
 void mark(int who,int x,int y){int m=marker(who);if(m!=0)drawStatusDot(x-5,y-2,11,11,m==2?0x2bc84a:0xe04545);}
 void menuIcon(int who,int x,int y){avatar(who,32,x,y-2);}
 static final int TOOL=48;
 boolean offlineUnread=true,onlineUnread=true,offlineKnown;int offlineHash,onlineStoryHash;long nextBadgeCheck,nextOnlineBadgeCheck;
 final int[][] pageHash=new int[5][12];final boolean[][] pageKnown=new boolean[5][12];
 int rowHash(QuestBook.Row r){if(r==null)return 0;int h=r.id*31+r.target;h=h*31+r.progress;h=h*31+r.round;h=h*31+(r.claimed?1:0);h=h*31+r.name.hashCode();h=h*31+r.description.hashCode();for(int i=0;i<QuestBook.REWARDS;i++)h=((h*31+r.reward[i])*31+r.rewardMax[i])*31+r.icons[i];return h;}
 int offlineFingerprint(){int h=local.book.day*31+local.book.week;for(int i=0;i<local.book.rows.length;i++)h=h*31+rowHash(local.book.rows[i]);return h;}
 void badgeTick(){if(c.onlineAccount()||c.mode!=0||practice.active)return;long now=System.currentTimeMillis();if(now<nextBadgeCheck)return;nextBadgeCheck=now+1000;refreshLocal();int h=offlineFingerprint();if(!offlineKnown||h!=offlineHash)offlineUnread=!opened;offlineKnown=true;offlineHash=h;}
 void badgeResetOnline(){onlineUnread=true;onlineStoryHash=0;for(int i=0;i<5;i++)for(int j=0;j<12;j++)pageKnown[i][j]=false;}
 void badgeOnline(int cat,int pg,QuestBook.Row[] list,int total){int h=total;for(int i=0;i<list.length;i++)h=h*31+rowHash(list[i]);int story=(int)(onlineAvailable^(onlineAvailable>>>32));if(!opened&&(!pageKnown[cat][pg]||h!=pageHash[cat][pg]||story!=onlineStoryHash))onlineUnread=true;pageHash[cat][pg]=h;pageKnown[cat][pg]=true;onlineStoryHash=story;}
 void ackBadge(){if(c.onlineAccount())onlineUnread=false;else{offlineUnread=false;offlineHash=offlineFingerprint();offlineKnown=true;}}
 int attendanceState(int day){if(!attendance.loaded)return 0;int done=attendance.displayCount();if(day<=done)return 2;if(day==done+1&&attendance.claimable())return 1;return 0;}
 void drawAttendanceCategory(){int y=TREE_TOP,h=categoryHeight(),offset=(CATEGORY_HEIGHT-h)/2; c.clip(8,y,112,h);c.part(catSkin,(attendanceMode?1:0)*112,0,112,19,8,y-offset,false);avatar(0,16,10,y+1-offset);c.pcText(attendanceMode?"-":"+",29,y+4-offset);c.pcText("Điểm danh",39,y+4-offset);if(!c.onlineAccount()?DailyRewards.due(local.book,QuestBook.day(System.currentTimeMillis())):attendance.claimable())drawStatusDot(101,y+3-offset,12,12,0x2bc84a);c.all();}
 int attendanceBadge(int day){if(!attendance.loaded)return -1;int state=attendanceState(day);return state==2?0:state==1?2:1;}
 void drawAttendanceDays(){for(int day=attendanceFirst;day<=7&&day<attendanceFirst+VISIBLE_QUESTS;day++){int y=attendanceRowsY()+(day-attendanceFirst)*ATTEND_DAY_H,status=attendanceBadge(day);c.clip(8,y,111,QUEST_HEIGHT);c.part(rowSkin,(day==attendanceDay?1:0)*111,0,111,23,8,y,false);c.all();c.clip(10,y,status>=0?65:99,QUEST_HEIGHT);c.pcText("Ngày "+day,11,y+5);c.all();if(status>=0){c.clip(8,y,111,QUEST_HEIGHT);drawBadge(status,77,y,41,21);c.all();}}}
 void attendanceIcon(int icon,int x,int y){if(giftSkin!=null&&icon>0)c.part(giftSkin,(icon-1)*22,0,22,22,x,y,false);}
 void attendanceReward(int x,int y,int icon,int art,String name,String amount){c.img(rewardSkin,x,y);if(icon>0)attendanceIcon(icon,x+1,y);else{loadReward(art);Image im=rewardArt[art];if(im!=null)c.img(im,x+2+(23-im.getWidth()/c.s)/2,y+(23-im.getHeight()/c.s)/2);}c.pcText(c.pcShort(name,60),x+26,y+1);c.pcText(c.pcShort(amount,60),x+26,y+11);}
 void drawAttendancePanel(){
  int day=attendanceDay,state=attendanceState(day),level=Progression.level(c.experience),grade=QuestGifts.band(level);
  c.rect(125,50,187,38,0x8e6632);c.pcText("Điểm danh - Ngày "+day,128,52);c.pcText(GuideData.ROLES[0],128,77);avatar(0,32,278,53);
  String status=attendance.busy?"Đang tải...":!attendance.loaded?"Bấm 7 để tải lại":state==2?"Đã nhận thưởng":state==1?"Có thể nhận hôm nay":"Chưa đến ngày nhận";
  c.pcText("Mỗi ngày điểm danh một lần.",128,90);c.pcText(day==7?"Nhận thêm quà mốc 7 ngày.":"Đủ 7 ngày sẽ lặp lại.",128,100);c.pcText(c.pcShort(status,130),128,110);
  c.pcText(c.pcShort((state!=0?"1 / 1":"0 / 1")+"  ("+attendance.displayCount()+"/7 ngày)",130),128,127);int mark=attendanceBadge(day);if(mark>=0)drawBadge(mark,260,112,49,25);
  c.rect(125,140,187,13,0x8e6632);c.pcText("Phần thưởng",128,141);
  attendanceReward(127,153,QuestGifts.icon(0,level),0,"Hòm xu","500-1000");attendanceReward(219,153,QuestGifts.icon(2+grade,level),2+grade,"Hòm đá Lv"+(grade+1),"5-15 viên");
  if(day==7){attendanceReward(127,176,0,10,"Tài lộc","x1");attendanceReward(219,176,0,9,"Thẻ VIP1","+100 EXP");}
  c.part(claimSkin,(claimEnabled()?1:0)*CLAIM_W,0,CLAIM_W,CLAIM_H,CLAIM_X,CLAIM_Y,false);
 }
 void drawTool(int center,int bottom,boolean focus){if(dockSkin==null)dockSkin=c.combatRoomArt("quest-ui-dock-sharp");int y=bottom-30-(focus?3:0),x=center-15;int phase=focus?Math.min(3,glowFrame(System.currentTimeMillis())+1):0;c.part(dockSkin,phase*30,0,30,30,x,y,false);int color=hasCompleted()?0x36d34a:(c.onlineAccount()?onlineUnread:offlineUnread)?0xf23e35:0;if(color!=0){c.g.setColor(0x432719);c.g.fillArc(c.ox+(x+23)*c.s,c.oy+y*c.s,7*c.s,7*c.s,0,360);c.g.setColor(color);c.g.fillArc(c.ox+(x+24)*c.s,c.oy+(y+1)*c.s,5*c.s,5*c.s,0,360);}}

 void draw(){if(view==3){lab.drawRoom();return;}if(view==1){if(!c.lite)preload();prepareBoard();}else preload();if(view==1&&c.wideLayout!=null){drawBoard360();return;}c.all();c.img(view==1?boardSkin:frame,0,0);if(view==1)avatar(relatedNpc(),22,8,1);if(view==1)HeaderArt.panel(c,HeaderArt.PANEL_QUEST,37,15);else c.pcText("HÀNH TRÌNH CHIẾN BINH",10,10);if(view==1)c.img(closeSkin,293,3);else c.pcText("X",300,10);
  if(view==1){drawBoard();return;}
  for(int i=0;i<3;i++){int x=8+i*103;c.img(c.ui.button(100,38),x,29);if(npc==i)c.drawSelectionGlowPhase(x,29,100,38,0);menuIcon(i,x+3,33);c.pcCenter(c.pcShort(GuideData.MENUS[i],62),x+65,47);mark(i,x+92,31);}Image face=portraits[npc];c.img(face,9+(89-face.getWidth()/c.s)/2,99+(86-face.getHeight()/c.s));c.pcText(c.pcShort(GuideData.ROLES[npc],89),9,185);
  if(view==2){int start=replayFirst();c.pcCenter("Đọc lại hướng dẫn",205,69);for(int i=0;i<6&&start+i<storyCount();i++)c.ui.button(FeatureGuide.REPLAY_NAMES[start+i],104,82+i*19,202,18,start+i==action);c.ui.button("< Trước",104,199,72,18,false);c.ui.button("Sau >",234,199,72,18,false);c.pcCenter((action+1)+"/"+storyCount(),205,202);}
  else{String[][] labels={{"Trò chuyện","Đọc lại hướng dẫn","Xem nhiệm vụ","Nghe chuyện hôm nay"},{"Nhiệm vụ Offline","Học chiến đấu từ đầu","Sân tập 1 đấu 1 Bot","Thử thách 1 đấu 2 Bot","Đọc lại hướng dẫn","Trò chuyện","Luyện tập tự do"},{"Nhiệm vụ Online","Đến sảnh PVP","Viễn chinh phó bản","Đọc lại hướng dẫn","Trò chuyện"}};for(int i=0;i<labels[npc].length;i++)c.ui.button(labels[npc][i],104,82+i*(npc==1?16:19),202,npc==1?15:18,i==action);}
  if(npc==1&&view==0){c.pcText("Ví tập: "+local.book.wallet[0]+" xu • "+local.book.wallet[1]+" EXP",10,198);c.pcText(c.pcShort("7: "+PhoneCanvas.WEAPON_NAMES[PhoneCanvas.ACTIVE_WEAPONS[weapon]],146),10,211);c.pcText("9: Bản đồ "+(map+1),172,211);}c.pcText(c.pcShort(error.length()>0?error:loading?"Đang tải nhiệm vụ...":"←→ NPC • Lên/xuống • OK đồng ý • 0 trở về",301),9,228);
 }
 // Native board: all six categories and three expanded rows fit without overlap.
 static final int QTOP=38,QCAT=18,QROW=23;
 WideModalArt questScrollArt;boolean questScrollDrag;
 Image wideBoard,wideCats,wideRows,wideMarks,wideAvatars,wideClaim;
 int questTreeOffset;boolean treeCollapsed,treeTouch,treeMoved;int treePressY,treeLastY,treePressX;
 int treeTop(){return c.wideLayout==null?49:QTOP;}
 int treeHeight(){return c.wideLayout==null?176:132;}
 int treeRows(){return treeCollapsed?0:attendanceMode?7:count+(total>8?1:0);}
 int qTreeMax(){return Math.max(0,6*QCAT+treeRows()*QROW-treeHeight());}
 void scrollTree(int delta){questTreeOffset=Battle.clamp(questTreeOffset+delta,0,qTreeMax());}
 void seekQuest360(int y){questTreeOffset=Battle.clamp((y-51-9)*qTreeMax()/90,0,qTreeMax());}
 int qAttendanceY(){return treeTop()+QCAT;}
 int qCategoryY(int cat){int i=categoryIndex(cat);return attendanceMode?qAttendanceY()+treeRows()*QROW+i*QCAT:treeTop()+(i+1)*QCAT+(i>categoryIndex(category)?treeRows()*QROW:0);}
 int qListY(){return qCategoryY(category)+QCAT;}
 boolean wideBoardInput(){return opened&&view==1&&!guide.opened&&!c.popup.opened&&!c.typing.active()&&!c.keyBindings.opened&&!c.battleAchievements.opened&&!c.presentation.settings;}
 int wideBoardPointer(int x,int y,boolean horizontal){
  int xx=0,yy=239;
  if(x>=293&&y<24){xx=300;yy=10;}
  else if(x>=248&&x<293&&y<22){xx=270;yy=10;}
  else if(x>=8&&x<61&&y>=22&&y<37){xx=35;yy=35;}
  else if(x>=112&&x<122&&y>=QTOP&&y<174){xx=121;yy=240+y;}
  else if(x>=8&&x<112&&y>=QTOP){
   xx=40;int contentY=y+questTreeOffset;
   if(y>=170){xx=0;yy=239;}
   else if(contentY<QTOP+QCAT)yy=TREE_TOP+2;
   else if(attendanceMode&&contentY>=qAttendanceY()&&contentY<qAttendanceY()+7*QROW){xx=120;yy=500+(contentY-qAttendanceY())/QROW;}
   else if(!attendanceMode&&contentY>=qListY()&&contentY<qListY()+count*QROW){xx=120;yy=510+(contentY-qListY())/QROW;}
   else for(int cat=0;cat<5;cat++)if(contentY>=qCategoryY(cat)&&contentY<qCategoryY(cat)+QCAT){yy=categoryY(cat)+2;break;}
  }else if(x>=276&&x<313&&y>=38&&y<65){xx=285;yy=60;}
  else if(x>=124&&x<313&&y>=65&&y<97){xx=150;yy=100;}
  else if(x>=124&&x<313&&y>=97&&y<108){xx=150;yy=145;}
  else if(x>=188&&x<248&&y>=150&&y<168){xx=215;yy=205;}
  return horizontal?xx:yy;
 }
 Image qFit(Image im,int w,int h){return im==null?null:NativeUi.fit(im,w*c.s,h*c.s,0);}
 void qSmall(String text,int x,int y,int limit){
  if(text==null)return;if(c.wideLayout==null){c.pcText(c.pcShort(text,limit),x,y);return;}int width=0,n=0;
  while(n<text.length()){int a=Math.max(1,(c.army.advance(text.charAt(n),ArmyFont.SMALL)*3+2)/4);if(width+a>limit-2)break;width+=a;n++;}
  c.net.waiting.teamText(n==text.length()?text:text.substring(0,n),x+width/2,y,limit);
 }
 void qAvatar(int who,int x,int y){c.part(wideAvatars,who*12,0,12,12,x,y,false);}
 void qMark(int status,int x,int y){if(status>=0)c.part(wideMarks,status==1?20:0,0,20,14,x,y,false);}
 void qCategory(int y,String name,int who,boolean expanded,int state){
  c.part(wideCats,expanded?112:0,0,112,QCAT,8,y,false);qAvatar(who,10,y+3);
  qSmall(expanded?"-":"+",25,y+5,10);qSmall(name,36,y+5,63);
  if(state==0||state==1)drawStatusDot(98,y+1,12,12,state==0?0x2bc84a:0xe04545);
 }
 void qRow(int y,String text,String[] lines,int who,boolean selected,int status){
  c.part(wideRows,selected?111:0,0,111,QROW,8,y,false);qAvatar(who,10,y+5);
  int width=status>=0?62:82;
  if(lines==null)qSmall(text,27,y+7,width);
  else for(int i=0;i<2&&i<lines.length;i++)qSmall(lines[i]+(i==1&&lines.length>2?"...":""),27,y+(lines.length==1?7:3+i*9),width);
  qMark(status,91,y+4);
 }
 void revealTreeFocus(){int y=attendanceMode?(treeCollapsed?treeTop():qAttendanceY()+(attendanceDay-1)*QROW):(treeCollapsed||count==0?qCategoryY(category):qListY()+selected*QROW);int h=treeCollapsed||!attendanceMode&&count==0?QCAT:QROW;
   if(y<treeTop()+questTreeOffset)questTreeOffset=y-treeTop();else if(y+h>treeTop()+questTreeOffset+treeHeight())questTreeOffset=y+h-treeTop()-treeHeight();scrollTree(0);
 }
 void moveCollapsed(int delta){int pos=attendanceMode?0:categoryIndex(category)+1;int next=(pos+delta+6)%6;if(next==0){attendance.open();}else{attendanceMode=false;category=catOrder[next-1];page=0;load();}treeCollapsed=true;revealTreeFocus();}
 void treeFocus(int y,int h){int color=System.currentTimeMillis()/180%2==0?0xfff473:0xffb631;c.rect(8,y,103,1,color);c.rect(8,y+h-1,103,1,color);c.rect(8,y,1,h,color);c.rect(110,y,1,h,color);}
 void qClaim(){c.part(wideClaim,claimEnabled()?60:0,0,60,18,188,150,false);}
 void prepareTree(){if(wideCats==null){wideCats=qFit(catSkin,224,QCAT);wideRows=qFit(rowSkin,222,QROW);wideMarks=qFit(markSkin,40,14);wideAvatars=qFit(avatarTiny,36,12);}}
 void drawTree(){
   prepareTree();int top=treeTop(),h=treeHeight(),track=h-24;
   questTreeOffset=Battle.clamp(questTreeOffset,0,qTreeMax());c.clip(8,top,104,h);
   qCategory(top-questTreeOffset,"Điểm danh",0,attendanceMode&&!treeCollapsed,(!c.onlineAccount()?DailyRewards.due(local.book,QuestBook.day(System.currentTimeMillis())):attendance.claimable())?0:2);
   if(attendanceMode&&!treeCollapsed)for(int day=1;day<=7;day++)qRow(qAttendanceY()+(day-1)*QROW-questTreeOffset,"Ngày "+day,null,0,day==attendanceDay,attendanceBadge(day));
   for(int cat=0;cat<5;cat++){boolean expanded=!attendanceMode&&!treeCollapsed&&cat==category;qCategory(qCategoryY(cat)-questTreeOffset,QuestBook.CATEGORIES[cat],expanded?relatedNpc():scope==0?1:cat==4?0:2,expanded,catRank[cat]);}
   for(int i=0;!attendanceMode&&!treeCollapsed&&i<count;i++){QuestBook.Row r=rows[i];if(r!=null)qRow(qListY()+i*QROW-questTreeOffset,r.name,c.wideLayout==null?rowLabels[i]:wideRowLabels[i],QuestData.npc(r.id,r.metric),i==selected,badge(r));}
   if(!attendanceMode&&!treeCollapsed&&total>8){int y=qListY()+count*QROW-questTreeOffset;c.part(wideRows,0,0,111,QROW,8,y,false);qSmall("<",15,y+7,12);qSmall((page+1)+"/"+((total+7)/8),43,y+7,45);qSmall(">",96,y+7,12);}
   int fy=attendanceMode?(treeCollapsed?top:qAttendanceY()+(attendanceDay-1)*QROW):(treeCollapsed||count==0?qCategoryY(category):qListY()+selected*QROW);treeFocus(fy-questTreeOffset,treeCollapsed||!attendanceMode&&count==0?QCAT:QROW);
   c.all();if(questScrollArt==null)questScrollArt=new WideModalArt(c);
   questScrollArt.img("invite-up",112,top,9,12);questScrollArt.img("invite-track",112,top+12,9,track);questScrollArt.img("invite-down",112,top+h-12,9,12);
   questScrollArt.img("invite-thumb",113,top+12+questTreeOffset*(track-18)/Math.max(1,qTreeMax()),7,18);
 }
 boolean treePress(int x,int y){if(!wideBoardInput()||x<8||x>=122||y<treeTop()||y>=treeTop()+treeHeight())return false;treeTouch=true;treeMoved=false;treePressX=x;treePressY=treeLastY=y;return true;}
 void treeSeek(int y){int top=treeTop(),h=treeHeight();questTreeOffset=Battle.clamp((y-top-21)*qTreeMax()/Math.max(1,h-42),0,qTreeMax());}
 boolean treeDrag(int x,int y){if(!treeTouch)return false;if(Math.abs(y-treePressY)>=4||treeMoved){if(treePressX>=112)treeSeek(y);else scrollTree(treeLastY-y);treeMoved=true;treeLastY=y;}return true;}
 boolean treeRelease(int x,int y){if(!treeTouch)return false;treeTouch=false;if(treeMoved)return true;if(!wideBoardInput()||loading)return true;int top=treeTop();if(treePressX>=112){if(y<top+12)scrollTree(-QROW);else if(y>=top+treeHeight()-12)scrollTree(QROW);else treeSeek(y);return true;}if(x<8||x>=112||y<top||y>=top+treeHeight())return true;int at=y+questTreeOffset;
   if(at<top+QCAT){if(attendanceMode){treeCollapsed=!treeCollapsed;}else{treeCollapsed=false;attendance.open();}revealTreeFocus();return true;}
   if(attendanceMode&&!treeCollapsed&&at>=qAttendanceY()&&at<qAttendanceY()+7*QROW){chooseAttendanceDay(1+(at-qAttendanceY())/QROW);return true;}
   for(int cat=0;cat<5;cat++){int cy=qCategoryY(cat);if(at>=cy&&at<cy+QCAT){if(!attendanceMode&&category==cat)treeCollapsed=!treeCollapsed;else{treeCollapsed=false;attendanceMode=false;category=cat;page=0;load();}revealTreeFocus();return true;}}
   if(!attendanceMode&&!treeCollapsed&&at>=qListY()&&at<qListY()+count*QROW){selected=(at-qListY())/QROW;details();}else if(!attendanceMode&&!treeCollapsed&&total>8&&at>=qListY()+count*QROW&&at<qListY()+(count+1)*QROW){int next=page+(x<60?-1:1);if(next>=0&&next<(total+7)/8){page=next;load();questTreeOffset=Math.max(0,qListY()-treeTop());}}return true;
 }
 void drawBoard360(){
  boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
  try{
   if(wideBoard==null){wideBoard=qFit(boardSkin,320,180);prepareTree();wideClaim=qFit(claimSkin,120,18);}
   c.all();c.img(wideBoard,0,0);avatar(relatedNpc(),22,8,1);HeaderArt.panel(c,HeaderArt.PANEL_QUEST,37,11);c.img(closeSkin,293,2);c.img(npcButton,248,2);c.pcCenter(c.shortcutLabel("NPC (M)"),269,5);
   c.clip(9,22,20,15);c.img(modeSkin,9,22);c.all();c.pcText(scope==1?"Online":"Offline",31,24);c.pcCenter("Nhiệm vụ theo chế độ chơi",215,23);
   drawTree();
   // The right panel retains the E6 hierarchy, but uses fixed native coordinates.
   c.rect(125,38,187,25,0x8e6632);c.rect(125,97,187,11,0x8e6632);qSmall("Phần thưởng",128,98,140);
   if(attendanceMode){
    int day=attendanceDay,state=attendanceState(day),level=Progression.level(c.experience),grade=QuestGifts.band(level);
    c.pcText("Điểm danh - Ngày "+day,128,39);qSmall(GuideData.ROLES[0],128,53,143);avatar(0,22,287,39);
    qSmall("Mỗi ngày điểm danh một lần.",128,65,177);qSmall(day==7?"Nhận thêm quà mốc 7 ngày.":"Đủ 7 ngày sẽ lặp lại.",128,74,177);
    qSmall(attendance.busy?"Đang tải...":!attendance.loaded?"Bấm 7 để tải lại":state==2?"Đã nhận thưởng":state==1?"Có thể nhận hôm nay":"Chưa đến ngày nhận",128,82,153);
    qSmall((state!=0?"1 / 1":"0 / 1")+" ("+attendance.displayCount()+"/7 ngày)",128,89,143);qMark(attendanceBadge(day),286,80);
    attendanceReward(127,108,QuestGifts.icon(0,level),0,"Hòm xu","500-1000");attendanceReward(219,108,QuestGifts.icon(2+grade,level),2+grade,"Hòm đá Lv"+(grade+1),"5-15 viên");
    if(day==7){attendanceReward(127,129,0,10,"Tài lộc","x1");attendanceReward(219,129,0,9,"Thẻ VIP1","+100 EXP");}
   }else if(count>0&&!loading){
    QuestBook.Row r=rows[selected];int who=relatedNpc();
    for(int i=0;i<titleLines.length&&i<2;i++)qSmall(titleLines[i],128,39+i*8,143);qSmall(GuideData.ROLES[who],128,55,143);avatar(who,22,287,39);
    for(int i=0;i<detail.length&&i<3;i++)qSmall(detail[i]+(i==2&&detail.length>3?"...":""),128,65+i*8,152);
    qSmall(r.progress+" / "+r.target+(r.category==3?"  Cấp "+(r.tier+1):"")+(r.claimed?"  Đã nhận":r.ready()?"  Hoàn thành":""),128,89,153);qMark(badge(r),286,80);
    if(rewardCount>4)qSmall("9: "+(rewardPage+1)+"/"+((rewardCount+3)/4),269,99,41);
    for(int i=0;i<4&&rewardPage*4+i<rewardCount;i++){int id=rewardIds[rewardPage*4+i],x=127+(i%2)*92,y=108+(i/2)*21;c.clip(x,y,88,21);rewardCell(id,id<0?1:r.reward[id],x,y);c.all();}
    if(rewardCount==0)qSmall("Không có vật phẩm",130,115,170);
   }else qSmall(loading?"Đang tải...":"Chưa có nhiệm vụ",128,68,177);
   qClaim();
  }finally{c.all();c.wideLayout.direct=old;}
 }
 void drawBoard(){
  c.img(npcButton,248,4);c.pcCenter(c.shortcutLabel("NPC (M)"),269,8);
  c.img(modeSkin,9,26);c.pcText(scope==1?"Online":"Offline",31,30);c.pcCenter("Nhiệm vụ theo chế độ chơi",184,30);drawTree();
  if(attendanceMode){drawAttendancePanel();}
  else if(count>0&&!loading){QuestBook.Row r=rows[selected];int who=relatedNpc();
   c.rect(125,50,187,38,0x8e6632);String[] title=titleLines;for(int i=0;i<title.length&&i<2;i++)c.pcText(c.pcShort(title[i]+(i==1&&title.length>2?"...":""),143),128,52+i*11);c.pcText(c.pcShort(GuideData.ROLES[who],143),128,77);avatar(who,32,278,53);
   for(int i=0;i<detail.length&&i<3;i++)c.pcText(c.pcShort(detail[i]+(i==2&&detail.length>3?"...":""),i==2&&badge(r)>=0?130:177),128,90+i*10);
   c.pcText(c.pcShort(r.progress+" / "+r.target+(r.category==3?"  Cấp "+(r.tier+1):"")+(r.claimed?"  Đã nhận":r.ready()?"  Hoàn thành":""),130),128,127);
   int status=badge(r);if(status>=0)drawBadge(status,260,112,49,25);
   c.rect(125,140,187,13,0x8e6632);c.pcText("Phần thưởng",128,141);if(rewardCount>4)c.pcText("9: "+(rewardPage+1)+"/"+((rewardCount+3)/4),270,141);
   for(int i=0;i<4&&rewardPage*4+i<rewardCount;i++){int id=rewardIds[rewardPage*4+i];rewardCell(id,id<0?1:r.reward[id],127+(i%2)*92,153+(i/2)*23);}
   if(rewardCount==0)c.pcText("Không có vật phẩm",130,161);
   c.part(claimSkin,(claimEnabled()?1:0)*CLAIM_W,0,CLAIM_W,CLAIM_H,CLAIM_X,CLAIM_Y,false);
  }else {c.pcText(loading?"Đang tải...":"Chưa có nhiệm vụ",128,90);c.part(claimSkin,0,0,CLAIM_W,CLAIM_H,CLAIM_X,CLAIM_Y,false);}
  c.pcText(c.pcShort(error.length()>0?error:attendanceMode?"Lên/xuống hoặc chạm dòng biên để cuộn":scope==1&&c.net.roomId!=0?"C: về phòng • Nhận quà tại sảnh":category==3?"Giới hạn: "+cycleClaims+"/"+cycleCap:"",301),9,228);
 }

}

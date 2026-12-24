import java.io.*;import javax.microedition.lcdui.Image;
/** Original ranking stage + room cards, four nearby-score opponents per page. */
final class ArenaScreen {
 static final int PROFILE_DETAILS=0xA4;
 static final class Entry{
  String id="",name="";int points,xp,sex,skin,mask,weapon,vip,wing=-1,pet=-1,auxiliary=-1,wins=-1,hidden;
  boolean custom,detailsKnown;int[] look=new int[6],ranks=new int[ForgeRules.SLOTS];
  final int[] jewels={-1,-1,-1,-1,-1},jewelRanks=new int[5];
  Image portrait,level,weaponIcon,petIcon;
 }
 final PhoneCanvas c;final ArenaLocal local=new ArenaLocal();final Entry[] entries=new Entry[5];
 boolean opened,battleActive;Entry profileEntry;OfflineRankStats offlineStats;String challengeTarget="";int page,pages=1,selected,count,points,remaining=5,rank=1;long refreshed;String requestKey="";Image frame,stage,card,previous,next,close;
 ArenaScreen(PhoneCanvas c){this.c=c;for(int i=0;i<5;i++)entries[i]=new Entry();}
 void open(){closeProfile();opened=true;selected=page=0;requestKey="";refreshed=0;refresh();}
 void refresh(){if(c.onlineAccount()){if(!c.net.arenaCap){c.message("Cập nhật backend và SQL Lôi đài trước.");return;}if(c.net.busy||c.net.pending.length()>0)return;c.net.request("arenaboard");}else offlineBoard();}
 void offlineBoard(){offlineStats=new OfflineRankStats();long now=System.currentTimeMillis();local.drift(now);points=local.points[0];remaining=5-local.used;rank=1;int leader=0;for(int i=1;i<local.points.length;i++){if(local.points[i]>points)rank++;if(local.points[i]>local.points[leader])leader=i;}entries[0]=offlineEntry(leader);int[] order=new int[BotRoster.COUNT];for(int i=0;i<order.length;i++)order[i]=i;for(int i=0;i<order.length;i++)for(int j=i+1;j<order.length;j++)if(Math.abs(local.points[order[j]+1]-points)<Math.abs(local.points[order[i]+1]-points)){int n=order[i];order[i]=order[j];order[j]=n;}pages=(order.length+3)/4;page=(page+pages)%pages;count=Math.min(4,order.length-page*4);for(int i=0;i<count;i++)entries[i+1]=offlineEntry(order[page*4+i]+1);refreshed=now;}
 Entry offlineEntry(int id){
  Entry e=new Entry();e.points=local.points[id];e.detailsKnown=true;
  if(id==0){
   e.name=c.playerName;e.xp=c.experience;e.sex=c.gender;e.skin=c.skin;e.mask=c.wornMask;e.weapon=c.equipped;e.custom=c.customLook;
   e.vip=c.vip.exp();e.wing=c.vip.wing();e.hidden=c.hiddenAccessories;e.wins=c.wins;
   System.arraycopy(c.look,0,e.look,0,6);System.arraycopy(c.economy.ranks(),0,e.ranks,0,e.ranks.length);
   JewelryState jewelry=c.jewels.state();for(int i=0;i<5;i++){int instance=jewelry.gear[i];e.jewels[i]=jewelry.catalog(instance);if(e.jewels[i]>=0)e.jewelRanks[i]=jewelry.rank[instance];}
   PetState pet=c.pets.state();e.pet=pet.active;e.auxiliary=pet.auxiliary;
  }else{
   int bot=id-1;e.id="bot:"+bot;e.name=BotRoster.NAMES[bot];e.xp=Progression.matchedBotExperience(bot,c.experience);
   e.sex=BotRoster.SEX[bot];e.skin=BotRoster.SKIN[bot];e.weapon=BotRoster.WEAPON[bot];e.mask=BotRoster.mask(bot);e.custom=BotRoster.custom(bot);e.look=BotRoster.look(bot);
   int rank=Progression.botForgeRank(e.xp);for(int i=0;i<e.ranks.length;i++)e.ranks[i]=rank;
   e.wins=offlineStats==null?0:offlineStats.wins[id];if(bot%3==0&&Progression.level(e.xp)>=25)e.pet=bot%4;
  }
  return e;
 }
 void write(String op,DataOutputStream out)throws IOException{
  if(op.equals("arenaboard"))out.writeByte(page);else{out.writeUTF(challengeTarget);out.writeUTF(requestKey);}
 }
 Entry readEntry(DataInputStream in)throws IOException{
  Entry e=new Entry();e.id=in.readUTF();e.name=in.readUTF();e.points=in.readInt();e.xp=in.readInt();e.sex=in.readUnsignedByte();e.skin=in.readUnsignedByte();e.custom=in.readBoolean();e.mask=in.readUnsignedByte();e.weapon=in.readUnsignedByte();for(int i=0;i<6;i++)e.look[i]=in.readUnsignedByte();e.vip=in.readInt();e.wing=in.readByte();e.pet=in.readByte();
  if(e.sex>1||!WeaponCatalog.valid(e.weapon)||e.points<0||e.points>1000000||e.pet< -1||e.pet>=PetPcCatalog.COUNT)throw new IOException("Arena profile");return e;
 }
 void readDetails(Entry e,DataInputStream in)throws IOException{
  e.hidden=in.readUnsignedByte()&3;e.wins=in.readInt();if(e.wins<0)throw new IOException("Arena wins");
  for(int i=0;i<e.ranks.length;i++){e.ranks[i]=in.readUnsignedByte();if(e.ranks[i]>15)throw new IOException("Arena rank");}
  for(int i=0;i<5;i++){int item=in.readShort(),rank=in.readUnsignedByte();if(item< -1||item>=JewelryCatalog.COUNT||rank>15||item>=0&&JewelryCatalog.CAT[item]!=JewelryState.category(i))throw new IOException("Arena jewelry");e.jewels[i]=item;e.jewelRanks[i]=rank;}
  e.auxiliary=in.readByte();if(e.auxiliary>=0&&!AngelRules.stock(e.auxiliary))throw new IOException("Arena auxiliary");e.detailsKnown=true;
 }
 void read(DataInputStream in)throws IOException{
  points=in.readInt();remaining=in.readUnsignedByte();rank=in.readInt();page=in.readUnsignedByte();pages=in.readUnsignedByte();entries[0]=readEntry(in);count=in.readUnsignedByte();if(count>4||remaining>5||pages<1)throw new IOException("Arena board");for(int i=0;i<count;i++)entries[i+1]=readEntry(in);
  if(in.available()>0&&in.readUnsignedByte()==PROFILE_DETAILS){if(in.readUnsignedByte()!=count+1)throw new IOException("Arena profile count");for(int i=0;i<=count;i++)readDetails(entries[i],in);}
  selected=Math.min(selected,Math.max(0,count-1));refreshed=System.currentTimeMillis();
 }
 void openProfile(){
  if(count==0||selected<0||selected>=count)return;
  profileEntry=entries[selected+1];requestKey="";challengeTarget="";
  c.net.social.openArenaProfile(profileEntry);
 }
 void closeProfile(){if(profileEntry!=null){profileEntry=null;c.net.social.closeArenaProfile();} }
 void startedOnline(){closeProfile();opened=false;requestKey=challengeTarget="";}
 int[] slot(int i){boolean wide=c.wideLayout!=null;return new int[]{(wide?124:114)+(i%2)*(wide?96:98),(wide?40:49)+(i/2)*(wide?60:79),wide?91:94,wide?56:76};}
 void load(){boolean wide=c.wideLayout!=null;if(frame==null){frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),308,wide?174:232,c.s);stage=NativeUi.fit(c.combatRoomArt("rankpc-stage"+(wide?"-wide":"")),98*c.s,(wide?111:164)*c.s,3*c.s);int[] b=slot(0);card=NativeUi.fit(c.combatRoomArt("kit-team-card"),b[2]*c.s,b[3]*c.s,3*c.s);previous=NativeUi.fit(c.combatRoomArt("bagpc-prev"),20*c.s,15*c.s,2*c.s);next=NativeUi.fit(c.combatRoomArt("bagpc-next"),20*c.s,15*c.s,2*c.s);close=NativeUi.fit(c.combatRoomArt("bag715-close"),16*c.s,16*c.s,2*c.s);}}
 void person(Entry e,int x,int y,int width,int height){if(e.portrait==null)try{e.portrait=c.equipmentPreview(e.sex,e.skin,e.custom,e.look,AppearanceVisibility.visualMask(e.mask,e.hidden),width,height);}catch(Exception ignored){}c.img(e.portrait,x+(width-(e.portrait==null?width:e.portrait.getWidth()/c.s))/2,y);}
 void draw(){if(profileEntry!=null){c.net.social.drawInfo();return;}boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;try{load();c.all();c.img(frame,6,wide?3:4);HeaderArt.panel(c,HeaderArt.PANEL_ARENA,16,wide?13:16);c.img(close,289,wide?7:9);c.pcText("Còn "+remaining+"/5 lượt | Điểm "+points,16,wide?29:31);c.img(stage,10,wide?45:49);Entry top=entries[0];c.pcCenter("Hạng 1",59,wide?49:54);person(top,wide?31:23,wide?65:78,wide?56:72,wide?70:90);c.pcCenter(c.pcShort(top.name,90),59,wide?131:185);c.pcCenter("Điểm "+top.points,59,wide?143:199);for(int i=0;i<4;i++){int[] b=slot(i);c.img(card,b[0],b[1]);if(i>=count)continue;Entry e=entries[i+1];c.pcCenter(c.pcShort(e.name,b[2]-6),b[0]+b[2]/2,b[1]+3);if(e.level==null)e.level=NativeUi.fit(c.levelIcon(e.xp),13*c.s,13*c.s,0);c.img(e.level,b[0]+3,b[1]+15);person(e,b[0]+(wide?25:28),b[1]+15,wide?40:38,wide?32:47);c.pcCenter("Điểm "+e.points,b[0]+b[2]/2,b[1]+b[3]-12);if(i==selected)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}int footer=wide?158:216;c.img(previous,20,footer);c.img(next,79,footer);c.pcCenter((page+1)+"/"+pages,59,footer+3);c.pcCenter("Hạng của bạn: "+rank,210,footer+3);}finally{if(wide)c.wideLayout.direct=old;}}
 void turnPage(int direction){closeProfile();page=(page+direction+pages)%pages;selected=0;requestKey="";refresh();}
 void challenge(){if(profileEntry==null||c.requireWeapon())return;if(count==0||remaining<1){c.message("Hôm nay đã hết lượt hoặc chưa có đối thủ.");return;}if(c.onlineAccount()){if(c.net.busy||c.net.pending.length()>0)return;if(requestKey.length()==0)requestKey=c.nextEconomyKey();challengeTarget=profileEntry.id;c.net.request("arenastart");return;}int bot=Integer.parseInt(profileEntry.id.substring(4));if(!local.start(bot,System.currentTimeMillis())){c.message("Không thể lưu lượt khiêu chiến.");return;}closeProfile();opened=false;battleActive=true;c.offlineLobby.opened=c.offlineLobby.waiting=c.offlineLobby.chat=false;c.offlineLobby.match=true;c.offlineLobby.kind=0;c.offlineLobby.battleCount=2;for(int i=0;i<6;i++)c.offlineLobby.bots[i]=-1;c.offlineLobby.bots[1]=bot;c.training=c.twoPlayers=false;c.allyMode=0;c.chosenAllyBot=-1;c.randomMap=true;c.loadingRequested=c.resetPending=true;}
 void finishOffline(){if(!battleActive)return;battleActive=false;if(!c.offlineGod&&c.game.winner!=2)local.finish(c.game.winner==0,System.currentTimeMillis());else{local.pending=-1;local.save();}c.message("Điểm Lôi đài: "+local.points[0]);}
 void key(int key,int dir,boolean ok){
  if(profileEntry!=null){
   if(key==-7||key=='b'||key=='B'||key=='0'){closeProfile();return;}
   OnlineSocial social=c.net.social;
   if(ok||key==-6){if(social.infoFocus==OnlineSocial.ARENA_CHALLENGE)challenge();else social.infoToggle();return;}
   if(dir!=0){if(social.infoFocus==OnlineSocial.ARENA_CHALLENGE){social.infoFocus=social.firstInfoSlot();if(social.infoFocus<0)social.infoFocus=OnlineSocial.ARENA_CHALLENGE;}else{int from=social.infoFocus;social.infoMove(dir);if(dir==4&&social.infoFocus==from){social.infoFocus=OnlineSocial.ARENA_CHALLENGE;social.itemInfo=false;}}}
   return;
  }
  if(key==-7||key=='b'||key=='B'){opened=false;return;}
  if(key=='1'){turnPage(-1);return;}if(key=='3'){turnPage(1);return;}
  if(dir==1)selected=Math.max(0,selected-1);if(dir==2)selected=Math.min(Math.max(0,count-1),selected+1);if(dir==4)selected=Math.max(0,selected-2);if(dir==8)selected=Math.min(Math.max(0,count-1),selected+2);if(dir!=0)requestKey="";if(ok)openProfile();
 }
 void pointer(int x,int y){
  if(profileEntry!=null){
   OnlineSocial social=c.net.social;
   if(BagScreen.contains(new FriendProfileLayout(social.profileWide()).close(),x,y)){closeProfile();return;}
   if(BagScreen.contains(social.arenaChallengeBox(),x,y)){challenge();return;}
   social.arenaSlotPointer(x,y);return;
  }
  if(x>=289&&y<30){opened=false;return;}int footer=c.wideLayout!=null?158:216;if(y>=footer&&y<footer+18){if(x>=20&&x<40)turnPage(-1);else if(x>=79&&x<99)turnPage(1);return;}for(int i=0;i<count;i++)if(BagScreen.contains(slot(i),x,y)){selected=i;openProfile();return;}
 }
}

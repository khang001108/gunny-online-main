import java.io.*;
/** Account-bound pet operations. Online never imports the Offline RMS record. */
final class PetAccount {
 final PhoneCanvas c;final PetState online=new PetState();boolean loaded;String token="",key="",op="";
 int pet,item,count;boolean confirming;
 PetAccount(PhoneCanvas canvas){c=canvas;}
 void resetAccount(){if(!token.equals(c.net.token)){token=c.net.token;loaded=false;key="";op="";online.copy(new PetState());}}
 void refresh(){resetAccount();if(!c.onlineAccount()||loaded||c.net.busy||c.net.pending.length()>0)return;c.net.request("petstock");}
 boolean ready(){if(!c.onlineAccount())return c.bag.pet.local.load();resetAccount();return loaded;}
 PetState state(){if(!c.onlineAccount())c.bag.pet.local.load();else resetAccount();return c.onlineAccount()?online:c.bag.pet.local;}
 final javax.microedition.lcdui.Image[] battleIcons=new javax.microedition.lcdui.Image[PetUiSkillIcons.PIC.length],disabledIcons=new javax.microedition.lcdui.Image[PetUiSkillIcons.PIC.length];
 javax.microedition.lcdui.Image manaBar;
 int iconScale;
 int[] skillBox(int position){return new int[]{268,50+position*26,24,24};}
 int activeSlot(PetCombat.Data p,int position){for(int slot=0;slot<4;slot++)if(PetPcCatalog.active(p.skills[slot])&&position--==0)return slot;return -1;}
 boolean usable(PetCombat.Data p,int slot){return c.isLocalTurn()&&!c.freeCamera&&PetCombat.blocked(c.game,slot)==null;}

 void releaseHud(){for(int i=0;i<battleIcons.length;i++)battleIcons[i]=disabledIcons[i]=null;iconScale=0;manaBar=null;}
 javax.microedition.lcdui.Image skillIcon(int skill,boolean disabled){
  if(iconScale!=c.s){releaseHud();iconScale=c.s;}int index=PetUiSkillIcons.index(skill);if(index<0)return null;
  if(battleIcons[index]==null){javax.microedition.lcdui.Image raw=c.combatRoomArt("petui-skill-"+PetUiSkillIcons.PIC[index]);if(raw!=null)battleIcons[index]=NativeUi.fit(raw,20*c.s,20*c.s,0);}
  if(!disabled)return battleIcons[index];
  if(disabledIcons[index]==null&&battleIcons[index]!=null){int side=20*c.s;int[] pixels=new int[side*side];battleIcons[index].getRGB(pixels,0,side,0,0,side,side);for(int i=0;i<pixels.length;i++){int p=pixels[i],v=(((p>>16)&255)*30+((p>>8)&255)*59+(p&255)*11)/100;pixels[i]=(p&0xff000000)|(v<<16)|(v<<8)|v;}disabledIcons[index]=javax.microedition.lcdui.Image.createRGBImage(pixels,side,side,true);}
  return disabledIcons[index];
 }
 void drawHud(){
  c.loadout.auxiliaryHud();
  int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount||!c.battleControlsVisible())return;PetCombat.Data p=c.game.units[actor].pet;if(p==null||p.species<0)return;
  boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;int oy=c.oy;if(wide){c.wideLayout.direct=true;}
  try{for(int position=0;position<4;position++){int slot=activeSlot(p,position);if(slot<0)break;int[] b=skillBox(position);c.img(c.hudPropSlot,b[0],b[1]);c.img(skillIcon(p.skills[slot],!usable(p,slot)),b[0]+2,b[1]+2);if(p.cooldown[slot]>0)c.text(""+p.cooldown[slot],b[0]+2,b[1]+2);else if(c.presentation.showKeyHints)c.text(""+"ASDF".charAt(position),b[0]+2,b[1]+7);}int y=wide?140:200;
   if(manaBar==null)manaBar=c.combatRoomArt("pet-mana-bar");
   int mana=Battle.clamp(p.mp,0,100);
   if(manaBar!=null){
    c.part(manaBar,0,0,87,11,182,y,false);
    int filled=(60*mana+50)/100;
    if(filled>0)c.part(manaBar,114,0,filled,11,209,y,false);
   }
   c.center(mana+"/100",239,y);}
  finally{c.oy=oy;if(wide)c.wideLayout.direct=old;}
 }
 boolean battlePointer(int x,int y){if(c.loadout.auxiliaryPointer(x,y))return true;int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount||!c.battleControlsVisible())return false;PetCombat.Data p=c.game.units[actor].pet;if(p==null)return false;for(int pos=0;pos<4;pos++){int slot=activeSlot(p,pos);if(slot<0)break;if(BagScreen.contains(skillBox(pos),x,y)){battleSkill(slot);return true;}}return false;}
 boolean skillKeys;int skillKeyTurn=-1;
 void keyboardSkills(){skillKeys=true;skillKeyTurn=c.game.turn;c.message("Pet: 1–4 chọn kỹ năng chủ động; B để hủy.");}
 boolean battleKey(int key){if(key=='g'||key=='G'){c.loadout.use(3);return true;}int direct="asdf".indexOf((char)(key>='A'&&key<='Z'?key+32:key));if(direct>=0){int actor=c.playerActor();if(actor>=0&&actor<c.game.unitCount&&c.game.units[actor].pet!=null){int picked=activeSlot(c.game.units[actor].pet,direct);if(picked>=0){skillKeys=false;battleSkill(picked);return true;}}}if(!skillKeys)return false;if(skillKeyTurn!=c.game.turn){skillKeys=false;return false;}if(key=='b'||key=='B'||key==-7||key==27){skillKeys=false;return true;}if(key>='1'&&key<='4'){skillKeys=false;int actor=c.playerActor();if(actor>=0&&actor<c.game.unitCount){PetCombat.Data p=c.game.units[actor].pet;if(p!=null){int slot=activeSlot(p,key-'1');if(slot>=0)battleSkill(slot);}}return true;}return false;}
 void battleMenu(){
  int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount)return;PetCombat.Data p=c.game.units[actor].pet;
  if(p==null||p.species<0){c.message("Chưa triệu hồi Pet hoặc độ vui vẻ dưới 50%.");return;}
  String[] choices=new String[4];for(int i=0;i<4;i++){int idx=PetPcCatalog.index(p.skills[i]);choices[i]=idx<0?"Ô trống":PetPcCatalog.SKILL_NAME[idx]+(!PetPcCatalog.active(p.skills[i])?" (bị động)":" MP"+PetPcCatalog.MP[idx]+" CD"+p.cooldown[i]);}
  c.popup.open("Pet • MP "+p.mp+"/100","Chọn kỹ năng chủ động; bị động tự có hiệu lực khi gắn. B để đóng.",choices,96);
 }
 void battleSkill(int slot){if(c.mode!=1||!c.isLocalTurn())return;if(c.onlineBattle())c.net.command(9,slot);else {String reason=PetCombat.blocked(c.game,slot);if(reason!=null)c.message(reason);else if(!PetCombat.use(c.game,slot))c.message("Điều kiện kỹ năng chưa đạt: kiểm tra mục tiêu, PvP hoặc trạng thái pet.");}}
 void starFeedback(PetState state,int species){c.message(state.stars[species]>=4?"Pet đã lên 4 sao!":"Pet "+state.stars[species]+" sao: "+state.starExp[species]+"/"+state.starCap(species)+" điểm");}
 void rejected(String operation,boolean confirmed){if(operation.equals("petdo")){c.bag.pet.cancelMove();if(confirmed)key="";}}
 void submit(String command,int species,int goods,int quantity){
  try{
   if(!c.onlineAccount()){c.bag.pet.local.transact(c,command,species,goods,quantity);if(command.equals("fragmentexchange"))exchangeNotice(quantity);if(command.equals("gear"))c.bag.pet.finishMove();if(command.equals("star"))starFeedback(c.bag.pet.local,species);return;}
   if((command.equals("adopt")||command.equals("fragmentbuy")||command.equals("aux")||command.equals("fragmentexchange")||command.equals("fragmentgrant"))&&!c.net.petInventoryCap)throw new IllegalArgumentException("Cập nhật backend và SQL cho mảnh pet/VK phụ.");
   resetAccount();if(!loaded){refresh();throw new IllegalArgumentException("Chờ tải thú cưng từ tài khoản.");}
   if(key.length()>0&&(!op.equals(command)||pet!=species||item!=goods||count!=quantity))throw new IllegalArgumentException("Hãy thử lại giao dịch Pet đang chờ xác nhận.");
   if(c.net.busy||c.net.pending.length()>0){c.bag.pet.cancelMove();return;}
   op=command;pet=species;item=goods;count=quantity;if(key.length()==0)key=c.nextEconomyKey();c.net.request("petdo");
  }catch(IllegalArgumentException e){c.bag.pet.cancelMove();c.popup.notice("Thú cưng",e.getMessage());}
 }
 void exchangeNotice(int quantity){c.popup.notice("Đổi thành công","Đã nhận "+(quantity*800)+" xu thường");c.popup.itemPortrait=c.combatRoomArt("wallet-coin");}
 void write(String operation,DataOutputStream out)throws IOException{if(operation.equals("petdo")){out.writeUTF(op);out.writeByte(pet);out.writeByte(item);out.writeShort(count);out.writeUTF(key);}}
 void read(String operation,DataInputStream in)throws IOException{
  PetState next=new PetState();next.read(in);int money=in.readInt();if(money<0||money>999999)throw new IOException("Pet wallet");if(operation.equals("petdo")&&op.equals("fragmentexchange")){int coins=in.readInt();if(coins<0||coins>999999)throw new IOException("Pet coins");c.coins=coins;}online.copy(next);c.shoppingMoney=money;loaded=true;token=c.net.token;
  if(operation.equals("petdo")){c.bag.list();key="";if(op.equals("gear"))c.bag.pet.finishMove();if(op.equals("star"))starFeedback(online,pet);if(op.equals("fragmentexchange"))exchangeNotice(count);if(op.equals("fragmentgrant"))c.message("Đã thêm "+count+" mảnh "+PetPcCatalog.NAMES[pet]);}
 }
}

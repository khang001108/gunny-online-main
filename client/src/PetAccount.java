import java.io.*;
/** Account-bound pet operations. Online never imports the Offline RMS record. */
final class PetAccount {
 final PhoneCanvas c;final PetState online=new PetState();boolean loaded;String token="",key="",op="";
 int pet,item,count;boolean confirming;
 PetAccount(PhoneCanvas canvas){c=canvas;}
 void resetAccount(){if(!token.equals(c.net.token)){token=c.net.token;loaded=false;key="";op="";online.copy(new PetState());}}
 void refresh(){resetAccount();if(!c.onlineAccount()||loaded||c.net.busy||c.net.pending.length()>0)return;c.net.request("petstock");}
 boolean ready(){if(!c.onlineAccount())return c.bag.pet.local.load();resetAccount();return loaded;}
 PetState state(){return c.onlineAccount()?online:c.bag.pet.local;}
 void drawHud(){int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount)return;PetCombat.Data p=c.game.units[actor].pet;if(p==null||p.species<0)return;c.img(c.home.petIcon(0,false),3,78);c.pcText("K "+p.mp+"MP",45,80);}
 void battleMenu(){
  int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount)return;PetCombat.Data p=c.game.units[actor].pet;
  if(p==null||p.species<0){c.message("Chưa triệu hồi Pet hoặc độ vui vẻ dưới 50%.");return;}
  String[] choices=new String[4];for(int i=0;i<4;i++){int idx=PetPcCatalog.index(p.skills[i]);choices[i]=idx<0?"Ô trống":PetPcCatalog.SKILL_NAME[idx]+(!PetPcCatalog.active(p.skills[i])?" (bị động)":" MP"+PetPcCatalog.MP[idx]+" CD"+p.cooldown[i]);}
  c.popup.open("Pet • MP "+p.mp+"/100","Chọn kỹ năng chủ động; bị động tự có hiệu lực khi gắn. B để đóng.",choices,96);
 }
 void battleSkill(int slot){if(c.mode!=1||!c.isLocalTurn())return;if(c.onlineBattle())c.net.command(9,slot);else if(!PetCombat.use(c.game,slot))c.message("Chưa đủ MP, đang hồi kỹ năng hoặc bị khóa thao tác.");}
 void rejected(String operation,boolean confirmed){if(operation.equals("petdo")&&confirmed)key="";}
 void submit(String command,int species,int goods,int quantity){
  try{
   if(!c.onlineAccount()){c.bag.pet.local.transact(c,command,species,goods,quantity);c.message("Đã lưu thú cưng");return;}
   resetAccount();if(!loaded){refresh();throw new IllegalArgumentException("Chờ tải thú cưng từ tài khoản.");}
   if(key.length()>0&&(!op.equals(command)||pet!=species||item!=goods||count!=quantity))throw new IllegalArgumentException("Hãy thử lại giao dịch Pet đang chờ xác nhận.");
   if(c.net.busy||c.net.pending.length()>0)return;
   op=command;pet=species;item=goods;count=quantity;if(key.length()==0)key=c.nextEconomyKey();c.net.request("petdo");
  }catch(IllegalArgumentException e){c.popup.notice("Thú cưng",e.getMessage());}
 }
 void write(String operation,DataOutputStream out)throws IOException{if(operation.equals("petdo")){out.writeUTF(op);out.writeByte(pet);out.writeByte(item);out.writeShort(count);out.writeUTF(key);}}
 void read(String operation,DataInputStream in)throws IOException{
  PetState next=new PetState();next.read(in);int money=in.readInt();if(money<0||money>999999)throw new IOException("Pet wallet");online.copy(next);c.shoppingMoney=money;loaded=true;token=c.net.token;
  if(operation.equals("petdo")){key="";c.message("Đã lưu thú cưng Online");}
 }
}

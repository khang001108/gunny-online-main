import nativegunny.Host;
/** Full original client login/room/gameplay/logout through a loopback fixture. */
final class NativeOnlineCheck implements Runnable {
 final PhoneCanvas c;final OnlineClient n;final String role,endpoint;final String localName;final int localCoins;
 interface Condition {boolean ready();}
 NativeOnlineCheck(PhoneCanvas canvas,String address,String who){c=canvas;n=c.net;role=who;endpoint=address;localName=c.playerName;localCoins=c.coins;}
 static void start(PhoneCanvas c,String endpoint,String role){
  if(!endpoint.startsWith("socket://127.0.0.1:"))throw new IllegalArgumentException("Online fixture must be loopback-only");
  NativeGame.dispatch(6,0,0,0);NativeGame.dispatch(6,1,0,0);c.playerName="Offline "+role;c.saveProfile();new Thread(new NativeOnlineCheck(c,endpoint,role)).start();
 }
 void await(Condition condition,String label)throws Exception{long until=System.currentTimeMillis()+45000;while(!condition.ready()){if(!n.alive||System.currentTimeMillis()>until)throw new Exception(label+" timeout: "+n.status+" stage="+n.networkStage+" op="+n.operation);Thread.sleep(25);}System.out.println("NATIVE_ONLINE_PASS "+role+" "+label);}
 void idle(String label)throws Exception{await(new Condition(){public boolean ready(){synchronized(n){return !n.busy&&n.pending.length()==0;}}},label);}
 void require(boolean ok,String label)throws Exception{if(!ok)throw new Exception(label);System.out.println("NATIVE_ONLINE_PASS "+role+" "+label);}
 void quests()throws Exception{synchronized(c){c.quests.scope=1;c.quests.category=0;c.quests.page=0;if(!c.quests.request("quests",0))throw new Exception("Quest request refused");}idle("quests idle");await(new Condition(){public boolean ready(){return c.quests.onlineLoaded&&!c.quests.loading;}},"quests loaded");}
 void equip(final int item)throws Exception{n.equipKind=0;n.equipItem=item;n.request("equip");idle("equip idle");require(((c.wornMask&1)!=0)==(item>=0),item<0?"unequip grenade":"equip grenade");}
 public void run(){
  try{
   synchronized(c){c.entry.connect();n.endpoint=endpoint;n.addressField.setString(endpoint);n.emailField.setString("native-"+role+"@test.invalid");n.passwordField.setString("native-test-123");n.commandAction(n.submit,n.form);}
   await(new Condition(){public boolean ready(){return n.logged;}},"login");idle("login idle");
   quests();require(c.owned==0&&!c.inventory.owns(0,0),"fresh account remains bare after quests");
   c.shop.sentCart[0]=1;n.request("checkout");idle("free purchase idle");
   require(c.owned==1&&c.inventory.owns(0,0)&&c.shoppingMoney==0&&c.wornMask==0,"free grenade purchased without auto equip");
   equip(0);quests();require(c.owned==1,"purchased ownership survives quests");equip(-1);equip(0);
   if(role.equals("host")){
    synchronized(c){n.createRoom(false);}
    await(new Condition(){public boolean ready(){return n.roomId>0;}},"create room");
    await(new Condition(){public boolean ready(){return n.present[1]&&(n.readyMask&2)!=0;}},"guest ready");idle("room idle");n.request("start");
   }else{
    long until=System.currentTimeMillis()+45000;
    while(n.roomCount==0&&System.currentTimeMillis()<until){n.request("rooms");Thread.sleep(250);idle("rooms idle");}
    if(n.roomCount==0)throw new Exception("No host room");
    n.joinId=n.roomIds[0];n.joinTeam=1;n.joinSecret="";n.request("join");await(new Condition(){public boolean ready(){return n.roomId>0;}},"join room");idle("join idle");n.readyDraft=true;n.request("ready");
   }
   await(new Condition(){public boolean ready(){return n.inBattle&&n.phase==1;}},"battle loaded");
   long until=System.currentTimeMillis()+30000;boolean fired=false,seen=false;
   while(System.currentTimeMillis()<until){synchronized(c){if(!fired&&n.localTurn()){n.command(1,0);n.command(2,-(1+55*128+50));fired=true;}if(c.game.ballCount>0||c.game.blastCount>0||c.game.shotSerial>0){seen=true;break;}}System.gc();Thread.sleep(40);}
   if(!seen)throw new Exception("No authoritative projectile seen");System.out.println("NATIVE_ONLINE_PASS "+role+" projectile");Thread.sleep(1000);idle("battle idle");n.request("leave");await(new Condition(){public boolean ready(){return n.roomId==0;}},"leave room");idle("leave idle");
   synchronized(c){c.entry.enterOffline();}
   await(new Condition(){public boolean ready(){return !n.logged&&c.entry.offline;}},"logout to offline");
   if(!localName.equals(c.playerName)||localCoins!=c.coins)throw new Exception("Offline profile changed by online session");
   System.out.println("NATIVE_ONLINE_PASS "+role+" offline profile preserved");Host.command(85,0,0,0,0,0,0,0,0,null);
  }catch(Throwable e){System.out.println("NATIVE_ONLINE_FAILURE "+role+" "+e);Host.command(85,1,0,0,0,0,0,0,0,null);}
 }
}

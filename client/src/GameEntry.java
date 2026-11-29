import javax.microedition.lcdui.Displayable;
/** Offline is the default entry; O in the hall is the explicit network switch. */
final class GameEntry {
 static final int CHOOSE=71; // retained for old popup dispatch
 final PhoneCanvas c;boolean offline,logoutToOffline;
 GameEntry(PhoneCanvas canvas){c=canvas;}
 void start(){if(!c.net.logged)enterOffline();}
 void showChoice(){if(!c.net.logged)enterOffline();}
 void choose(int choice){if(choice==0)enterOffline();else connect();}
 void toggle(){
  OnlineClient n=c.net;
  if(c.mode!=0||c.quests.practice.active||c.offlineTest)return;
  if(n.homeAfterLogin||n.inBattle||n.roomId!=0||n.operation.equals("logout")||n.pending.equals("logout")||n.wake.waiting){c.message("Đang xử lý, chờ một chút.");return;}
  if(n.logged){c.popup.open("Chuyển Offline","Bạn muốn đăng xuất và trở về nhân vật Offline?",new String[]{"Hủy","Về Offline"},HomeScreen.CONFIRM_OFFLINE);return;}
  connect();
 }
 void connect(){
  OnlineClient n=c.net;
  if(n.logged||n.busy||n.pending.length()>0||n.wake.waiting){c.message("Đang kết nối, chờ một chút.");return;}
  // Save only the local profile, before starting the online session.
  if(c.hasProfile&&offline){c.saveProfile();c.saveSettings();c.saveExperience();c.inventory.save();c.economy.save();}
  c.popup.opened=false;c.popup.resumeOffline();n.startupTried=true;
  c.offlineLobby.close();c.offlineLobby.match=false;offline=false;c.game.combatObserver=null;c.offlineCombat=null;
  n.dungeonAfterLogin=n.dungeonBrowser=false;
  n.loginForm(false);
  // Auto login is an opt-in on pressing O, never on game startup.
  if(n.autoLogin&&n.remember&&n.email.trim().length()>0&&n.savedPassword.length()>=8)n.commandAction(n.submit,(Displayable)n.form);
 }
 void enterOffline(){
  OnlineClient n=c.net;
  if(n.logged){logoutToOffline=true;if(!n.request("logout"))logoutToOffline=false;return;}
  c.typing.cancel();if(n.offlineName!=null)n.restoreOffline();n.auth.releaseArt();n.form=null;
  c.quests.opened=false;c.quests.guide.close();c.quests.homeReady();offline=true;n.startupTried=true;
  c.presentation.settings=false;c.popup.opened=false;c.popup.resumeOffline();c.held=c.fireKey=0;
  if(!c.hasProfile){c.mode=7;c.createFocus=0;if(c.creation==null)c.loadCreation();}else c.openLobby();
 }
 void loggedOut(){logoutToOffline=false;enterOffline();}
}

import javax.microedition.lcdui.Displayable;
/** One explicit startup choice; only saved automatic login bypasses it. */
final class GameEntry {
 static final int CHOOSE=71;
 final PhoneCanvas c;boolean offline,logoutToOffline;
 GameEntry(PhoneCanvas canvas){c=canvas;}
 void start(){OnlineClient n=c.net;if(n.logged)return;if(n.autoLogin&&n.remember&&n.email.trim().length()>0&&n.savedPassword.length()>=8){choose(1);n.commandAction(n.submit,(Displayable)n.form);}else showChoice();}
 void showChoice(){if(c.net.logged)return;offline=false;c.net.startupTried=true;c.typing.cancel();c.quests.opened=false;c.quests.guide.close();c.presentation.settings=false;c.popup.resumeOffline();c.held=c.fireKey=0;c.mode=0;c.popup.open("Chọn chế độ","Bạn muốn chơi Offline hay Online?",new String[]{"Offline","Online"},CHOOSE);}
 void choose(int choice){c.popup.opened=false;c.popup.resumeOffline();c.net.startupTried=true;if(choice==0)enterOffline();else{offline=false;c.game.combatObserver=null;c.offlineCombat=null;c.net.loginForm(false);}}
 void enterOffline(){if(c.net.logged){logoutToOffline=true;if(!c.net.request("logout"))logoutToOffline=false;return;}c.typing.cancel();c.net.restoreOffline();c.net.auth.releaseArt();c.net.form=null;c.quests.opened=false;c.quests.guide.close();offline=true;c.net.startupTried=true;c.presentation.settings=false;c.popup.opened=false;c.popup.resumeOffline();if(!c.hasProfile){c.mode=7;c.createFocus=0;c.loadCreation();}else c.openLobby();}
 void loggedOut(){if(logoutToOffline){logoutToOffline=false;enterOffline();}else showChoice();}
}

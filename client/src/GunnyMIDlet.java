import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import javax.microedition.lcdui.List;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;

/** Installable MIDP 2.0 entry point for Nokia S40 and Symbian Java. */
public final class GunnyMIDlet extends MIDlet implements CommandListener {
    static final String FALLBACK_VERSION = GameRelease.VERSION;
    static final String FALLBACK_VENDOR = "Ronin-Lap";
    static final String FALLBACK_DESCRIPTION = "Gunny Java Online - Tac gia: Ronin-Lap";
    PhoneCanvas game;
    private List soundChoice;
    private boolean soundAccepted, soundEnabled;
    boolean lite(){return "asha302".equals(getAppProperty("Gunny-Device-Profile"));}


    String appVersion(){
        String value = getAppProperty("MIDlet-Version");
        return value != null && value.length() > 0 ? value : FALLBACK_VERSION;
    }

    String appVendor(){
        String value = getAppProperty("MIDlet-Vendor");
        return value != null && value.length() > 0 ? value : FALLBACK_VENDOR;
    }

    String appDescription(){
        String value = getAppProperty("MIDlet-Description");
        return value != null && value.length() > 0 ? value : FALLBACK_DESCRIPTION;
    }
    protected void startApp(){
        if(game==null&&!soundAccepted){
            if(soundChoice==null){
                soundChoice=new List("Bật âm thanh khi chơi?",List.IMPLICIT);
                soundChoice.append("Bật",null);soundChoice.append("Tắt",null);
                soundChoice.setSelectedIndex(lite()?1:0,true);
                soundChoice.setCommandListener(this);
            }
            Display.getDisplay(this).setCurrent(soundChoice);return;
        }
        openGame();
    }
    public void commandAction(Command command,Displayable display){
        if(display!=soundChoice||command!=List.SELECT_COMMAND)return;
        soundEnabled=soundChoice.getSelectedIndex()==0;
        soundAccepted=true;soundChoice=null;openGame();
    }
    private void openGame(){
        try{
            if(game==null){
                game=new PhoneCanvas(this);
                game.presentation.music=soundEnabled;
                if(lite()){game.presentation.effects=false;game.presentation.showFps=true;}
                game.presentation.save();
            }
            Display.getDisplay(this).setCurrent(game);game.start();game.net.startupLogin();
        }catch(Throwable ex){
            Alert alert=new Alert("Gunny Java","Không mở được game: "+ex.toString()+". Hãy dùng đúng bản cho màn hình máy.",null,AlertType.ERROR);
            alert.setTimeout(Alert.FOREVER);Display.getDisplay(this).setCurrent(alert);
        }
    }
    protected void pauseApp(){if(game!=null)game.suspend();}
    protected void destroyApp(boolean unconditional){if(game!=null)game.stop();}
    void quit(){destroyApp(true);notifyDestroyed();}
}

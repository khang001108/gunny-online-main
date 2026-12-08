import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;

/** Installable MIDP 2.0 entry point for Nokia S40 and Symbian Java. */
public final class GunnyMIDlet extends MIDlet {
    static final String FALLBACK_VERSION = GameRelease.VERSION;
    static final String FALLBACK_VENDOR = "Ronin-Lap";
    static final String FALLBACK_DESCRIPTION = "Gunny Java Online - Tac gia: Ronin-Lap";
    PhoneCanvas game;
    boolean lite(){return false;} // Only E72/E6 profiles are supported.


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
        try{
            if(game==null){
                // Apply the durable reset before any RMS-backed game objects are created.
                OfflineReset.applyPending();
                game=new PhoneCanvas(this);
                game.presentation.askSound(lite());
            }
            Display.getDisplay(this).setCurrent(game);game.start();
        }catch(Throwable ex){
            if(game!=null){try{game.stop();}catch(Throwable ignored){}game=null;}
            System.gc();
            Alert alert=new Alert("Gunny Java",startupMessage(ex),null,AlertType.ERROR);
            alert.setTimeout(Alert.FOREVER);Display.getDisplay(this).setCurrent(alert);
        }
    }
    static String startupMessage(Throwable error){
        if(error instanceof OutOfMemoryError)return "Không đủ bộ nhớ RAM để mở game (OutOfMemoryError). Đóng ứng dụng khác hoặc khởi động lại máy rồi thử lại.";
        return "Không mở được game: "+error.toString()+". Hãy thử mở lại hoặc cài lại đúng bộ cài.";
    }
    protected void pauseApp(){if(game!=null)game.suspend();}
    protected void destroyApp(boolean unconditional){if(game!=null)game.stop();}
    void quit(){destroyApp(true);notifyDestroyed();}
}

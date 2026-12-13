package javax.microedition.midlet;
import nativegunny.Host;
public abstract class MIDlet {
    protected abstract void startApp();protected abstract void pauseApp();protected abstract void destroyApp(boolean unconditional);
    public final void notifyDestroyed(){Host.command(46,0,0,0,0,0,0,0,0,null);}public final void notifyPaused(){}
    public String getAppProperty(String key){return null;}public boolean platformRequest(String url){return false;}
}

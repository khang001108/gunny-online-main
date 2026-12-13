package javax.microedition.lcdui;
import nativegunny.Host;
import javax.microedition.midlet.MIDlet;
public final class Display {
    public static volatile Displayable current;private static final Display instance=new Display();
    public static Display getDisplay(MIDlet app){return instance;}
    public void setCurrent(Displayable d){if(current==d)return;if(current instanceof Canvas)((Canvas)current).nativeShow(false);current=d;if(d instanceof Canvas)((Canvas)d).nativeShow(true);else Host.command(45,0,0,0,0,0,0,0,0,d.title);}
    public void setCurrent(Alert a,Displayable next){a.next=next;setCurrent(a);}
    public Displayable getCurrent(){return current;}public void callSerially(Runnable r){r.run();}
    public boolean vibrate(int ms){return false;}public boolean flashBacklight(int ms){return false;}
    public boolean isColor(){return true;}public int numColors(){return 16777216;}public int numAlphaLevels(){return 256;}
}

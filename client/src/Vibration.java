import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;
/** MIDP exposes duration, not motor strength. */
final class Vibration {
 static void pulse(MIDlet app,int duration,int level){Display.getDisplay(app).vibrate(duration<=0||level<=0?0:Math.max(1,duration*level/100));}
}

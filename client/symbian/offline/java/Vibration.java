import javax.microedition.midlet.MIDlet;
import nativegunny.Host;
/** Native Symbian intensity; PC host intentionally has no vibration motor. */
final class Vibration {
 static void pulse(MIDlet app,int duration,int level){Host.command(65,duration,level,0,0,0,0,0,0,null);}
}

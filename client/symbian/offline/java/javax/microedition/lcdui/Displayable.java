package javax.microedition.lcdui;
import java.util.Vector;
public abstract class Displayable {
    public String title="";public CommandListener listener;public final Vector commands=new Vector();
    public String getTitle(){return title;}public void setTitle(String t){title=t;}
    public int getWidth(){return nativegunny.Platform.WIDTH;}public int getHeight(){return nativegunny.Platform.HEIGHT;}
    public void addCommand(Command c){if(!commands.contains(c))commands.addElement(c);}public void removeCommand(Command c){commands.removeElement(c);}
    public void setCommandListener(CommandListener l){listener=l;}public boolean isShown(){return Display.current==this;}
}

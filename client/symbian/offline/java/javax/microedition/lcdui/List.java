package javax.microedition.lcdui;
import java.util.Vector;
public final class List extends Displayable implements Choice {
    public static final Command SELECT_COMMAND=new Command("Chọn",Command.OK,0);public final Vector items=new Vector();private int selected;
    public List(String t,int type){title=t;}public int append(String s,Image i){items.addElement(s);return items.size()-1;}public int getSelectedIndex(){return selected;}public void setSelectedIndex(int i,boolean b){if(b)selected=i;}public int size(){return items.size();}public void deleteAll(){items.removeAllElements();}public void setSelectCommand(Command c){}
}

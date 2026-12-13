package javax.microedition.lcdui;
import java.util.Vector;
public final class ChoiceGroup extends Item implements Choice {
    public final Vector items=new Vector();private int selected;public ChoiceGroup(String t,int type){super(t);}public int append(String s,Image i){items.addElement(s);return items.size()-1;}public int getSelectedIndex(){return selected;}public void setSelectedIndex(int i,boolean b){if(b)selected=i;}public int size(){return items.size();}
}

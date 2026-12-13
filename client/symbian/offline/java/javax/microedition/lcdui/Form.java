package javax.microedition.lcdui;
import java.util.Vector;
public final class Form extends Displayable {
    public final Vector items=new Vector();public Form(String t){title=t;}public int append(Item item){items.addElement(item);return items.size()-1;}public int append(String s){return append(new StringItem("",s));}public int append(Image i){return append(new ImageItem("",i,0,""));}public Item get(int i){return (Item)items.elementAt(i);}public int size(){return items.size();}public void deleteAll(){items.removeAllElements();}
}

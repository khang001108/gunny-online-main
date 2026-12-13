package javax.microedition.lcdui;
public final class StringItem extends Item {
    public String value;public StringItem(String l,String s){this(l,s,0);}public StringItem(String l,String s,int a){super(l);value=s;}public void setText(String s){value=s;}public String getText(){return value;}public void setFont(Font f){}
}

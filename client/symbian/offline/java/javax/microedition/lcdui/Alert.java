package javax.microedition.lcdui;
public final class Alert extends Displayable {
    public static final int FOREVER=-2;public String value;public Displayable next;
    public Alert(String t){title=t;}public Alert(String t,String s,Image i,AlertType a){title=t;value=s;}public void setTimeout(int t){}public void setString(String s){value=s;}
}

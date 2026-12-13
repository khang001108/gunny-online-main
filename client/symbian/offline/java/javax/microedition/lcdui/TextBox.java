package javax.microedition.lcdui;
public final class TextBox extends Displayable {
    public final TextField field;
    public TextBox(String t,String s,int m,int c){title=t;field=new TextField(t,s,m,c);}public String getString(){return field.getString();}public void setString(String s){field.setString(s);}public void setConstraints(int c){field.setConstraints(c);}
}

package javax.microedition.lcdui;
public class TextField extends Item {
    public static final int ANY=0,EMAILADDR=1,NUMERIC=2,PHONENUMBER=3,URL=4,DECIMAL=5,PASSWORD=65536,UNEDITABLE=131072,SENSITIVE=262144,NON_PREDICTIVE=524288;
    private String value;private int max,constraints;
    public TextField(String l,String t,int m,int c){super(l);value=t==null?"":t;max=m;constraints=c;}
    public String getString(){return value;}public void setString(String s){if(s.length()>max)throw new IllegalArgumentException();value=s;}public void setConstraints(int c){constraints=c;}public int getConstraints(){return constraints;}public int getMaxSize(){return max;}
}

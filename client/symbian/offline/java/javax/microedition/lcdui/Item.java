package javax.microedition.lcdui;
public abstract class Item {
    public static final int PLAIN=0,HYPERLINK=1,BUTTON=2,LAYOUT_DEFAULT=0,LAYOUT_LEFT=1,LAYOUT_RIGHT=2,LAYOUT_CENTER=3,LAYOUT_NEWLINE_BEFORE=256,LAYOUT_NEWLINE_AFTER=512,LAYOUT_EXPAND=2048;
    public String label;public Command command;public ItemCommandListener listener;
    protected Item(String l){label=l;}public void setLabel(String l){label=l;}public void setLayout(int l){}public void setDefaultCommand(Command c){command=c;}public void addCommand(Command c){command=c;}public void setItemCommandListener(ItemCommandListener l){listener=l;}
}

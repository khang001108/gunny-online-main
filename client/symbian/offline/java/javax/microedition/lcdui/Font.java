package javax.microedition.lcdui;
import nativegunny.Host;
public final class Font {
    public static final int FACE_SYSTEM=0,FACE_MONOSPACE=32,FACE_PROPORTIONAL=64,STYLE_PLAIN=0,STYLE_BOLD=1,STYLE_ITALIC=2,STYLE_UNDERLINED=4,SIZE_SMALL=8,SIZE_MEDIUM=0,SIZE_LARGE=16,FONT_STATIC_TEXT=0,FONT_INPUT_TEXT=1;
    private final int face,style,size,height;
    private final String[] widthKeys=new String[64];private final int[] widths=new int[64];
    private Font(int f,int st,int sz){face=f;style=st;size=sz;height=sz==SIZE_SMALL?12:sz==SIZE_LARGE?20:16;}
    public static Font getDefaultFont(){return getFont(0,0,0);}public static Font getFont(int f,int s,int z){return new Font(f,s,z);}public static Font getFont(int s){return getDefaultFont();}
    public int getHeight(){return height;}public int getBaselinePosition(){return height-3;}public int getFace(){return face;}public int getStyle(){return style;}public int getSize(){return size;}
    public synchronized int stringWidth(String s){
        int slot=s.hashCode()&63;
        if(s.equals(widthKeys[slot]))return widths[slot];
        int width=Host.command(33,height,style,0,0,0,0,0,0,s);
        widths[slot]=width;widthKeys[slot]=s;return width;
    }public int substringWidth(String s,int o,int l){return stringWidth(s.substring(o,o+l));}
    public int charWidth(char c){return stringWidth(String.valueOf(c));}public int charsWidth(char[] c,int o,int l){return stringWidth(new String(c,o,l));}
    public boolean isPlain(){return style==0;}public boolean isBold(){return (style&1)!=0;}public boolean isItalic(){return (style&2)!=0;}public boolean isUnderlined(){return (style&4)!=0;}
}

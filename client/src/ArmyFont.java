import java.io.*;import javax.microedition.lcdui.Image;
/** Army2 bitmap glyphs, reordered to Gunny's existing Vietnamese lookup table. */
final class ArmyFont {
 static final int SMALL=0,BOLD=1,LARGE=2,WHITE=0,INK=1,YELLOW=2,ORANGE=3,GREEN=4,PURPLE=5,RED=6;
 static final String[] COLORS={"white","ink","yellow","orange","green","purple","red"};
 final PhoneCanvas c;final Image[] colors=new Image[7];Image bold,boldInk,large,largeWhite;byte[][] advances;
 ArmyFont(PhoneCanvas canvas){c=canvas;}
 void load()throws IOException{DataInputStream in=new DataInputStream(c.getClass().getResourceAsStream("/army-font.dat"));try{if(in.readInt()!=0x41463234)throw new IOException("Sai font Army2");int count=in.readUnsignedShort();if(count!=c.glyphs.length)throw new IOException("Sai bảng chữ Army2");advances=new byte[3][count];for(int i=0;i<count;i++){if(in.readChar()!=c.glyphs[i])throw new IOException("Sai thứ tự chữ Army2");for(int style=0;style<3;style++){int w=in.readUnsignedByte();if(w<1||w>(style==LARGE?14:13))throw new IOException("Sai cỡ chữ Army2");advances[style][i]=(byte)w;}}}finally{in.close();}}
 Image image(int style,int color){if(style==LARGE){if(large==null)large=c.combatRoomArt("army-large-body");return large;}if(style==BOLD){if(color==INK){if(boldInk==null)boldInk=c.combatRoomArt("army-bold-ink");return boldInk;}if(bold==null)bold=c.combatRoomArt("army-bold-green");return bold;}if(colors[color]==null)colors[color]=c.combatRoomArt("army-small-"+COLORS[color]);return colors[color];}
 Image outlinedWhite(int style){if(style==LARGE){if(largeWhite==null)largeWhite=c.combatRoomArt("army-large-white");return largeWhite==null?image(LARGE,INK):largeWhite;}return image(SMALL,WHITE);}
 void preload(){image(SMALL,WHITE);image(SMALL,INK);image(LARGE,INK);image(BOLD,GREEN);image(BOLD,INK);}
 int advance(char ch,int style){return advances[style][c.glyph(ch)]&255;}
 int width(String text,int style){if(text==null)return 0;int width=0;for(int i=0;i<text.length();i++)width+=advance(text.charAt(i),style);return width;}
 void draw(String text,int x,int y,int style,Image atlas){draw(text,x,y,style,atlas,text==null?0:text.length());}
 void draw(String text,int x,int y,int style,Image atlas,int length){if(text==null||atlas==null)return;int previous=10000;if(c.wideLayout!=null&&c.wideLayout.ui()){previous=c.wideLayout.textMappedY;c.wideLayout.textMappedY=c.wideLayout.textY(text,x,y,style);}int width=style==LARGE?14:13,height=style==LARGE?14:11;for(int i=0;i<length&&i<text.length();i++){int glyph=c.glyph(text.charAt(i));c.part(atlas,glyph%16*width,glyph/16*height,width,height,x,y,false);x+=advances[style][glyph]&255;}if(c.wideLayout!=null)c.wideLayout.textMappedY=previous;}
}

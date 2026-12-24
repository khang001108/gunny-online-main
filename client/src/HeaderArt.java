import javax.microedition.lcdui.*;
/** Small native-style title sprites, shared by both handset resolutions. */
final class HeaderArt {
    static final int BAG=0, MATCH=1, TEAM=2, DUNGEON=3, FRIENDS=4, SETTINGS=5, CHAT=6, INVITE=7;
    private static final String[] ART={"header-hf11-bag","header-hf11-match","header-hf11-team","header-hf11-dungeon","home-label-9","home-label-3","header-hf11-chat","header-hf11-invite"};
    private static final String[] TEXT={"Túi (X)","Thi đấu","Tổ đội","Ải viễn chinh","Bạn bè","Thiết lập (B)","Trò chuyện","Mời"};
    private static final Image[] cache=new Image[ART.length];
    private static Image image(PhoneCanvas c,int id){if(id==BAG)return null;if(cache[id]==null)cache[id]=c.combatRoomArt(ART[id]);return cache[id];}
    static void left(PhoneCanvas c,int id,int x,int cy){if(id==BAG||id==SETTINGS){title(c,TEXT[id],x,cy);return;}Image im=image(c,id);if(im!=null)c.img(im,x,cy-im.getHeight()/(2*c.s));else c.text(TEXT[id],x,cy-7);}
    static void center(PhoneCanvas c,int id,int cx,int cy){if(id==BAG||id==SETTINGS){drawTitle(c,TEXT[id],cx,cy,true);return;}Image im=image(c,id);if(im!=null)c.img(im,cx-im.getWidth()/(2*c.s),cy-im.getHeight()/(2*c.s));else c.center(TEXT[id],cx,cy-7);}
    // The primary panels share one set of full-resolution title sprites.
    static final int PANEL_BAG=0,PANEL_PET=1,PANEL_QUEST=2,PANEL_SETTINGS=3,
            PANEL_ACHIEVEMENTS=4,PANEL_FORGE=5,PANEL_ARENA=6;
    private static final String[] PANEL_ART={"bag","pet","quest","settings","achievements","forge","arena"};
    private static final String[] PANEL_TEXT={"Túi đồ","Pet","Nhiệm vụ","Thiết lập","Thành tích","Tiệm rèn","Lôi đài"};
    private static final Image[] panelTitles=new Image[PANEL_ART.length];
    static void panel(PhoneCanvas c,int id,int x,int cy){
        Image art=panelTitles[id];
        if(art==null)panelTitles[id]=art=c.combatRoomArt("panel-title-"+PANEL_ART[id]);
        if(art!=null)c.img(art,x,cy-art.getHeight()/(2*c.s));
        else title(c,PANEL_TEXT[id],x,cy);
    }
    // Shared cream title with dark brown outline, independent of bitmap body text.
    static void title(PhoneCanvas c,String value,int x,int cy){
        drawTitle(c,value,x,cy,false);
    }
    private static void drawTitle(PhoneCanvas c,String value,int x,int cy,boolean centered){
        value=c.shortcutLabel(value);
        Graphics g=c.g;
        Font old=g.getFont();
        int color=g.getColor();
        Font font=Font.getFont(Font.FACE_SYSTEM,Font.STYLE_BOLD,
                c.s==1?Font.SIZE_MEDIUM:Font.SIZE_LARGE);
        g.setFont(font);
        int px=c.ox+x*c.s-(centered?font.stringWidth(value)/2:0);
        int py=c.oy+cy*c.s-font.getHeight()/2;
        g.setColor(0x402713);
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)
            if(dx!=0||dy!=0)g.drawString(value,px+dx*c.s,py+dy*c.s,Graphics.TOP|Graphics.LEFT);
        g.setColor(0xffedcb);
        g.drawString(value,px,py,Graphics.TOP|Graphics.LEFT);
        g.setFont(old);
        g.setColor(color);
    }
}

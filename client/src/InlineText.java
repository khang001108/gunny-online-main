import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;

/** Edits a Canvas field using the device's key events. */
final class InlineText {
    interface Done { void accept(String value); }

    private final PhoneCanvas c;
    private Done done;
    private String label, value;
    private int mode, room, max, cursor, x, y, width;
    private boolean numeric, secret, panel, chatField, telex = true;
    boolean keyboardSubmit;
    boolean nativeRequested;
    private TextBox nativeBox;
    boolean nativeActive(){return nativeBox!=null;}
    boolean numericInput(){return active()&&numeric;}
    private Image popupFrame, popupClose, popupInput, popupButton;
    private int skinScale;
    private int quantityPrice=-1;
    // Boxed editor: 248 x 86; input and buttons retain their original anchors.
    private static final int PANEL_X=36,PANEL_Y=76,PANEL_W=248,PANEL_H=86;
    private static final int CLOSE_X=PANEL_X+PANEL_W-25,CLOSE_Y=PANEL_Y+5;
    void releaseArt(){popupFrame=popupClose=popupInput=popupButton=null;skinScale=0;}
    private void loadSkin(){
        if(popupFrame!=null&&skinScale==c.s)return;
        releaseArt();skinScale=c.s;
        popupFrame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),PANEL_W,PANEL_H,c.s);
        popupClose=c.combatRoomArt("bag715-close");
        popupInput=NativeUi.fit(c.combatRoomArt("auth714-input"),230*c.s,16*c.s,4*c.s);
        popupButton=NativeUi.fit(c.combatRoomArt("popup751-button"),74*c.s,22*c.s,5*c.s);
    }

    InlineText(PhoneCanvas canvas) { c = canvas; }

    void open(String title, String initial, int limit, boolean digits, boolean masked, Done action) {
        start(title, initial, limit, digits, masked, 45, 108, 230, true, action);
    }

    void openQuantity(String title,int price,Done action){
        int max=price>0?Math.min(1000,c.shoppingMoney/price):1000;
        if(max<1){c.message("Chưa đủ tiền mua sắm");return;}
        c.quests.gifts.quantityPicker.openCustom(title,max,action);
    }

    void field(String title, String initial, int limit, boolean digits, boolean masked,
               int left, int top, int w, Done action) {
        start(title, initial, limit, digits, masked, left, top, w, false, action);
    }

    private void start(String title, String initial, int limit, boolean digits, boolean masked,
                       int left, int top, int w, boolean boxed, Done action) {
        quantityPrice=-1;
        label = title;
        chatField = "Trò chuyện".equals(title)||"Chat phòng".equals(title);
        value = initial;
        cursor = initial.length();
        max = limit;
        numeric = digits;
        secret = masked;
        panel = boxed;
        x = left;
        y = top;
        width = w;
        mode = c.mode;
        room = c.net.roomId;
        done = action;
        c.held = c.fireKey = c.cameraHeld = 0;
        nativeRequested=c.touchTextDispatch;
    }

    boolean active() {
        if (done != null && (mode != c.mode || room != c.net.roomId)) cancel();
        return done != null;
    }

    void cancel() { done = null; value = ""; nativeRequested=false; }
    // TextBox delegates to the phone firmware's text input, including its touch keyboard.
    void openRequested(){
        if(!nativeRequested)return;
        nativeRequested=false;
        if(!active()||nativeBox!=null)return;
        try{
            final TextBox box=new TextBox(label,value,max,numeric?TextField.NUMERIC:secret?(TextField.ANY|TextField.PASSWORD):TextField.ANY);
            final Command ok=new Command("Xong",Command.OK,1),back=new Command("Hủy",Command.BACK,2);
            box.addCommand(ok);box.addCommand(back);
            box.setCommandListener(new CommandListener(){public void commandAction(Command cmd,Displayable screen){
                synchronized(c){
                    if(nativeBox!=box)return;
                    boolean valid=active();
                    String input=cmd==ok?box.getString():null;
                    Display.getDisplay(c.app).setCurrent(c);
                    nativeBox=null;
                    if(valid&&input!=null){value=input;cursor=value.length();finish();}
                    else cancel();
                    c.repaint();
                }
            }});
            nativeBox=box;Display.getDisplay(c.app).setCurrent(box);
        }catch(Exception e){nativeBox=null;}
    }
    boolean editingChat(){return active()&&chatField;}
    boolean restoreEmptyChat(String text){if(!active()||!chatField||value.length()!=0)return false;value=text;cursor=value.length();return true;}

    void finish() {
        if (!active()) return;
        Done action = done;
        String result = value;
        cancel();
        action.accept(result);
    }

    private void finishKey(){keyboardSubmit=true;try{finish();}finally{keyboardSubmit=false;}}

    boolean key(int key) {
        if (!active()) return false;
        // Cho phép nhập @ bằng phím # trong ô Email
        if (!numeric && !secret
                && label != null
                && label.toLowerCase().indexOf("email") >= 0
                && key == Canvas.KEY_POUND) {
            key = '@';
        }
        if (chatField && key == Canvas.KEY_POUND) { telex = !telex; return true; }
        if (key == -7 || key == 27) cancel();
        else if (key == 13 || key == 10 || key == -6 || key == -5) finishKey();
        else if (key == 8 || key == -8 || key == 127) {
            if (cursor > 0) {
                value = value.substring(0, cursor - 1) + value.substring(cursor);
                cursor--;
            }
        } else if (key < 0) {
            try {
                int action = c.getGameAction(key);
                if (action == Canvas.LEFT && cursor > 0) cursor--;
                if (action == Canvas.RIGHT && cursor < value.length()) cursor++;
                if (action == Canvas.FIRE) finishKey();
            } catch (IllegalArgumentException ignored) {}
        } else if (key >= 32 && key <= 0xffff && (key < 127 || key >= 160)
                && (!numeric || key >= '0' && key <= '9')  ) {
            String left = chatField && telex ? VietnameseInput.compose(value.substring(0,cursor),(char)key) : null;
            if(left==null)left=value.substring(0,cursor)+(char)key;
            if(left.length()+value.length()-cursor<=max){value=left+value.substring(cursor);cursor=left.length();}
        }
        return true;
    }

    boolean pointer(int px, int py) {
        if(panel&&c.mode==18&&c.wideLayout!=null)py+=29;
        if (!active()) return false;
        if (px>=x&&px<x+width&&py>=y&&py<y+16){nativeRequested=true;return true;}
        if (panel) {
            if (px>=CLOSE_X&&px<CLOSE_X+21&&py>=CLOSE_Y&&py<CLOSE_Y+19) cancel();
            else if (py>=y+22&&py<y+44) {
                if(px>=x+8&&px<x+82)cancel();
                else if(px>=x+width-82&&px<x+width-8)finish();
            }
        } else if (px < x || px >= x + width || py < y || py >= y + 16) finish();
        return true;
    }

    void draw() {
        if (!active()) return;
        c.all();
        boolean forgeWide=panel&&c.mode==18&&c.wideLayout!=null;
        boolean authWide=c.wideLayout!=null&&!panel&&(c.net.create.opened||c.mode==16&&!c.net.logged);
        boolean passwordWide=c.wideLayout!=null&&panel&&label!=null&&label.indexOf("Mật mã phòng")>=0;
        boolean chatWide=c.wideLayout!=null&&!panel&&chatField&&y>=150&&y<175;
        boolean direct=forgeWide||authWide||passwordWide||chatWide,old=direct&&c.wideLayout.direct;
        int shift=forgeWide?29:passwordWide?30:0;
        if(direct){c.wideLayout.direct=true;if(shift!=0)c.g.translate(0,-shift*c.s);}
        try{
        if (panel) {
            loadSkin();
            c.img(popupFrame,PANEL_X,PANEL_Y);
            c.pcCenter(c.pcShort(label,196),160,PANEL_Y+9);
            if(quantityPrice>=0){long total=0;try{total=(long)quantityPrice*Integer.parseInt(value);}catch(NumberFormatException ignored){}
                c.pcCenter("Giá: "+quantityPrice+" | Tổng: "+total,160,PANEL_Y+21);
            }
            c.img(popupClose,CLOSE_X,CLOSE_Y);
            c.img(popupInput,x,y);
            c.img(popupButton,x+8,y+22);
            c.img(popupButton,x+width-82,y+22);
            c.pcCenter("Hủy",x+45,y+28);
            c.pcCenter(quantityPrice>=0?"Mua":"Xong",x+width-45,y+28);
        }else c.rect(x,y,width,16,0x292119);
        String display = value;
        if (secret) {
            StringBuffer masked = new StringBuffer();
            for (int i = 0; i < value.length(); i++) masked.append('*');
            display = masked.toString();
        }
        int usable=width-(chatField?32:10);
        int start = 0;
        while (start < cursor && c.pcWidth(display.substring(start,cursor)) > usable) start++;
        int end = display.length();
        while (end > cursor && c.pcWidth(display.substring(start,end)) > usable) end--;
        c.pcText(display.substring(start,end),x + 4,y + 3);
        if(chatField)c.pcText(telex?"VI":"EN",x+width-22,y+3);
        if (System.currentTimeMillis() / 400 % 2 == 0)
            c.rect(x + 4 + c.pcWidth(display.substring(start,cursor)),y + 3,1,10,panel?0x392918:0xffdf95);
        }finally{if(direct){if(shift!=0)c.g.translate(0,shift*c.s);c.wideLayout.direct=old;}}
        if(passwordWide)c.wideLayout.control(0,30,320,180,0,0,320,180);
    }
}

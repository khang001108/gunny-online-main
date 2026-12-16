import javax.microedition.lcdui.*;

/** Compact native login/registration popup over the main hall. */
final class OnlineAuth {
    final OnlineClient net;
    final PhoneCanvas c;
    int selected;
    boolean footerTouch;
    int footerHover = -1;
    Image logo, smallLogo, loginPanel, registerPanel, input, button, close;
    Image wideFrame,wideRegisterFrame,wideInput,wideButton,wideClose,wideLogo;

    OnlineAuth(OnlineClient owner) {
        net = owner;
        c = owner.c;
    }

    void reset() {
        selected = 0;
        footerTouch = false;
        footerHover = -1;
        clearEditor();
    }

    void releaseArt() {
        logo = smallLogo = loginPanel = registerPanel = input = button = close = wideFrame = wideRegisterFrame = wideInput = wideButton = wideClose = wideLogo = null;
    }

    void clearEditor() {
        c.typing.cancel();
    }

    int fields() {
        return net.registration ? 4 : 2;
    }

    TextField field(int i) {
        return net.registration
                ? (i == 0 ? net.nameField : i == 1 ? net.emailField : i == 2 ? net.passwordField : net.confirmField)
                : (i == 0 ? net.emailField : net.passwordField);
    }

    String label(int i) {
        return net.registration ? (i == 0 ? "Tên NV" : i == 1 ? "Email" : i == 2 ? "Mật khẩu" : "Nhập lại")
                : (i == 0 ? "Email" : "Mật khẩu");
    }

    int rowY(int i) {
        return c.wideLayout!=null?(net.registration?58+i*18:67+i*23):net.registration ? 61 + i * 21 : 86 + i * 24;
    }

    int top() {
        return c.wideLayout!=null?(net.registration?22:28):net.registration ? 29 : 43;
    }

    int checksY() {
        return c.wideLayout!=null?(net.registration?129:114):net.registration ? 148 : 135;
    }

    int submitY() {
        return c.wideLayout!=null?(net.registration?144:129):net.registration ? 164 : 151;
    }

    int linksY() {
        return c.wideLayout!=null?(net.registration?164:156):net.registration ? 189 : 175;
    }

    boolean blocked() {
        return net.busy || net.pending.length() > 0 || net.wake.waiting;
    }

    void load() {
        if (loginPanel != null)
            return;
        logo = c.combatRoomArt("auth714-logo");
        smallLogo = c.combatRoomArt("auth714-logo-small");
        loginPanel = c.combatRoomArt("auth714-login");
        registerPanel = c.combatRoomArt("auth714-register");
        input = c.combatRoomArt("auth714-input");
        button = c.combatRoomArt("auth714-button");
        close = c.combatRoomArt("auth714-close");
    }

    int[] box(int id) {
        int n = fields();
        if(c.wideLayout!=null&&id<100){
            if(id<n)return new int[]{110,rowY(id),157,16};
            if(id==n)return new int[]{120,submitY(),80,18};
            if(id==n+1)return new int[]{164,linksY()-1,122,13};
            if(id==n+2)return new int[]{106,linksY()-1,55,13};
            if(id==n+3)return new int[]{268,top()+4,19,19};
            if(id==n+4)return new int[]{46,checksY()-1,116,13};
            if(id==n+5)return new int[]{170,checksY()-1,114,13};
            return new int[]{38,linksY()-3,65,16};
        }
        if (id == n + 6)
            return new int[] { 5, 216, 90, 19 };
        if (id >= 100) {
            int x = id == 100 ? 22 : id == 101 ? 64 : id == 103 ? 108 : 300;
            return new int[] { x - 20, 199, 40, 40 };
        }
        if (id < n)
            return new int[] { 105, rowY(id) - 1, 174, 23 };
        if (id == n)
            return new int[] { 110, submitY() - 1, 100, 25 };
        if (id == n + 1)
            return new int[] { 168, linksY() - 2, 114, 13 };
        if (id == n + 2)
            return new int[] { 107, linksY() - 2, 51, 13 };
        if (id == n + 3)
            return new int[] { 268, top() + 3, 22, 20 };
        return new int[] { id == n + 4 ? 60 : 171, checksY() - 2, id == n + 4 ? 106 : 108, 14 };
    }

    void draw() {
        load();
        if(c.wideLayout!=null){draw360();return;}
        int previous = c.lobbySelection;
        c.lobbySelection = selected >= 100 ? selected - 100 : -1;
        c.drawLobby();
        c.lobbySelection = previous;
        c.img(net.registration ? smallLogo : logo, net.registration ? 135 : 118, 0);
        c.img(net.registration ? registerPanel : loginPanel, 26, top());
        if(net.registration) c.pcText("ĐĂNG KÝ TÀI KHOẢN", 38, top() + 8); else c.pcCenter("ĐĂNG NHẬP", 88, top() + 8);
        c.img(close, 269, top() + 4);
        for (int i = 0; i < fields(); i++) {
            int y = rowY(i);
            c.pcText(label(i), 38, y + 6);
            c.img(input, 106, y);
            TextField f = field(i);
            String text = f == null ? "" : f.getString();
            if (f != null && (f.getConstraints() & TextField.PASSWORD) != 0)
                text = "******************".substring(0, Math.min(18, text.length()));
            if (text.length() == 0)
                text = "OK để nhập";
            c.pcText(c.pcShort(text, 158), 112, y + 6);
        }
        c.ui.checkbox(net.remember,62,checksY(),12);
        c.pcText("Lưu mật khẩu", 76, checksY() + 1);
        c.ui.checkbox(net.autoLogin,173,checksY(),12);
        c.pcText("Tự đăng nhập", 187, checksY() + 1);
        c.img(button, 111, submitY());
        c.pcCenter(blocked() ? "Hủy kết nối" : net.registration ? "Đăng ký" : "Đăng nhập", 160, submitY() + 7);
        c.pcText("Máy chủ", 112, linksY());
        c.pcText(net.registration ? "Đã có TK? Đăng nhập" : "Chưa có TK? Đăng ký", 171, linksY());
        c.button("Offline", 5, 216, 90, 19, selected == fields() + 6);
        if (selected < 100 && selected != fields() + 6) {
            int[] b = box(selected);
            c.drawSelectionGlow(b[0], b[1], b[2], b[3]);
        } else if (selected >= 100) {
            int old = c.lobbySelection;
            c.lobbySelection = selected - 100;
            c.drawLobbyTooltip();
            c.lobbySelection = old;
        }
    }

    void draw360(){
        int previous=c.lobbySelection;c.lobbySelection=-1;c.drawLobby();c.lobbySelection=previous;
        if(wideFrame==null)wideFrame=NativeUi.popupFrame(loginPanel,268,145,c.s);
        if(net.registration&&wideRegisterFrame==null)wideRegisterFrame=NativeUi.popupFrame(registerPanel,268,154,c.s);
        if(wideInput==null)wideInput=NativeUi.fit(input,157*c.s,16*c.s,3*c.s);
        if(wideButton==null)wideButton=NativeUi.fit(button,80*c.s,18*c.s,4*c.s);
        if(wideClose==null)wideClose=NativeUi.fit(close,19*c.s,19*c.s,2*c.s);
        if(wideLogo==null&&logo!=null){int h=22*c.s;wideLogo=NativeUi.fit(logo,Math.max(1,logo.getWidth()*h/logo.getHeight()),h,0);}
        boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{c.all();
            if(wideLogo!=null)c.img(wideLogo,160-wideLogo.getWidth()/(2*c.s),Math.max(0,top()-22));
            c.img(net.registration?wideRegisterFrame:wideFrame,26,top());
            c.pcText(net.registration?"ĐĂNG KÝ TÀI KHOẢN":"ĐĂNG NHẬP",39,top()+8);c.img(wideClose,268,top()+4);
            for(int i=0;i<fields();i++){
                int y=rowY(i);c.pcText(label(i),39,y+3);c.img(wideInput,110,y);
                TextField f=field(i);String value=f==null?"":f.getString();
                if(f!=null&&(f.getConstraints()&TextField.PASSWORD)!=0)value="******************".substring(0,Math.min(18,value.length()));
                c.pcText(c.pcShort(value.length()==0?"OK để nhập":value,149),114,y+3);
            }
            c.ui.checkbox(net.remember,46,checksY(),12);c.pcText("Lưu mật khẩu",61,checksY()+1);
            c.ui.checkbox(net.autoLogin,170,checksY(),12);c.pcText("Tự đăng nhập",185,checksY()+1);
            c.img(wideButton,120,submitY());c.pcCenter(blocked()?"Hủy kết nối":net.registration?"Đăng ký":"Đăng nhập",160,submitY()+4);
            c.button("Offline",38,linksY()-3,65,16,selected==fields()+6);c.pcText("Máy chủ",107,linksY());
            c.pcText(net.registration?"Đã có TK? Đăng nhập":"Chưa có TK? Đăng ký",164,linksY());
            if(selected<100&&selected!=fields()+6){int[] r=box(selected);c.drawSelectionGlow(r[0],r[1],r[2],r[3]);}
        }finally{c.wideLayout.direct=old;c.all();}
        c.wideLayout.control(0,0,320,180,0,0,320,180);
    }
    void edit(final TextField field) {
        if (field == null || blocked())
            return;
        int row = selected;
        c.typing.field(label(row), field.getString(), field.getMaxSize(), false,
                (field.getConstraints() & TextField.PASSWORD) != 0, 110, rowY(row) + (c.wideLayout!=null?0:3), c.wideLayout!=null?157:163, new InlineText.Done() {
                    public void accept(String value) {
                        field.setString(value);
                    }
                });
    }

    String serverUrl() {
        String url = net.webEndpoint.trim();
        while (url.endsWith("/"))
            url = url.substring(0, url.length() - 1);
        return url.length() == 0 ? "" : url + "/download/";
    }

    void serverWeb() {
        try {
            String url = serverUrl();
            if (url.length() == 0)
                throw new Exception();
            if (c.app.platformRequest(url))
                c.app.quit();
        } catch (Exception e) {
            c.message("Chưa cấu hình địa chỉ web của Pi 5.");
        }
    }

    void toggleRemember() {
        net.remember = !net.remember;
        if (!net.remember) {
            net.autoLogin = false;
            net.savedPassword = "";
        } else if (net.passwordField != null)
            net.savedPassword = net.passwordField.getString();
        net.authDraft();
        net.saveConfig();
    }

    void toggleAuto() {
        net.autoLogin = !net.autoLogin;
        if (net.autoLogin) {
            net.remember = true;
            if (net.passwordField != null && net.passwordField.getString().length() > 0)
                net.savedPassword = net.passwordField.getString();
        }
        net.authDraft();
        net.saveConfig();
    }

    void footerAction(int id) {
        if (id != 4)
            return;
        if (id == 0) {
            c.openBag();
            c.bagReturnMode = 16;
        } else if (id == 1) {
            c.openShop();
            c.shopReturnMode = 16;
        } else if (id == 3) {
            c.infoReturnMode = 16;
            c.mode = 11;
        } else if (id == 4)
            c.popup.confirmQuit();
    }

    void activate() {
        int n = fields();
        if (selected == n + 3) {
            if (blocked())
                net.cancelWake();
            else
                leave();
            return;
        }
        if (blocked()) {
            if (selected == n) net.cancelWake();
            return;
        }
        if (selected == n + 6) {
            c.entry.enterOffline();
            return;
        }
        if (selected >= 100) {
            footerAction(selected - 100);
            return;
        }
        if (net.emailField == null)
            net.loginForm(false);
        if (selected < n)
            edit(field(selected));
        else if (selected == n)
            net.commandAction(net.submit, (Displayable) net.form);
        else if (selected == n + 1) {
            net.authDraft();
            net.loginForm(!net.registration);
        } else if (selected == n + 2)
            new ServerSettings(net).open();
        else if (selected == n + 4)
            toggleRemember();
        else if (selected == n + 5)
            toggleAuto();
    }

    void leave() {
        if (!blocked())
            c.entry.enterOffline();
    }

    void move(int dir) {
        int n = fields();
        if (selected == n - 1 && dir == 8) {
            selected = n + 4;
            return;
        }
        if ((selected == n + 4 || selected == n + 5) && dir == 8) {
            selected = n;
            return;
        }
        if ((selected == n + 4 || selected == n + 5) && dir == 4) {
            selected = n - 1;
            return;
        }
        if (selected == n + 6 && dir == 4) {
            selected = n + 2;
            return;
        }
        if ((selected == n + 1 || selected == n + 2) && dir == 8) {
            selected = n + 6;
            return;
        }
        if (selected == n && dir == 4) {
            selected = n + 4;
            return;
        }
        int[] ids = new int[n + 10];
        int count = 0;
        for (int i = 0; i < n + 7; i++)
            ids[count++] = i;
        if(c.wideLayout==null)ids[count++] = 104;
        int[] from = box(selected);
        int x = from[0] * 2 + from[2], y = from[1] * 2 + from[3], best = selected, score = 999999;
        for (int i = 0; i < count; i++) {
            int[] b = box(ids[i]);
            int dx = b[0] * 2 + b[2] - x, dy = b[1] * 2 + b[3] - y,
                    along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                    cross = dir == 1 || dir == 2 ? dy : dx;
            if (along <= 0)
                continue;
            int cost = along + Math.abs(cross) * 8;
            if (cost < score) {
                score = cost;
                best = ids[i];
            }
        }
        selected = best;
    }

    void key(int key, int direction, boolean ok) {
        if (key == -7 || key == -6 && blocked()) {
            if (blocked())
                net.cancelWake();
            else
                leave();
            return;
        }
        if (blocked()) {
            if (ok && (selected == fields() + 3 || selected == fields()))
                activate();
            return;
        }
        if (direction != 0)
            move(direction);
        else if (ok || key == -6)
            activate();
    }

    int footerHit(int x, int y) {
        if (y < 199)
            return -1;
        int id = c.lobbyHit(x, y);
        return id == 4 ? 4 : -1;
    }

    void footerDrag(int x, int y) {
        footerHover = footerHit(x, y);
        if (footerHover >= 0)
            selected = 100 + footerHover;
    }

    void footerRelease(int x, int y) {
        int id = footerHit(x, y);
        boolean open = footerTouch && id >= 0 && id == footerHover;
        footerTouch = false;
        footerHover = -1;
        if (open)
            footerAction(id);
    }

    void pointer(int x, int y) {
        int n = fields();
        int[] closeBox = box(n + 3);
        if (x >= closeBox[0] && x < closeBox[0] + closeBox[2] && y >= closeBox[1] && y < closeBox[1] + closeBox[3]) {
            selected = n + 3;
            activate();
            return;
        }
        if (blocked()) {
            int[] submitBox = box(n);
            if (x >= submitBox[0] && x < submitBox[0] + submitBox[2] && y >= submitBox[1] && y < submitBox[1] + submitBox[3]) {
                selected = n;
                activate();
            }
            return;
        }
        int id = footerHit(x, y);
        if (id >= 0) {
            footerTouch = true;
            footerHover = id;
            selected = 100 + id;
            return;
        }
        for (int i = 0; i < n + 7; i++) {
            int[] b = box(i);
            if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                selected = i;
                activate();
                return;
            }
        }
    }
}

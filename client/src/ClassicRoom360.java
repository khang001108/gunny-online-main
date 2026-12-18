import javax.microedition.lcdui.Image;

/** Shared two-seat and six-seat 640x360 room panel. All positions use the actual 320x180 logical canvas. */
final class ClassicRoom360 {
    final PhoneCanvas c;
    final RoomLoadout k;
    static final int TRAY_X=5, TRAY_Y=119, TRAY_W=203, TRAY_H=37, CELL_Y=131, CELL_STEP=32, CELL_X=12, CELL_W=24;
    final Image[] seats=new Image[3], dock=new Image[10];
    Image dockQuest, leftFit, trayCell, dockOriginal, popupFrame, popupClose, popupPrev, popupNext;
    // Shared vertical inset for both classic and team waiting rooms.
    static final int LEFT_OFFSET=3;
    int popupFocus;
    static final int PAGE_PREV_X=216,PAGE_NEXT_X=260,PAGE_Y=148,PAGE_W=20,PAGE_H=12;
    static final int PX=34,PY=7,PW=252,PH=166,TOP_X=103,TOP_Y=46,TOP_STEP=45,LOW_X=48,LOW_Y=92,LOW_STEP=38,LOW_ROW_STEP=28,LOW_COLS=6,LOW_PAGE=12,DOCK_Y=135;
    final Image[] actionArt=new Image[4];
    boolean touching; int startX,startY;
    ClassicRoom360(PhoneCanvas c,RoomLoadout k){this.c=c;this.k=k;}
    void release(){for(int i=0;i<seats.length;i++)seats[i]=null;for(int i=0;i<dock.length;i++)dock[i]=null;dockQuest=leftFit=trayCell=dockOriginal=popupFrame=popupClose=popupPrev=popupNext=null;for(int i=0;i<actionArt.length;i++)actionArt[i]=null;touching=false;}
    Image seat(int state){if(seats[state]==null){Image src=state==0?k.card:state==1?k.waiting:k.closed;if(src!=null)seats[state]=NativeUi.fit(src,98*c.s,88*c.s,5*c.s);}return seats[state];}
    void frame(int x,int y,int w,int h,int color){c.rect(x,y,w,h,0x654423);c.rect(x+1,y+1,w-2,h-2,0xe8bd72);c.rect(x+2,y+2,w-4,h-4,color);}
    void background(){
        c.rect(0,0,320,180,0xd7aa5d);
        int offset = LEFT_OFFSET;

        if(leftFit==null&&k.left!=null)
            leftFit=NativeUi.fit(k.left,214*c.s,
                (DOCK_Y-offset)*c.s,4*c.s);

        c.img(leftFit,0,offset);
        // One enclosing panel for the title, equipped items and map only.
        // The original invite/start buttons are drawn separately below it.
        frame(214,0,106,130,0xdbac61);
        // Keep only the actual header ornament. The old repeated empty shelves are not drawn.
        if(k.panel!=null){c.clip(214,0,106,31);c.img(k.panel,214,0);c.all();}
    }
    void draw(boolean online){draw(online,false);}
    void draw(boolean online,boolean dungeon){
        int f=c.roomSelection;boolean focused=k.activeFocus();int[] a=k.currentKit(online);
        String title=online?c.net.roomTitle:dungeon?c.offlineDungeon.localTitle:c.offlineLobby.title;
        c.pcText("Phòng "+(online?""+c.net.roomId:dungeon?""+c.offlineDungeon.localRoomId:""+c.offlineLobby.room),221,3);
        c.pcCenter(c.pcShort(title,94),267,18);
        c.pcText("Trong trận",221,33);
        frame(219,45,96,29,0x5e4027);
        for(int i=0;i<3;i++){
            int x=222+i*29;c.img(k.selected,x,47);c.img(item(a[i],online),x,48);
            if(AngelRules.stock(a[i]))c.pcText(count(a[i],online),x+1,60);
            if(c.presentation.showKeyHints)c.pcText(c.keyBindings.name(i==0?'z':i==1?'x':'c'),x,44);
            c.wideLayout.control(222+i*29,46,29,28,x,46,27,27);
        }
        if(!focused&&(f==RoomLoadout.EQUIPPED||f==RoomLoadout.AVAILABLE))c.drawSelectionGlow(219,44,96,31);
        // Original map artwork, repositioned as a single native group.
        if(dungeon)c.dungeon.drawMap360(online);else{
        int map=MapCatalog.choice(online?c.net.roomChoice:c.randomMap?-1:c.pvpMap());
        c.g.translate(0,-70*c.s);
        try{c.img(k.randomMap,220,147);if(map>0)k.drawMapPreviewImage(map);c.pcCenter(map==0?(online?c.net.roomSeconds:c.turnSeconds)+" giây":c.pcShort(PhoneCanvas.MAPS[MapCatalog.fromChoice(map)],88),267,181);}finally{c.g.translate(0,70*c.s);}
        }
        c.wideLayout.control(220,147,96,46,220,77,96,46);
        if(f==29||f==4)c.drawSelectionGlow(219,76,96,48);
        // The original kit-toolbar image and the original game tool sprites, not a drawn replacement.
        if(dockOriginal==null){Image src=k.art("toolbar");if(src!=null)dockOriginal=NativeUi.fit(src,214*c.s,45*c.s,4*c.s);}
        c.img(dockOriginal,0,DOCK_Y);
        int focus=k.toolbarTouch?k.toolbarHover:f;
        for(int i=0;i<RoomLoadout.TOOL_IDS.length;i++){
            int id=RoomLoadout.TOOL_IDS[i],x=RoomLoadout.TOOL_X[i],state=focus==id?1:0;
            if(id==QuestScreen.TOOL)c.quests.drawTool(x,178,state==1);
            else if(id==PetToolbar.TOOL){
                Image im=c.home.petIcon(state,true);
                if(im!=null)c.img(im,x-im.getWidth()/(2*c.s),178-im.getHeight()/c.s-(state==1?2:0));
            }else{
                int j=PetToolbar.art(id)*2+state;
                if(dock[j]==null){Image src=k.art("tool"+(j/2)+"-"+(j%2));if(src!=null)dock[j]=NativeUi.fit(src,(state==0?24:27)*c.s,(state==0?28:32)*c.s,0);}
                Image im=dock[j];if(im!=null)c.img(im,x-im.getWidth()/(2*c.s),178-im.getHeight()/c.s);
            }
            int left=PetToolbar.cellLeft(i,true),width=PetToolbar.cellWidth(i,true);
            c.wideLayout.control(left,195,width,45,left,DOCK_Y,width,45);
        }
        if(focus==PetToolbar.TOOL)c.drawTooltip("Thú cưng",RoomLoadout.TOOL_X[2],DOCK_Y-14);
        c.img(actionFit(0,k.squareInvite),220,134);
        int state=c.presentation.searching()?1:(online&&!c.net.host||k.localPvpRoom()&&!c.offlineLobby.own||!online&&dungeon&&c.offlineDungeon.localGuest)?2:3;
        Image action=state==1?k.squareCancel:state==2?k.squareReady:k.squareStart;
        c.img(actionFit(state,action),272,134);
        c.wideLayout.control(220,197,46,43,220,134,46,44);c.wideLayout.control(272,197,46,43,272,134,46,44);
        if(f==2||f==5)c.drawSelectionGlow(f==2?219:271,133,46,46);
    }
    Image actionFit(int state,Image image){if(actionArt[state]==null&&image!=null)actionArt[state]=NativeUi.fit(image,44*c.s,44*c.s,3*c.s);return actionArt[state];}
    Image item(int id,boolean online){return AngelRules.stock(id)&&!k.practiceRoom(online)&&c.angels.count(AngelRules.index(id))==0?k.grayIcon(id):k.icon(id);}
    String count(int id,boolean online){return k.practiceRoom(online)?"99+":""+c.angels.count(AngelRules.index(id));}
    int pages(){return (BattleProps.availableCount()+LOW_PAGE-1)/LOW_PAGE;}
    boolean allowed(){return c.net.waiting.classic360()&&c.presentation.boot==2&&!c.presentation.settings&&!c.popup.opened&&!c.keyBindings.opened&&!c.typing.active()&&!c.net.social.opened&&!c.net.create.opened&&!c.net.chat.opened&&!c.net.chat.roomSpeech.modal()&&!c.quests.guide.tour.locked()&&!c.quests.guide.opened&&!c.quests.opened&&!c.offlineLobby.friendsOverlay;}
    boolean popupOpen(){return c.net.waiting.classic360()&&k.activeFocus();}
    void open(boolean online){k.enterGroup(RoomLoadout.EQUIPPED,online);popupFocus=0;k.availablePage=0;}
    void close(){k.resetFocus();c.roomSelection=RoomLoadout.EQUIPPED;}
    void page(int d){k.availablePage=(k.availablePage+pages()+d)%pages();popupFocus=3;}
    boolean available(int id,boolean online){return k.validItem(id)&&(!AngelRules.stock(id)||k.practiceRoom(online)||c.angels.count(AngelRules.index(id))>0);}
    void choose(int index,boolean online){
        if(index<0||index>=3+LOW_PAGE)return;
        popupFocus=index;
        if(index<3){
            if(k.chosenItem>=0){if(k.change(index,k.chosenItem,online))k.chosenItem=-1;}
            else if(k.currentKit(online)[index]!=Battle.EMPTY_ITEM)k.change(index,Battle.EMPTY_ITEM,online);
            return;
        }
        int i=k.availablePage*LOW_PAGE+index-3;if(i>=BattleProps.availableCount())return;
        int id=BattleProps.availableId(i);
        if(!available(id,online)){if(AngelRules.stock(id))c.angels.missing();return;}
        int[] a=k.currentKit(online);for(int j=0;j<3;j++)if(a[j]==id){c.message("Đạo cụ đã có trong trận.");return;}
        k.chosenItem=id;
    }
    boolean onlineRoom(){return c.dungeon.room360()?c.mode==16:!c.net.waiting.localRoom();}
    boolean key(int key,int dir,boolean ok,boolean online){
        if(!popupOpen()||!allowed())return false;
        online=onlineRoom();
        if(key==-7||key==27||key=='x'||key=='X'){close();return true;}
        if(ok){choose(popupFocus,online);return true;}
        if(dir==1||dir==2){
            int d=dir==1?-1:1;
            if(popupFocus<3)popupFocus=Battle.clamp(popupFocus+d,0,2);
            else focusAvailable(k.availablePage*LOW_PAGE+popupFocus-3+d);
        }else if(dir==4&&popupFocus>=3){
            int local=popupFocus-3;
            if(local>=LOW_COLS)focusAvailable(k.availablePage*LOW_PAGE+local-LOW_COLS);
            else popupFocus=Math.min(2,local/2);
        }else if(dir==8){
            if(popupFocus<3)focusAvailable(k.availablePage*LOW_PAGE+popupFocus*2);
            else if(popupFocus-3<LOW_COLS)focusAvailable(k.availablePage*LOW_PAGE+popupFocus-3+LOW_COLS);
        }
        return true;
    }
    void focusAvailable(int i){i=Battle.clamp(i,0,BattleProps.availableCount()-1);k.availablePage=i/LOW_PAGE;popupFocus=3+i%LOW_PAGE;}
    static int lowX(int i){return LOW_X+(i%LOW_COLS)*LOW_STEP;}
    static int lowY(int i){return LOW_Y+(i/LOW_COLS)*LOW_ROW_STEP;}
    static int lowAt(int x,int y){for(int row=0;row<2;row++){int i=slotAt(x,y,LOW_X,LOW_Y+row*LOW_ROW_STEP,LOW_STEP,LOW_COLS);if(i>=0)return row*LOW_COLS+i;}return -1;}
    void drawPopup(){
        if(!popupOpen()||!allowed())return;
        boolean prev=c.wideLayout.direct;c.wideLayout.direct=true;
        try{
            c.all();boolean online=onlineRoom();
            if(popupFrame==null){Image src=c.combatRoomArt("settings743-popup");if(src!=null)popupFrame=NativeUi.popupFrame(src,PW,PH,c.s);}
            if(popupClose==null){Image src=c.combatRoomArt("bag715-close");if(src!=null)popupClose=NativeUi.fit(src,19*c.s,19*c.s,2*c.s);}
            if(popupPrev==null){Image src=c.combatRoomArt("shop716-previous");if(src!=null)popupPrev=NativeUi.fit(src,PAGE_W*c.s,PAGE_H*c.s,2*c.s);}
            if(popupNext==null){Image src=c.combatRoomArt("shop716-next");if(src!=null)popupNext=NativeUi.fit(src,PAGE_W*c.s,PAGE_H*c.s,2*c.s);}
            c.img(popupFrame,PX,PY);c.pcCenter("Đạo cụ",160,15);c.img(popupClose,262,11);
            c.pcText("Trong trận",44,33);
            int[] a=k.currentKit(online);
            for(int i=0;i<3;i++){int x=TOP_X+i*TOP_STEP;drawCell(a[i],x,TOP_Y,online);if(c.presentation.showKeyHints)c.pcText(c.keyBindings.name(i==0?'z':i==1?'x':'c'),x-10,TOP_Y);if(popupFocus==i)c.drawSelectionGlow(x-1,TOP_Y-1,26,26);}
            c.line(44,74,275,74,0x956333);
            c.pcText("Đạo cụ dùng",44,78);
            for(int i=0;i<LOW_PAGE;i++){
                int index=k.availablePage*LOW_PAGE+i,x=lowX(i),y=lowY(i);
                if(index>=BattleProps.availableCount())break;
                int id=BattleProps.availableId(index);drawCell(id,x,y,online);
                if(k.chosenItem==id||popupFocus==3+i)c.drawSelectionGlow(x-1,y-1,26,26);
            }
            c.pcText(c.pcShort(k.chosenItem>=0?"Chọn ô trên để thay":"Dưới: thay / trên: xóa",PAGE_PREV_X-48),44,149);
            if(popupPrev!=null)c.img(popupPrev,PAGE_PREV_X,PAGE_Y);else c.pcText("<",PAGE_PREV_X+4,PAGE_Y+1);
            if(popupNext!=null)c.img(popupNext,PAGE_NEXT_X,PAGE_Y);else c.pcText(">",PAGE_NEXT_X+4,PAGE_Y+1);
            if(k.chosenItem>=0)c.pcCenter(c.pcShort(Battle.ITEM_NAMES[k.chosenItem],228),160,160);
        }finally{c.wideLayout.direct=prev;}
    }
    void drawCell(int id,int x,int y,boolean online){c.img(k.selected,x,y);c.img(item(id,online),x,y+1);if(AngelRules.stock(id))c.pcText(count(id,online),x+1,y+13);}
    static int slotAt(int x,int y,int left,int top,int step,int count){if(y<top||y>=top+26||x<left)return -1;int d=x-left,i=d/step;return i<count&&d%step<26?i:-1;}
    static boolean equipAt(int x,int y){return x>=219&&x<315&&y>=32&&y<75;}
    static boolean teamControlAt(int x,int y){
        if(x<0||x>=320||y<0||y>=180)return false;
        if(x<214&&y>=DOCK_Y)return true;
        if(x>=220&&x<316&&y>=77&&y<123)return true;
        if(y>=134&&y<178&&((x>=220&&x<266)||(x>=272&&x<318)))return true;
        for(int actor=0;actor<6;actor++){int sx=OnlineWaitingRoom.teamX(actor),sy=OnlineWaitingRoom.teamY(actor);if(x>=sx&&x<sx+OnlineWaitingRoom.TEAM_W&&y>=sy&&y<sy+OnlineWaitingRoom.TEAM_H)return true;}
        for(int team=0;team<2;team++){int sy=OnlineWaitingRoom.teamY(team)+42;if(x>=5&&x<44&&y>=sy&&y<sy+16)return true;}
        return false;
    }
    boolean press(int px,int py){touching=false;if(!allowed())return false;int x=(px-c.ox)/c.s,y=(py-c.oy)/c.s;if(!popupOpen()&&!equipAt(x,y)){
        // Ignore blank space rather than letting it map to an invisible old team control.
        if(c.dungeon.room360Input()){if(DungeonScreen.wideControlAt(x,y))return false;}else if(!c.net.waiting.team360()||teamControlAt(x,y))return false;
    }touching=true;startX=x;startY=y;return true;}
    boolean drag(int px,int py){return touching;}
    boolean releaseTouch(int px,int py){
        if(!touching)return false;touching=false;if(!allowed())return true;
        int x=(px-c.ox)/c.s,y=(py-c.oy)/c.s,dx=x-startX;boolean online=onlineRoom();
        if(!popupOpen()){if(equipAt(startX,startY)&&equipAt(x,y)&&Math.abs(dx)<12&&Math.abs(y-startY)<12)open(online);return true;}
        if(startY>=LOW_Y&&startY<LOW_Y+LOW_ROW_STEP+26&&Math.abs(dx)>=16){page(dx<0?1:-1);return true;}
        if(Math.abs(dx)>=12||Math.abs(y-startY)>=12)return true;
        if(x>=260&&x<283&&y>=9&&y<32){close();return true;}
        if(y>=PAGE_Y&&y<PAGE_Y+PAGE_H){if(x>=PAGE_PREV_X&&x<PAGE_PREV_X+PAGE_W)page(-1);else if(x>=PAGE_NEXT_X&&x<PAGE_NEXT_X+PAGE_W)page(1);return true;}
        int i=slotAt(x,y,TOP_X,TOP_Y,TOP_STEP,3);if(i>=0){choose(i,online);return true;}
        i=lowAt(x,y);if(i>=0)choose(3+i,online);return true;
    }
}

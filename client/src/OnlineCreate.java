import javax.microedition.lcdui.*;

/** Separate room setup; never enters quick-match through this dialog. */
final class OnlineCreate {
    final OnlineClient net;final PhoneCanvas c;boolean team,dungeon,opened,locked;int focus,dungeonId;String name="Thi đấu vui vẻ",secret="";
    Image panel,input,button,close;
    Image wideFrame,wideInput,wideButton,wideClose;
    OnlineCreate(OnlineClient n){net=n;c=n.c;}
    void open(){dungeon=false;name=team?"Tổ đội vui vẻ":"Thi đấu vui vẻ";opened=true;focus=0;secret="";locked=false;}
    void openDungeon(){team=false;open();dungeon=true;dungeonId=0;name="Ải viễn chinh";}
    static final int[][] BOXES={{117,110,163,25},{117,141,145,25},{123,185,74,29},{263,24,30,27},{271,147,14,14}};
    static final int[][] WIDE_BOXES={{118,73,127,18},{118,95,127,18},{173,120,71,20},{239,33,19,19},{72,119,91,18}};
    int offset(){return c.wideLayout!=null?0:30;}
    int[][] boxes(){int[][] result=new int[WIDE_BOXES.length][4];for(int i=0;i<result.length;i++){for(int j=0;j<4;j++)result[i][j]=WIDE_BOXES[i][j];result[i][1]+=offset();}return result;}
    String shortName(){String value=name;while(value.length()>0&&c.textWidth(value)>151)value=value.substring(0,value.length()-1);return value;}
    void drawModeTitle(){HeaderArt.center(c,dungeon?HeaderArt.DUNGEON:team?HeaderArt.TEAM:HeaderArt.MATCH,218,75);}
    void draw(){draw360();}
    void draw360(){
        if(wideFrame==null){wideFrame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),204,124,c.s);wideInput=NativeUi.fit(c.combatRoomArt("auth714-input"),127*c.s,18*c.s,3*c.s);wideButton=NativeUi.fit(c.combatRoomArt("popup751-button"),71*c.s,20*c.s,4*c.s);wideClose=NativeUi.fit(c.combatRoomArt("bag715-close"),19*c.s,19*c.s,2*c.s);}
        boolean old=c.wideLayout!=null&&c.wideLayout.direct;if(c.wideLayout!=null)c.wideLayout.direct=true;int dy=offset();c.g.translate(0,dy*c.s);
        try{c.all();c.img(wideFrame,58,28);c.pcText("Thiết lập phòng",72,36);c.img(wideClose,239,33);
            c.pcCenter(dungeon?"Ải viễn chinh":team?"Tổ đội":"Thi đấu",160,57);
            c.pcText("Tên phòng",69,77);c.img(wideInput,118,73);c.pcText(c.pcShort(name,119),122,77);
            c.pcText("Mật mã",69,99);c.img(wideInput,118,95);
            c.pcText(secret.length()==0?"OK để nhập":"****************".substring(0,Math.min(16,secret.length())),122,99);
            c.ui.checkbox(locked,73,122,12);c.pcText("Khóa phòng",88,123);
            c.img(wideButton,173,120);c.pcCenter("Đồng ý",208,125);
            int[] r=WIDE_BOXES[focus];c.drawSelectionGlow(r[0],r[1],r[2],r[3]);
        }finally{c.g.translate(0,-dy*c.s);if(c.wideLayout!=null)c.wideLayout.direct=old;c.all();}
        if(c.wideLayout!=null)c.wideLayout.control(0,0,320,180,0,0,320,180);
    }
    void move(int dir){int[][] BOXES=boxes();int[] from=BOXES[focus];int x=from[0]*2+from[2],y=from[1]*2+from[3],best=focus,score=999999;for(int i=0;i<BOXES.length;i++){int[] box=BOXES[i];int dx=box[0]*2+box[2]-x,dy=box[1]*2+box[3]-y,along=dir==1?-dx:dir==2?dx:dir==4?-dy:dy,cross=dir==1||dir==2?dy:dx;if(along<=0)continue;int cost=along+Math.abs(cross)*8;if(cost<score){score=cost;best=i;}}focus=best;}
    void edit(final int index){
        int[] box=boxes()[index];
        c.typing.field(index==0?"Tên phòng":"Mật mã",index==0?name:secret,index==0?32:16,
            false,index==1,box[0]+2,box[1]+1,box[2]-4,new InlineText.Done(){
                public void accept(String value){
                    if(index==0)name=value.trim();
                    else {secret=value;locked=secret.length()>0;}
                }
            });
    }
    void activate(){if(focus==4){locked=!locked;return;}if(focus<2){edit(focus);return;}if(focus==3){opened=false;return;}if(name.length()==0){c.message("Nhập tên phòng.");return;}if(locked&&secret.length()==0){c.message("Nhập mật mã hoặc bỏ chọn khóa phòng.");focus=1;return;}if(!locked)secret="";if(c.offlineLobby.browser()){opened=false;c.offlineLobby.tab=dungeon?2:team?1:0;c.offlineLobby.join(0,true);return;}if(net.createCustom())opened=false;}
    void key(int key,int dir,boolean ok){if(key==-7){opened=false;return;}if(dir!=0)move(dir);else if(ok||key==-6)activate();}
    void pointer(int x,int y){int[][] BOXES=boxes();for(int i=0;i<BOXES.length;i++){int[] r=BOXES[i];if(x>=r[0]&&x<r[0]+r[2]&&y>=r[1]&&y<r[1]+r[3]){focus=i;activate();return;}}}
}

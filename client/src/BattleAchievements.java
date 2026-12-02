import java.io.*;
import javax.microedition.lcdui.Image;

/** Read-only totals; online numbers are fetched from the server's quest ledger. */
final class BattleAchievements {
    final PhoneCanvas c;
    boolean opened,loading,known;
    String error="";
    final int[] online=new int[6];
    final Image[] icons=new Image[6];
    BattleAchievements(PhoneCanvas canvas){c=canvas;}
    void open(){
        if(c.mode!=0||c.net.inBattle||c.net.homeAfterLogin||c.net.choosingCharacter||c.offlineLobby.opened||c.net.social.opened||c.ranking.opened||c.quests.opened||c.quests.guide.opened||c.presentation.settings||c.net.chat.opened||c.presentation.boot!=2)return;
        c.typing.cancel();c.held=c.fireKey=0;c.pressTouch=-1;opened=true;known=false;error="";
        for(int i=0;i<6;i++)if(icons[i]==null){Image image=c.combatRoomArt("combat-title-"+(i+1));if(image!=null){int w=Math.min(126*c.s,image.getWidth()),h=image.getHeight()*w/image.getWidth();if(h>21*c.s){h=21*c.s;w=image.getWidth()*h/image.getHeight();}icons[i]=NativeUi.fit(image,w,h,0);}}
        refresh();
    }
    void refresh(){
        error="";if(!c.onlineAccount()){loading=false;return;}
        if(!c.net.request("battleachievements")){loading=false;error="Đang bận. Nhấn R để tải lại.";return;}
        loading=true;
    }
    void read(DataInputStream in)throws IOException{
        if(in.readUnsignedByte()!=1)throw new IOException("Sai thành tích chiến đấu");
        int[] values=new int[6];for(int i=0;i<6;i++){values[i]=in.readInt();if(values[i]<0||values[i]>1000000000)throw new IOException("Sai số lần đạt danh hiệu");}
        System.arraycopy(values,0,online,0,6);known=true;loading=false;error="";
    }
    void failed(String message){loading=false;error=message==null?"Chưa tải được thành tích Online.":message;}
    void sessionEnded(){opened=loading=known=false;error="";for(int i=0;i<6;i++)online[i]=0;}
    void close(){opened=false;for(int i=0;i<icons.length;i++)icons[i]=null;}
    void key(int key){if(key=='r'||key=='R')refresh();else if(key=='a'||key=='A'||key=='0'||key==-7||key==27||key==-6||key==13||key==10)close();}
    void pointer(int x,int y){if(x>=285&&y<37||x>=215&&y>=209)close();else if(x>=17&&x<99&&y>=209)refresh();}
    void draw(){
        if(!opened)return;c.all();c.panel(8,10,304,222);c.pcCenter("Thành tích chiến đấu",155,18);
        c.img(c.ui.button(20,18),285,15);c.pcCenter("X",295,19);
        c.pcText("Danh hiệu",27,44);c.pcCenter("Offline",211,44);c.pcCenter("Online",273,44);
        for(int i=0;i<6;i++){
            int y=63+i*22;c.rect(17,y-2,286,22,i%2==0?0x604321:0x6e4d27);
            Image icon=icons[i];if(icon!=null)c.img(icon,22+(148-icon.getWidth()/c.s)/2,y+(21-icon.getHeight()/c.s)/2);
            c.pcCenter(""+c.quests.local.book.combatTitles[i],211,y+5);c.pcCenter(known?""+online[i]:"--",273,y+5);
        }
        c.pcCenter(c.pcShort(error.length()>0?error:loading?"Đang tải thành tích Online...":!c.onlineAccount()?"Đăng nhập để xem số lần Online.":"Thống kê các trận đã hoàn tất.",279),160,199);
        c.img(c.ui.button(74,18),18,210);c.pcCenter("R: Tải lại",55,214);c.img(c.ui.button(80,18),217,210);c.pcCenter("A / 0: Đóng",257,214);
    }
}

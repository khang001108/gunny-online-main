import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Device-specific island artwork. Selection and touch share the same geometry. */
final class StudioLobbyArt {
    final PhoneCanvas c;
    int device=-1, selectedIndex=-1;
    Image bg, selected, selectedCaption;
    final Image[] captions=new Image[14];
    final Image[] normal=new Image[10];
    final int[] order=new int[10];
    boolean failed;
    StudioLobbyArt(PhoneCanvas canvas){c=canvas;}
    int profile(){return c.wideLayout!=null?2:c.s==1?0:1;}
    String prefix(){return "studio-"+StudioLobbyConfig.DEV[device]+"-";}
    void release(){bg=selected=selectedCaption=null;selectedIndex=-1;device=-1;failed=false;for(int i=0;i<10;i++)normal[i]=null;for(int i=0;i<captions.length;i++)captions[i]=null;}
    boolean ready(){
        int p=profile();if(device==p)return bg!=null&&!failed;
        release();device=p;
        try{
            bg=c.combatRoomArt(prefix()+"bg");if(bg==null){failed=true;return false;}
            for(int i=0;i<10;i++){
                order[i]=i;
                if(StudioLobbyConfig.VISIBLE[p][i]){normal[i]=c.combatRoomArt(prefix()+StudioLobbyConfig.IDS[i]+"-normal");if(normal[i]==null){release();device=p;failed=true;return false;}}
                int j=i;while(j>0&&StudioLobbyConfig.BOX[p][order[j-1]][6]>StudioLobbyConfig.BOX[p][order[j]][6]){int k=order[j];order[j]=order[j-1];order[j-1]=k;j--;}
            }
            return true;
        }catch(OutOfMemoryError low){release();device=p;failed=true;return false;}
    }
    boolean active(){return device==profile()&&bg!=null&&!failed;}
    int hit(int x,int y){if(!active())return -1;int px=x*c.s,py=y*c.s;
        for(int k=10;k>=0;k--){int i=k==10?selectedIndex:order[k];if(i<0||k!=10&&i==selectedIndex)continue;int a=StudioLobbyConfig.ACTION[i];int[] b=StudioLobbyConfig.BOX[device][i];if(a<0||!StudioLobbyConfig.VISIBLE[device][i])continue;
            if(i==selectedIndex&&selected!=null){int sx=b[0]+(b[2]-selected.getWidth())/2,sy=b[1]+b[3]-selected.getHeight();if(px>=sx&&py>=sy&&px<sx+selected.getWidth()&&py<sy+selected.getHeight())return a;}
            if(px>=b[0]&&py>=b[1]&&px<b[0]+b[2]&&py<b[1]+b[3])return a;
            if(StudioLobbyConfig.LABEL[device][i].length()!=0){Image im=i==selectedIndex&&selectedCaption!=null?selectedCaption:caption(a);if(im!=null){int lx=captionX(b,im),ly=captionY(b,im);if(px>=lx&&px<lx+im.getWidth()&&py>=ly&&py<ly+im.getHeight())return a;}}}
        return -1;
    }
    int center(int action,boolean horizontal){
        if(!active())return -1;
        for(int i=0;i<10;i++)if(StudioLobbyConfig.ACTION[i]==action&&normal[i]!=null){int[] b=StudioLobbyConfig.BOX[device][i];return horizontal?b[0]+b[2]/2:b[1]+b[3]/2;}
        return -1;
    }
    private Image caption(int action) {
        int k=action;
        if(captions[k]!=null)return captions[k];
        String id=action==2?"hall":action==5?"expedition":action==6?"ranking":action==7?"forge":action==HomeScreen.ARENA?"arena":action==HomeScreen.ACHIEVEMENT?"achievement":action==HomeScreen.QUEST?"quest":"server";
        Image im=c.combatRoomArt(prefix()+"label-"+id);
        return captions[k]=im;
    }
    private int captionX(int[] b,Image im){return Math.max(0,Math.min((device==0?320:640)-im.getWidth(),b[4]-im.getWidth()/2));}
    private int captionY(int[] b,Image im){return Math.max(0,Math.min((device==2?360:device==0?240:480)-im.getHeight(),b[5]));}
    private void drawCaption(int i,boolean focused) {
        int action=StudioLobbyConfig.ACTION[i];
        if(action<0||StudioLobbyConfig.LABEL[device][i].length()==0)return;
        Image im=caption(action);if(im==null)return;
        if(focused){if(selectedCaption==null)try{selectedCaption=NativeUi.fit(im,(im.getWidth()*6+2)/5,(im.getHeight()*6+2)/5,0);}catch(OutOfMemoryError low){}if(selectedCaption!=null)im=selectedCaption;}
        int[] b=StudioLobbyConfig.BOX[device][i];
        int x=captionX(b,im),y=captionY(b,im);
        c.g.drawImage(im,c.ox+x,c.oy+y,Graphics.TOP|Graphics.LEFT);
    }
    boolean draw(int focus){if(!ready())return false;
        c.g.drawImage(bg,c.ox,c.oy,Graphics.TOP|Graphics.LEFT);
        int si=-1;for(int i=0;i<10;i++)if(StudioLobbyConfig.ACTION[i]>=0&&StudioLobbyConfig.ACTION[i]==focus&&normal[i]!=null)si=i;
        if(si!=selectedIndex){selected=selectedCaption=null;selectedIndex=si;if(si>=0)try{selected=c.combatRoomArt(prefix()+StudioLobbyConfig.IDS[si]+"-selected");}catch(OutOfMemoryError low){selected=null;}}
        for(int k=0;k<10;k++){
            int i=order[k];if(normal[i]==null||(i==si&&selected!=null))continue;
            int[] b=StudioLobbyConfig.BOX[device][i];
            c.g.drawImage(normal[i],c.ox+b[0],c.oy+b[1],Graphics.TOP|Graphics.LEFT);
        }
        for(int k=0;k<10;k++){int i=order[k];if(normal[i]!=null&&i!=si)drawCaption(i,false);}
        // The highlighted sprite is pre-scaled at build time; anchor its feet
        // to the same plot and draw above neighbouring buildings.
        if(si>=0&&selected!=null){
            int[] b=StudioLobbyConfig.BOX[device][si];
            int dx=b[0]+(b[2]-selected.getWidth())/2,dy=b[1]+b[3]-selected.getHeight();
            c.g.drawImage(selected,c.ox+dx,c.oy+dy,Graphics.TOP|Graphics.LEFT);
        }
        if(si>=0)drawCaption(si,true);
        // Carry the old quest dock notification to the new notice-board house.
        if(c.mode==0&&normal[0]!=null){
            int color=c.quests.hasCompleted()?0x36d34a:(c.onlineAccount()?c.quests.onlineUnread:c.quests.offlineUnread)?0xf23e35:0;
            if(color!=0){int[] b=StudioLobbyConfig.BOX[device][0];int x=c.ox+b[0]+b[2]-7*c.s,y=c.oy+b[1]+2*c.s; if(si==0&&selected!=null){x=c.ox+b[0]+(b[2]+selected.getWidth())/2-7*c.s;y=c.oy+b[1]+b[3]-selected.getHeight()+2*c.s;}c.g.setColor(0x432719);c.g.fillArc(x,y,7*c.s,7*c.s,0,360);c.g.setColor(color);c.g.fillArc(x+c.s,y+c.s,5*c.s,5*c.s,0,360);}
        }
        return true;
    }
}

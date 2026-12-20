import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** One atlas per exported PC skill symbol, shared by all battle actors. */
final class PetSkillFx {
    final PetFullFx full=new PetFullFx();
    private static final String[] NAME={"petfx-001","petfx-018","petfx-032"};
    private static final int[] W={48,48,72}, H={42,36,60}, COUNT={18,54,15};
    private final Image[] atlas=new Image[3];
    private final int[] playing=new int[6], turn=new int[6],seenId=new int[6],seenTicks=new int[6];
    private final long[] start=new long[6];

    static int symbol(int id){
        if(id==65||id==66)return 0;
        if(id==86||id==87)return 1;
        if((id>=25&&id<=36)||(id>=40&&id<=43))return 2;
        return -1;
    }
    void clear(){
        full.clear();
        for(int i=0;i<3;i++)atlas[i]=null;
        for(int i=0;i<6;i++){playing[i]=-1;turn[i]=-1;seenId[i]=-1;seenTicks[i]=0;}
    }
    int warm(PhoneCanvas c,PetCombat.Data p,int budget){
        budget=full.warm(c,p,budget);
        // Online loading may have only the lobby species until the first snapshot.
        for(int j=0;j<(p==null?3:p.skills.length);j++){
            int i=p==null?j:symbol(p.skills[j]);
            if(i<0||atlas[i]!=null)continue;
            int bytes=6*((COUNT[i]+5)/6)*W[i]*H[i]*4*c.s*c.s;
            if(bytes>budget)continue;
            try{
                Image im=c.combatRoomArt(NAME[i]);
                if(im!=null&&im.getWidth()==6*W[i]*c.s&&im.getHeight()==((COUNT[i]+5)/6)*H[i]*c.s){
                    atlas[i]=im;budget-=bytes;
                }
            }catch(OutOfMemoryError low){return 0;}
        }
        return budget;
    }
    void observe(int actor,PetCombat.Data p,long now){
        full.observe(actor,p,now);
        int i=symbol(p.fx);
        boolean changed=turn[actor]!=p.usedTurn||seenId[actor]!=p.fx||p.fxTicks>seenTicks[actor];
        turn[actor]=p.usedTurn;seenId[actor]=p.fx;seenTicks[actor]=p.fxTicks;
        if(i<0||p.fxTicks<=0||!changed)return;
        playing[actor]=i;start[actor]=now;
    }
    void draw(PhoneCanvas c,int actor,int x,int y,long now){
        full.draw(c,actor,x,y,now);
        int i=playing[actor];
        if(i<0||atlas[i]==null)return;
        long age=now-start[actor];
        if(age<0||age>=2200){playing[actor]=-1;return;}
        int f=(int)age*(i==0?24:25)/1000;
        if(f>=COUNT[i]){playing[actor]=-1;return;}
        int w=W[i]*c.s,h=H[i]*c.s;
        c.g.drawRegion(atlas[i],(f%6)*w,(f/6)*h,w,h,0,c.ox+x*c.s-w/2,c.oy+(y-16)*c.s-h/2,Graphics.TOP|Graphics.LEFT);
    }
}

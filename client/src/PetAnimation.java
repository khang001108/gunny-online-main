import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/** Only one species, with at most one atlas page per action in RAM. */
final class PetAnimation {
    final PetFullAnimation full=new PetFullAnimation();int level=1;
    boolean extended(int pet){return pet>=4||level>=40;}
    int movie(int pet){return Integer.parseInt(PetFullCatalog.MOVIES[pet][PetPcCatalog.form(level)].substring(3))-1;}
    void level(int value){level=value;}
    private final Image[] pages = new Image[3];
    private final int[] ids = {-1,-1,-1};
    private final boolean[] failed = new boolean[3];
    private int species = -1, density;
    private Image[][] warm;
    void clear() {
        full.clear();species=-1; density=0;
        warm=null;
        for(int a=0;a<3;a++){pages[a]=null;ids[a]=-1;failed[a]=false;}
    }
    void releaseAttack(){if(warm==null){pages[2]=null;ids[2]=-1;}}
    private void select(PhoneCanvas c,int pet){if(species!=pet||density!=c.s){clear();species=pet;density=c.s;}}
    private Image page(PhoneCanvas c,int pet,int action,int index){
        select(c,pet);
        if(warm!=null&&index<warm[action].length&&warm[action][index]!=null)return warm[action][index];
        if(failed[action])return null;
        if(ids[action]==index)return pages[action];
        pages[action]=null;ids[action]=index;
        try {pages[action]=c.combatRoomArt("petani-"+pet+"-"+action+"-"+index);}
        catch(OutOfMemoryError low){failed[action]=true;}
        if(pages[action]==null)failed[action]=true;
        return pages[action];
    }
    void prepare(PhoneCanvas c,int pet){
        if(extended(pet)){full.prepare(c,movie(pet));return;}
        if(pet<0||pet>=PetAnimationData.FRAMES.length)return;
        page(c,pet,0,PetAnimationData.FRAMES[pet][0][0][0]);
    }
    int preload(PhoneCanvas c,int pet,int budget){
        if(extended(pet))return full.preload(c,movie(pet),budget,7|(1<<PetFullTimings.attackAction(movie(pet))));
        prepare(c,pet);if(warm!=null)return 0;
        Image[][] loaded=new Image[3][];int used=0;
        try{for(int a=0;a<3;a++){
            int max=0;int[][] frames=PetAnimationData.FRAMES[pet][a];for(int f=0;f<frames.length;f++)max=Math.max(max,frames[f][0]);loaded[a]=new Image[max+1];
            for(int n=0;n<=max;n++){Image im=c.combatRoomArt("petani-"+pet+"-"+a+"-"+n);if(im==null)return 0;int bytes=im.getWidth()*im.getHeight()*4;if(bytes>budget-used)return 0;loaded[a][n]=im;used+=bytes;}
        }}catch(OutOfMemoryError low){return 0;}
        warm=loaded;return used;
    }
    boolean draw(PhoneCanvas c,int pet,int action,long age,boolean loop,int x,int y,boolean mirror){
        if(extended(pet))return full.draw(c,movie(pet),action==2?PetFullTimings.attackAction(movie(pet)):action,age,loop,x,y,mirror);
        int f=PetAnimationData.frame(pet,action,age,loop);if(f<0)return false;
        int[] r=PetAnimationData.FRAMES[pet][action][f];
        Image im=page(c,pet,action,r[0]);if(im==null)return false;
        int s=c.s,dx=mirror?-r[5]-r[3]:r[5];
        if((r[1]+r[3])*s>im.getWidth()||(r[2]+r[4])*s>im.getHeight())return false;
        c.g.drawRegion(im,r[1]*s,r[2]*s,r[3]*s,r[4]*s,mirror?Sprite.TRANS_MIRROR:Sprite.TRANS_NONE,
                c.ox+(x+dx)*s,c.oy+(y+r[6])*s,Graphics.TOP|Graphics.LEFT);
        return true;
    }
}

import javax.microedition.lcdui.Image;
/** Fixed V4 frame, original rear/front layers and calibrated back joint. */
final class AshaWingArt {
    static final int[][] OFFSET={{-13,-28,-18,-30},{-32,-28,-35,-26},{-32,-28,-35,-26},{-38,-39,-42,-37},{-14,-27,-21,-27},{-38,-39,-42,-37}};
    final PhoneCanvas c;
    final Image[][] layers=new Image[6][2];
    AshaWingArt(PhoneCanvas c){this.c=c;}
    void clear(){for(int w=0;w<6;w++)for(int l=0;l<2;l++)layers[w][l]=null;}
    void prepare(int wing){for(int l=0;l<2;l++)if(layers[wing][l]==null)try{layers[wing][l]=c.combatRoomArt("asha-wing-"+wing+"-"+l);}catch(OutOfMemoryError low){}}
    void draw(int wing,int layer,int face,int x,int y){
        Image a=layers[wing][layer];if(a==null)return;
        int w=a.getWidth(),h=a.getHeight(),dx=OFFSET[wing][layer*2],dy=OFFSET[wing][layer*2+1];
        c.part(a,0,0,w,h,x+(face<0?-dx-w:dx),y+dy,face<0);
    }
}

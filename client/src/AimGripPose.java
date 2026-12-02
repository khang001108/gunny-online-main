/** HF71: shared logical-pixel geometry for a two-handed aiming pose. No physics changes. */
final class AimGripPose {
    static boolean applies(int weapon) {return weapon==9||weapon==11||weapon==12||weapon==17;}
    static int direction(int face,int worldAngle) {return Battle.cos(worldAngle)<0?-face:face;}
    static int elevation(int angle) {
        angle%=360;if(angle>180)angle-=360;if(angle< -180)angle+=360;
        if(angle>90)return 180-angle;if(angle< -90)return -180-angle;return angle;
    }
    static int frame(int angle) {return (Math.abs(elevation(angle))*12+45)/90;}
    static int atlasFrame(int angle) {int f=frame(angle);return elevation(angle)<0&&f>0?12+f:f;}
    static int signedFrameAngle(int angle) {int a=(frame(angle)*90+6)/12;return elevation(angle)<0?-a:a;}
    static int lean(int face,int angle,int slope) {
        int direction=direction(face,angle);
        int desired=Battle.clamp(slope+direction*(elevation(angle)-direction*slope)/3,-30,30);
        return desired<0?-((-desired+2)/5*5):(desired+2)/5*5;
    }
    static int round(int value) {return value<0?-((-value+512)/1024):(value+512)/1024;}
    // Screen coordinates: +y down. Positive angle raises a right-facing barrel.
    static int rotateX(int x,int y,int a) {return round(x*Battle.cos(a)+y*Battle.sin(a));}
    static int rotateY(int x,int y,int a) {return round(-x*Battle.sin(a)+y*Battle.cos(a));}
    // Anchor offsets in the HF73 scaled zero-angle artwork; grip is below the barrel.
    static int rearX(int weapon) {return weapon==11?-7:0;}
    static int rearY(int weapon) {return weapon==11?1:weapon==12||weapon==17?0:2;}
    static int frontX(int weapon) {return weapon==11?0:weapon==17?6:7;}
    static int frontY(int weapon) {return weapon==11?0:weapon==17?-2:weapon==12?-3:0;}
    static int anchorX(int weapon,int direction,int a,int rear) {return rear-direction*rotateX(rearX(weapon),rearY(weapon),a);}
    static int anchorY(int weapon,int a,int rear) {return rear-rotateY(rearX(weapon),rearY(weapon),a);}
}

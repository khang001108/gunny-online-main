public final class AimGripPoseHF71Check {
    public static void main(String[] args){
        int checks=0;
        for(int w=0;w<20;w++)if(AimGripPose.applies(w))for(int face=-1;face<=1;face+=2)for(int angle=-180;angle<=180;angle++){
            int f=AimGripPose.atlasFrame(angle),a=AimGripPose.signedFrameAngle(angle),d=AimGripPose.direction(face,angle);
            if(f<0||f>=25||Math.abs(a-AimGripPose.elevation(angle))>4)throw new AssertionError("frame");
            for(int slope=-60;slope<=60;slope+=10){
                int lean=AimGripPose.lean(face,angle,slope);
                if(Math.abs(lean)>30||lean%5!=0)throw new AssertionError("lean");
                int rx=AimGripPose.rotateX(-2*d,-7,lean),ry=AimGripPose.rotateY(-2*d,-7,lean);
                int wx=AimGripPose.anchorX(w,d,a,rx),wy=AimGripPose.anchorY(w,a,ry);
                if(wx+d*AimGripPose.rotateX(AimGripPose.rearX(w),AimGripPose.rearY(w),a)!=rx||wy+AimGripPose.rotateY(AimGripPose.rearX(w),AimGripPose.rearY(w),a)!=ry)throw new AssertionError("grip detached");
                checks++;
            }
        }
        if(AimGripPose.atlasFrame(-90)!=24||AimGripPose.atlasFrame(90)!=12||AimGripPose.atlasFrame(108)!=10)throw new AssertionError("direction examples");
        System.out.println("HF71 geometry: "+checks+" cases passed");
    }
}

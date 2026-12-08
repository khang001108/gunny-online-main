/** Default E6 settings; build_pak.py writes a profile-specific copy into generated sources. */
final class PakProfile {
 static final String ID="e6",LABEL="E6",DATA_FOLDER="GunnyE6PAK";
 static final int SCALE=2,WIDTH=640,HEIGHT=480;
 static final int IMAGE_BUDGET=1024*1024,IMAGE_SLOTS=96,IMAGE_MAX=192*1024;
 static final int FRAME_BUDGET=1024*1024,FRAME_SLOTS=256,FRAME_MAX=96*1024;
 static final int SLOPE_BUDGET=384*1024,SLOPE_SLOTS=48;
 static final int READERS=4,READ_BUFFER=16384;
}

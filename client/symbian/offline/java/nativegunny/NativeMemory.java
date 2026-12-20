package nativegunny;
/** Native pixels do not count toward the Java collector's allocation trigger. */
public final class NativeMemory {
    private static boolean collecting;
    public static void check(){
        if(collecting||Host.command(90,0,0,0,0,0,0,0,0,null)==0)return;
        collecting=true;
        try{Host.command(91,0,0,0,0,0,0,0,0,null);System.gc();System.runFinalization();}
        finally{collecting=false;}
    }
}

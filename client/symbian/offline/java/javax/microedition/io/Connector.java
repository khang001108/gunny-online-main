package javax.microedition.io;
public final class Connector {
    public static final int READ=1,WRITE=2,READ_WRITE=3;
    public static Connection open(String s)throws java.io.IOException{return open(s,3,true);}public static Connection open(String s,int m)throws java.io.IOException{return open(s,m,true);}
    public static Connection open(String s,int m,boolean t)throws java.io.IOException{if(s==null)throw new IllegalArgumentException();if(s.startsWith("socket://"))return new nativegunny.Socket(s);throw new java.io.IOException("Native game uses socket://host:port");}
}

package nativegunny;
import java.io.*;
import javax.microedition.io.*;
/** Original framed game protocol over native BSD/Winsock streams. */
public final class Socket implements SocketConnection {
    private final int handle;private volatile boolean closed;
    public Socket(String endpoint)throws IOException {handle=Host.command(70,30000,0,0,0,0,0,0,0,endpoint);if(handle<0)throw problem();}
    private static IOException problem(){return new IOException(Host.text(70,0,""));}
    private void check()throws IOException{if(closed)throw new IOException("TCP connection closed");}
    public InputStream openInputStream()throws IOException {check();return new InputStream(){
        private final byte[] one=new byte[1];
        public int read()throws IOException{int n=read(one,0,1);return n<0?-1:one[0]&255;}
        public int read(byte[] b,int off,int len)throws IOException{check();if(b==null)throw new NullPointerException();if(off<0||len<0||off>b.length-len)throw new IndexOutOfBoundsException();int n=Host.call(71,new int[]{handle,off,len},b,null,null);if(n< -1)throw problem();return n;}
        public int available()throws IOException{check();return 0;}
        public void close(){Socket.this.close();}
    };}
    public DataInputStream openDataInputStream()throws IOException{return new DataInputStream(openInputStream());}
    public OutputStream openOutputStream()throws IOException {check();return new OutputStream(){
        private final byte[] one=new byte[1];
        public void write(int b)throws IOException{one[0]=(byte)b;write(one,0,1);}
        public void write(byte[] b,int off,int len)throws IOException{check();if(b==null)throw new NullPointerException();if(off<0||len<0||off>b.length-len)throw new IndexOutOfBoundsException();if(Host.call(72,new int[]{handle,off,len},b,null,null)!=len)throw problem();}
        public void close(){Socket.this.close();}
    };}
    public DataOutputStream openDataOutputStream()throws IOException{return new DataOutputStream(openOutputStream());}
    public void setSocketOption(byte option,int value)throws IOException{check();if(Host.command(74,handle,option,value,0,0,0,0,0,null)<0)throw problem();}
    public synchronized void close(){if(!closed){closed=true;Host.command(73,handle,0,0,0,0,0,0,0,null);}}
    protected void finalize(){close();}
}

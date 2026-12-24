package nativegunny;

import java.io.*;

/** Native ABI only. These classes are compiled to C; no bytecode VM is shipped. */
public final class Host {
    private static native int invoke(int op,int[] args,byte[] bytes,int[] pixels,String text);
    // Ordered draw stream: no per-glyph native transition. Reads, image lifetime
    // changes and pixel uploads are barriers, including calls from finalizers.
    private static final class Context {
        int[] drawStream,lastState;Object[] keep;int drawUsed=1,kept;
        final int[] commandArgs=new int[8];boolean commandBusy,stateKnown;
        void drawing(){if(drawStream==null){drawStream=new int[16384];lastState=new int[8];keep=new Object[2048];}}
    }
    private static final ThreadLocal contexts=new ThreadLocal(){protected Object initialValue(){return new Context();}};
    public static void keep(Object image){if(image==null)return;Context c=(Context)contexts.get();c.drawing();if(c.kept>0&&c.keep[c.kept-1]==image)return;if(c.kept==c.keep.length)flush();c.keep[c.kept++]=image;}
    public static void flush(){
        Context c=(Context)contexts.get();
        if(c.drawUsed>1){c.drawStream[0]=c.drawUsed;invoke(34,c.drawStream,null,null,null);c.drawUsed=1;c.stateKnown=false;}
        while(c.kept>0)c.keep[--c.kept]=null;
    }
    public static int call(int op,int[] args,byte[] bytes,int[] pixels,String text){
        if(text==null&&bytes==null&&pixels==null&&(op>=20&&op<=29||op==32)){
            Context c=(Context)contexts.get();c.drawing();int n=args.length;
            if(c.drawUsed+n+12>c.drawStream.length)flush();
            if(op==20){boolean same=c.stateKnown;for(int i=0;i<8;i++)if(c.lastState[i]!=args[i])same=false;
                if(same)return 0;for(int i=0;i<8;i++)c.lastState[i]=args[i];c.stateKnown=true;}
            else if(!c.stateKnown){c.drawStream[c.drawUsed++]=20;c.drawStream[c.drawUsed++]=8;System.arraycopy(c.lastState,0,c.drawStream,c.drawUsed,8);c.drawUsed+=8;c.stateKnown=true;}
            c.drawStream[c.drawUsed++]=op;c.drawStream[c.drawUsed++]=n;
            System.arraycopy(args,0,c.drawStream,c.drawUsed,n);c.drawUsed+=n;return 0;
        }
        flush();return invoke(op,args,bytes,pixels,text);
    }
    public static native String text(int op,int handle,String value);
    public static native void loop();
    public static int command(int op,int a,int b,int c,int d,int e,int f,int g,int h,String text){
        Context ctx=(Context)contexts.get();if(ctx.commandBusy)return call(op,new int[]{a,b,c,d,e,f,g,h},null,null,text);
        ctx.commandBusy=true;int[] commandArgs=ctx.commandArgs;
        try{commandArgs[0]=a;commandArgs[1]=b;commandArgs[2]=c;commandArgs[3]=d;commandArgs[4]=e;commandArgs[5]=f;commandArgs[6]=g;commandArgs[7]=h;
            return call(op,commandArgs,null,null,text);
        }finally{ctx.commandBusy=false;}
    }
    public static InputStream resource(String path){
        int h=command(1,0,0,0,0,0,0,0,0,path);
        return h<0?null:new Resource(h);
    }
    public static final class Resource extends InputStream {
        public final int handle; public int position; private boolean closed;private byte[] buffer;private int cursor,limit;
        public Resource(int h){handle=h;}
        private int refill()throws IOException{
            if(buffer==null)buffer=new byte[4096];
            int n=call(2,new int[]{handle,0,buffer.length,position},buffer,null,null);
            if(n< -1)throw new IOException("Read failed");cursor=0;limit=Math.max(0,n);return n;
        }
        public int read() throws IOException {if(closed)throw new IOException("Closed resource");if(cursor==limit&&refill()<0)return -1;position++;return buffer[cursor++]&255;}
        public int read(byte[] b,int off,int len)throws IOException{
            if(closed)throw new IOException("Closed resource");
            if(b==null)throw new NullPointerException();
            if(off<0||len<0||off>b.length-len)throw new IndexOutOfBoundsException();
            if(len==0)return 0;
            if(cursor==limit&&refill()<0)return -1;
            int n=Math.min(len,limit-cursor);System.arraycopy(buffer,cursor,b,off,n);cursor+=n;position+=n;return n;
        }
        public long skip(long n)throws IOException{
            if(closed)throw new IOException("Closed resource");
            int count=(int)Math.min(available(),Math.max(0,n));int buffered=limit-cursor;
            if(count<=buffered)cursor+=count;else cursor=limit=0;
            position+=count;return count;
        }
        public int available(){return Math.max(0,command(5,handle,position,0,0,0,0,0,0,null));}
        public void close(){if(!closed){command(4,handle,0,0,0,0,0,0,0,null);closed=true;}}
        protected void finalize(){close();}
    }
    public static final class Data extends DataInputStream {
        public final InputStream source;
        public Data(InputStream in){super(in);source=in;}
    }
}

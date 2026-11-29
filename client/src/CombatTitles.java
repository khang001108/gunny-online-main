import java.io.*;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;

/** Bounded presentation: Online titles come from server snapshots; isolated practice uses its own observer. */
final class CombatTitles {
    static final int MAGIC=0x46544331,DURATION=1500,CAPACITY=128;
    final PhoneCanvas c;
    final Image[] art=new Image[6];
    final byte[] queue=new byte[CAPACITY];
    final String[] names=new String[CAPACITY];
    final int[] ids=new int[16],ticks=new int[16],actors=new int[16],titles=new int[16];
    int stream=-1,seen,head,size,loads;
    long started;
    CombatTitles(PhoneCanvas canvas){c=canvas;}
    void prepare()throws IOException {
        for(int i=0;i<art.length;i++)if(art[i]==null){art[i]=Image.createImage("/combat-title-"+(i+1)+".png");loads++;}
    }
    void clearQueue(){for(int i=0;i<names.length;i++)names[i]=null;head=size=0;started=0;}
    void release(){clearQueue();stream=-1;seen=0;for(int i=0;i<art.length;i++)art[i]=null;}
    void read(DataInputStream in)throws IOException {
        // Old snapshots end here. The extension is the last field of a bounded frame/reply.
        if(in.available()==0)return;
        if(in.available()<17||in.readInt()!=MAGIC)throw new IOException("Sai dữ liệu danh hiệu");
        int incoming=in.readInt(),now=in.readInt(),latest=in.readInt(),n=in.readUnsignedByte();
        if(incoming<0||now<0||latest<0||n>16||n>latest||in.available()<n*10)throw new IOException("Sai hàng đợi danh hiệu");
        int previous=latest-n;
        for(int i=0;i<n;i++){
            ids[i]=in.readInt();ticks[i]=in.readInt();actors[i]=in.readUnsignedByte();titles[i]=in.readUnsignedByte();
            if(ids[i]!=previous+1||ids[i]>latest||ticks[i]<0||ticks[i]>now||actors[i]>=c.game.unitCount||titles[i]<1||titles[i]>6)throw new IOException("Sai danh hiệu chiến đấu");
            previous=ids[i];
        }
        if(incoming<stream)return;
        boolean fresh=incoming!=stream;
        if(fresh){clearQueue();stream=incoming;seen=0;}
        if(latest<=seen)return;
        for(int i=0;i<n;i++)if(ids[i]>seen&&(!fresh||now-ticks[i]<=45)){
            if(size==CAPACITY){names[head]=null;head=(head+1)%CAPACITY;size--;started=0;}
            int slot=(head+size)%CAPACITY;queue[slot]=(byte)titles[i];names[slot]=c.actorName(actors[i]);size++;
        }
        seen=latest;
    }
    void local(int actor,int title){if(c.onlineBattle()||title<1||title>6)return;if(size==CAPACITY){names[head]=null;head=(head+1)%CAPACITY;size--;started=0;}int slot=(head+size)%CAPACITY;queue[slot]=(byte)title;names[slot]=c.actorName(actor);size++;}
    void advance(long now){
        if(size==0){started=0;return;}
        if(started==0||now<started)started=now;
        if(now-started>=DURATION){names[head]=null;head=(head+1)%CAPACITY;size--;started=size==0?0:now;}
    }
    static int bannerX(int age,int width){
        int rest=312-width;
        if(age<250){int left=250-Math.max(0,age);return rest+(320-rest)*left*left/62500;}
        if(age>1250)return rest-312*Math.min(250,age-1250)/250;
        return rest;
    }
    void draw(long now){
        if(size==0||art[queue[head]-1]==null)return;
        advance(now);if(size==0)return;
        Image image=art[queue[head]-1];
        int x=bannerX((int)(now-started),image.getWidth()/c.s);
        c.all();c.pcCenter(names[head],x+image.getWidth()/(2*c.s),96);
        c.g.drawImage(image,c.ox+x*c.s,c.oy+109*c.s,Graphics.TOP|Graphics.LEFT);
    }
}

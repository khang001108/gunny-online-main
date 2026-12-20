import javax.microedition.lcdui.*;
import javax.microedition.rms.RecordStore;
/** Exercises native image transforms, clipping and durable storage in test profiles. */
final class NativeAdaptersCheck {
    static int checks;
    private static volatile int gcStage;
    private static volatile Throwable gcFailure;
    private static volatile Object gcPressure;
    static void ok(boolean value){if(!value)throw new IllegalStateException("Native adapter check "+checks);checks++;}
    static void run()throws Exception{
        NativeForms.check();
        int[] colors={0xff123456,0xffabcdef,0xff337799,0xffdd2222,0xff11aa44,0xff4455ee};
        Image source=Image.createRGBImage(colors,3,2,true);
        for(int tr=0;tr<8;tr++){
            Image image=Image.createImage(source,0,0,3,2,tr);int w=tr>=4?2:3,h=tr>=4?3:2;ok(image.getWidth()==w&&image.getHeight()==h);
            int[] actual=new int[w*h];image.getRGB(actual,0,w,0,0,w,h);
            for(int y=0;y<2;y++)for(int x=0;x<3;x++){
                int dx=x,dy=y;
                if(tr==1)dy=1-y;else if(tr==2)dx=2-x;else if(tr==3){dx=2-x;dy=1-y;}else if(tr==4){dx=y;dy=x;}else if(tr==5){dx=1-y;dy=x;}else if(tr==6){dx=y;dy=2-x;}else if(tr==7){dx=1-y;dy=2-x;}
                ok(actual[dy*w+dx]==colors[y*3+x]);
            }
        }
        Image target=Image.createImage(7,6);Graphics g=target.getGraphics();g.setColor(0x010203);g.fillRect(0,0,7,6);g.setClip(2,2,3,2);g.translate(1,1);g.drawImage(source,1,1,Graphics.LEFT|Graphics.TOP);
        int[] actual=new int[42];target.getRGB(actual,0,7,0,0,7,6);for(int y=0;y<6;y++)for(int x=0;x<7;x++)ok(actual[y*7+x]==(x>=2&&x<5&&y>=2&&y<4?colors[(y-2)*3+x-2]:0xff010203));
        g.translate(-1,-1);g.setClip(0,0,7,6);g.drawRGB(colors,3,-3,0,0,3,2,false);target.getRGB(actual,0,7,0,0,7,6);for(int y=0;y<2;y++)for(int x=0;x<3;x++)ok(actual[y*7+x]==colors[(1-y)*3+x]);
        // Queue rollover, alternating targets and a read barrier must retain
        // immediate MIDP ordering even though native draws are batched.
        Image other=Image.createImage(7,6);Graphics g2=other.getGraphics();
        for(int i=0;i<2200;i++){Graphics chosen=(i&1)==0?g:g2;chosen.setColor(i);chosen.fillRect(0,0,7,6);}
        target.getRGB(actual,0,7,0,0,7,6);for(int i=0;i<42;i++)ok(actual[i]==(0xff000000|2198));
        other.getRGB(actual,0,7,0,0,7,6);for(int i=0;i<42;i++)ok(actual[i]==(0xff000000|2199));
        RecordStore store=RecordStore.openRecordStore("native-adapter-test",true);byte[] bytes=new byte[1024];for(int i=0;i<bytes.length;i++)bytes[i]=(byte)(i*193+7);
        if(store.getNumRecords()==0)store.addRecord(bytes,0,bytes.length);else store.setRecord(1,bytes,0,bytes.length);store.closeRecordStore();
        store=RecordStore.openRecordStore("native-adapter-test",false);byte[] copy=store.getRecord(1);ok(copy.length==bytes.length);for(int i=0;i<bytes.length;i++)ok(copy[i]==bytes[i]);store.closeRecordStore();RecordStore.deleteRecordStore("native-adapter-test");
        parkedRoots();nativePixels();System.gc();System.out.println("NATIVE_ADAPTER_CHECK "+checks+" passed");
    }
    private static void nativePixels(){
        int before=nativegunny.Host.command(94,0,0,0,0,0,0,0,0,null);
        int[] pixels=new int[128*128];pixels[0]=0xff123456;
        // 64 MiB of native pixels, but only tiny Java handles: this previously
        // never triggered Java GC before the phone's native heap was exhausted.
        for(int i=0;i<1024;i++){
            Image image=Image.createRGBImage(pixels,128,128,true);
            ok(image.getWidth()==128);
            if((i&63)==63)ok(nativegunny.Host.command(94,0,0,0,0,0,0,0,0,null)-before<4*1024*1024);
        }
        nativegunny.Host.command(94,1,0,0,0,0,0,0,0,null);
        System.out.println("NATIVE_PIXEL_LIFETIME_CHECK 64 MiB churn bounded below 4 MiB passed");
    }
    // A sleeping mutator must retain its local references while another
    // thread collects. Also exercise start, sleep and join scheduler gates.
    private static void parkedRoots()throws Exception{
        gcStage=0;gcFailure=null;
        Thread worker=new Thread(new Runnable(){public void run(){try{
            byte[] retained=new byte[65536];for(int i=0;i<retained.length;i++)retained[i]=(byte)(i*37+19);
            for(int round=0;round<8;round++){
                gcStage=round*2+1;
                while(gcStage==round*2+1)Thread.sleep(1);
                for(int i=0;i<retained.length;i++)if(retained[i]!=(byte)(i*37+19))throw new IllegalStateException("Parked GC root corrupted");
            }
        }catch(Throwable failure){gcFailure=failure;gcStage=-1;}}});
        worker.start();
        for(int round=0;round<8;round++){
            while(gcStage!=round*2+1){if(gcFailure!=null)throw new RuntimeException(gcFailure.toString());Thread.sleep(1);}
            for(int i=0;i<64;i++){byte[] pressure=new byte[32768];pressure[0]=(byte)i;gcPressure=pressure;}
            System.gc();gcStage=round*2+2;
        }
        worker.join();gcPressure=null;ok(gcFailure==null);
        for(int iteration=0;iteration<16;iteration++){
            Thread recycled=new Thread(new Runnable(){public void run(){try{
                byte[] local=new byte[1024];local[0]=37;Thread.sleep(1);
                if(local[0]!=37)throw new IllegalStateException("Reused thread root corrupted");
            }catch(Throwable failure){gcFailure=failure;}}});
            recycled.start();recycled.join();ok(gcFailure==null);System.gc();
        }
        System.out.println("NATIVE_GC_PARKED_ROOT_CHECK passed 8 collections, 16 MiB churn, 16 recycled tasks");
    }
    static void paintCheck(Graphics screen){
        Image expected=Image.createImage(nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);Graphics reference=expected.getGraphics();
        int[] colors=new int[1030*29];for(int i=0;i<colors.length;i++)colors[i]=0xff000000|((i*193+7)&0xffffff);
        Image paged=Image.createRGBImage(colors,1030,29,true);
        ok(nativegunny.Host.command(39,paged.handle,0,0,0,0,0,0,0,null)==0);
        int[] strip=new int[23*21];paged.getRGB(strip,0,23,507,3,23,21);
        for(int y=0;y<21;y++)for(int x=0;x<23;x++)ok(strip[y*23+x]==colors[(y+3)*1030+x+507]);
        Image wide=Image.createRGBImage(colors,1030,29,false);
        int[] region={507,3,23,21};
        ok(nativegunny.Host.call(35,new int[]{wide.handle},null,region,null)==1);
        ok(nativegunny.Host.call(35,new int[]{wide.handle},null,region,null)==1);
        fixture(screen,wide,colors);fixture(reference,wide,colors);
        nativegunny.Host.flush();
        ok(nativegunny.Host.command(96,expected.handle,0,0,0,0,0,0,0,null)==0);
        System.out.println("NATIVE_GPU_PIXEL_CHECK passed "+nativegunny.Platform.WIDTH*nativegunny.Platform.HEIGHT+" pixels");
        try{effectPixels(screen);powPixels(screen);preparationBoundary();}catch(Exception error){throw new RuntimeException(error.toString());}
    }
    static void preparationBoundary()throws Exception{
        Image old=Image.createImage("/hud-pow-aura.png");
        ok(nativegunny.Host.call(35,new int[]{old.handle},null,new int[]{0,0,16,16},null)>0);
        nativegunny.Host.command(36,0,0,0,0,0,0,0,0,null);
        nativegunny.Host.command(86,old.handle,0,0,0,0,0,0,0,null);
        int before=nativegunny.Host.command(87,0,0,0,0,0,0,0,0,null);
        ok(nativegunny.Host.command(37,0,0,0,0,0,0,0,0,null)==0);
        ok(nativegunny.Host.command(87,0,0,0,0,0,0,0,0,null)==before);
        ok(old.getWidth()>0);nativegunny.Host.command(38,0,0,0,0,0,0,0,0,null);
        System.out.println("NATIVE_PRELOAD_BOUNDARY_CHECK passed: retained prior-match PNG is not decoded or warmed in the next match");
    }
    static void powPixels(Graphics g)throws Exception{
        int w=nativegunny.Platform.WIDTH,h=nativegunny.Platform.HEIGHT;
        if(nativegunny.Host.command(89,w,h,0,0,0,0,0,0,null)==0)return;
        int[] source=new int[w*h],out=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)source[y*w+x]=0xff000000|((x*17+y*7)&255)<<16|((x*3+y*11)&255)<<8|((x+y*19)&255);
        Image scene=Image.createRGBImage(source,w,h,false),expected=Image.createImage(w,h);Graphics ref=expected.getGraphics();
        g.reset();g.drawImage(scene,0,0,0);nativegunny.Host.flush();int fx=w*3/4,fy=h/3;
        for(int phase=0;phase<=12;phase++){
            int dark=phase*205/12,zoom=1024+phase*1024/12,left=Battle.clamp(fx-200*1024/zoom,0,w-w*1024/zoom),top=Battle.clamp(fy-266*1024/zoom,0,h-h*1024/zoom);
            ok(nativegunny.Host.command(88,phase==0?1:0,phase,dark,fx,fy,left,top,0,null)==1);
            for(int y=0;y<h;y++){int sy=top+y*1024/zoom,dy=(sy-fy)/2;
                for(int x=0;x<w;x++){int sx=left+x*1024/zoom,dx=(sx-fx)/2,d=dx*dx+dy*dy,factor=d>=1600?255-dark:255-dark+dark*(1600-Math.max(400,d))/1200,c=source[sy*w+sx];
                    out[y*w+x]=0xff000000|(((c>>>16)&255)*factor/255)<<16|(((c>>>8)&255)*factor/255)<<8|(c&255)*factor/255;
                }
            }
            ref.drawRGB(out,0,w,0,0,w,h,false);nativegunny.Host.flush();ok(nativegunny.Host.command(96,expected.handle,0,0,0,0,0,0,0,null)==0);
        }
        System.out.println("NATIVE_POW_GPU_CHECK passed 13 zoom/shade phases, exact original RGB pixels");
    }
    static void effectPixels(Graphics g)throws Exception{
        nativegunny.Host.Data in=new nativegunny.Host.Data(nativegunny.Host.resource("/weapon-combat-19.dat"));
        int[] ids=new int[8];Image fx;int[] rects=new int[32];
        try{ok(in.readInt()==0x47574331&&in.readUnsignedByte()==8);
            for(int s=0;s<8;s++){int count=in.readUnsignedShort();for(int i=0;i<count;i++){int id=in.readUnsignedShort();if(i==Math.min(10,count-1))ids[s]=id;}}
            int count=in.readUnsignedShort();for(int i=0;i<count;i++){int[] r=new int[6];for(int j=0;j<6;j++)r[j]=in.readShort();for(int k=0;k<8;k++)if(i==ids[k])for(int j=0;j<4;j++)rects[k*4+j]=r[j]*nativegunny.Platform.SCALE;}
            fx=Image.createImage(in);
        }finally{in.close();}
        effectScene(g,fx,rects);nativegunny.Host.flush();
        if(nativegunny.Platform.WIDTH==320){
            Image reference=Image.createImage(nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);effectScene(reference.getGraphics(),fx,rects);nativegunny.Host.flush();
            ok(nativegunny.Host.command(96,reference.handle,0,0,0,0,0,0,0,null)==0);
            System.out.println("NATIVE_CPU_ALPHA_REFERENCE_CHECK passed: native sprites match legacy rasterizer");
        }
        ok(nativegunny.Host.command(93,0,0,0,0,0,0,0,0,null)==0);
        ok(nativegunny.Host.call(35,new int[]{fx.handle},null,rects,null)>0);
        effectScene(g,fx,rects);nativegunny.Host.flush();ok(nativegunny.Host.command(92,0,0,0,0,0,0,0,0,null)==0);
        ok(nativegunny.Host.command(93,0,0,0,0,0,0,0,0,null)==0);
        nativegunny.Host.command(86,fx.handle,0,0,0,0,0,0,0,null);
        int decodes=nativegunny.Host.command(87,0,0,0,0,0,0,0,0,null);
        effectScene(g,fx,rects);nativegunny.Host.flush();
        ok(nativegunny.Host.command(92,0,0,0,0,0,0,0,0,null)==0);
        ok(nativegunny.Host.command(87,0,0,0,0,0,0,0,0,null)==decodes);
        System.out.println("NATIVE_PREPARED_EVICTION_CHECK passed: identical pixels and zero PNG decodes after CPU/GPU eviction");
        System.out.println("NATIVE_EFFECT_PIXEL_CHECK passed "+nativegunny.Platform.WIDTH*nativegunny.Platform.HEIGHT+" RGBA pixels, original Minotaure normal/POW projectile, trail, held and impact RGBA");
    }
    static void effectScene(Graphics g,Image image,int[] rects){
        g.reset();g.setColor(0x345678);g.fillRect(0,0,nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);
        for(int k=0;k<8;k++)if(rects[k*4+2]>0&&rects[k*4+3]>0)g.drawRegion(image,rects[k*4],rects[k*4+1],rects[k*4+2],rects[k*4+3],k%4,(15+k%4*68)*nativegunny.Platform.SCALE,(45+k/4*95)*nativegunny.Platform.SCALE,0);
    }
    static void fixture(Graphics g,Image source,int[] colors){
        g.reset();g.setColor(0xffffff);g.fillRect(0,0,nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);
        for(int tr=0;tr<8;tr++){int x=tr%4*70,y=tr/4*40;g.setClip(6+x,8+y,30,30);g.drawRegion(source,507,3,23,21,tr,5+x,7+y,0);}
        g.setClip(0,0,nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);g.setColor(0x123456);
        g.drawLine(7,67,177,67);g.drawLine(7,70,19,101);g.drawLine(176,103,7,80);
        for(int i=0;i<2;i++){int x=20+i*200;g.fillArc(x,130,31,27,0,360);g.drawArc(x+40,130,31,27,30,220);g.fillRoundRect(x,180,31,27,12,8);g.drawRoundRect(x+40,180,31,27,12,8);g.fillTriangle(x,240,x+25,217,x+43,244);}
        Image mutable=Image.createImage(20,20);Graphics edit=mutable.getGraphics();edit.setColor(0xee3377);edit.fillRect(0,0,20,20);g.drawImage(mutable,30,300,0);
        edit.setColor(0x22bb44);edit.fillRect(0,0,20,20);g.drawImage(mutable,60,300,0);
        g.drawRGB(colors,0,1030,450,300,17,7,true);g.drawRGB(colors,6*1030,-1030,480,300,17,7,true);
        Image pages=Image.createImage(1030,20);Graphics pg=pages.getGraphics();pg.setColor(0xaa2244);pg.fillRect(0,0,1030,20);g.drawRegion(pages,501,0,30,20,0,30,350,0);
        pg.setClip(513,0,4,20);pg.setColor(0x22aa77);pg.fillRect(0,0,1030,20);g.drawRegion(pages,501,0,30,20,0,80,350,0);
    }
}

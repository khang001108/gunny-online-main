import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Native art, authoritative transport, sequential 1500ms rendering and handset heaps. */
public final class UiCombatTitlesCheck {
    static int checks;
    static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    static byte[] events(int stream,int tick,int latest,int first,int... titles)throws Exception {
        var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
        out.writeInt(CombatTitles.MAGIC);out.writeInt(stream);out.writeInt(tick);out.writeInt(latest);out.writeByte(titles.length);
        for(int i=0;i<titles.length;i++){out.writeInt(first+i);out.writeInt(tick);out.writeByte(0);out.writeByte(titles[i]);}
        return bytes.toByteArray();
    }
    static void read(CombatTitles c,byte[] bytes)throws Exception {c.read(new DataInputStream(new ByteArrayInputStream(bytes)));}
    static void screenshot(PhoneCanvas c,String name)throws Exception {
        var image=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.paint(image.getGraphics());
        int w=image.getWidth(),h=image.getHeight();int[] pixels=new int[w*h];image.getRGB(pixels,0,w,0,0,w,h);
        var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);
        var target=Path.of("client/build/combat-titles-review",name+"-"+w+".png");Files.createDirectories(target.getParent());javax.imageio.ImageIO.write(png,"png",target.toFile());
    }
    static javax.microedition.lcdui.Image hud(PhoneCanvas c){
        var image=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=image.getGraphics();c.ox=c.oy=0;
        c.g.setColor(0x17232e);c.g.fillRect(0,0,image.getWidth(),image.getHeight());c.drawHud();return image;
    }
    static boolean empty(PhoneCanvas c,javax.microedition.lcdui.Image image,int x,int y,int w,int h){
        int[] pixels=new int[w*h*c.s*c.s];image.getRGB(pixels,0,w*c.s,x*c.s,y*c.s,w*c.s,h*c.s);
        for(int pixel:pixels)if((pixel&0xffffff)!=0x17232e)return false;return true;
    }
    static void hiddenHud(PhoneCanvas c,String state){
        ok(!c.battleControlsVisible(),state+" hides controls");var image=hud(c);
        ok(empty(c,image,296,50,24,135),state+" hides buff column");
        ok(empty(c,image,184,170,87,24),state+" hides three items");
        // The committed merged HUD leaves Camera below the dial and hides local HP with controls.
        int cameraRight=Math.max(40,c.textWidth("Camera")+12);
        ok(empty(c,image,0,205,208,21)&&empty(c,image,cameraRight,226,208-cameraRight,14),state+" hides angle/power frames");
        ok(!empty(c,image,0,226,40,14),state+" retains Camera access");
        ok(empty(c,image,280,188,34,44),state+" hides BPOW button");
        ok(empty(c,image,46,189,138,25),state+" hides used buff history");
        ok(empty(c,image,208,212,62,25),state+" hides local HP/energy with controls");
    }
    static void presentation(PhoneCanvas c)throws Exception {
        var b=c.game;b.usedPropCount=2;b.usedPropHistory[0]=0;b.usedPropHistory[1]=2;
        ok(c.battleControlsVisible(),"Own aiming turn shows controls");var image=hud(c);
        ok(!empty(c,image,296,50,24,135)&&!empty(c,image,184,170,87,24)&&!empty(c,image,0,205,208,35),"Own turn draws buffs/items/shot frame");
        b.charge();ok(c.battleControlsVisible(),"Charging keeps controls visible");b.fire();hiddenHud(c,"Shot just released");
        b.bursts=0;b.ballCount=1;b.balls[0]=new Battle.Ball();hiddenHud(c,"Projectile flight");
        b.ballCount=0;b.settle=24;hiddenHud(c,"Explosion settling");b.settle=0;b.pendingNext=true;hiddenHud(c,"Awaiting next turn");
        b.pendingNext=false;b.active=1;hiddenHud(c,"Enemy aiming turn");
        b.active=0;c.powShotPending=true;hiddenHud(c,"BPOW cut-in");c.powShotPending=false;
        b.units[0].frozen=2;hiddenHud(c,"Frozen turn");b.units[0].frozen=0;
        ok(c.battleControlsVisible()&&b.usedPropCount==2&&b.usedPropHistory[1]==2,"Own controls restore without clearing buffs");
        var n=c.net;n.inBattle=true;n.phase=1;n.controls[0]=true;
        ok(c.battleControlsVisible(),"Online local turn restores controls");n.controls[0]=false;hiddenHud(c,"Online enemy turn");n.controls[0]=true;
        n.chunks.waitingForNext=true;hiddenHud(c,"Network playback wait");n.chunks.waitingForNext=false;
        n.phase=3;hiddenHud(c,"Loading barrier");n.phase=1;c.mode=5;hiddenHud(c,"Result title playback");
        c.mode=1;n.inBattle=false;b.usedPropCount=0;
        int last=CombatTitles.bannerX(0,176);
        ok(last==320,"Banner starts at right screen edge");
        for(int age=1;age<1500;age++){int x=CombatTitles.bannerX(age,176);ok(x<=last,"Banner never reverses direction");last=x;}
        ok(CombatTitles.bannerX(250,176)==136&&CombatTitles.bannerX(1250,176)==136,"Banner rests on right with eight-pixel margin");
        ok(CombatTitles.bannerX(1500,176)==-176,"Banner exits past left edge");
    }
    static void queue(PhoneCanvas c)throws Exception {
        var f=c.combatTitles;read(f,events(100000,10,6,1,1,2,3,4,5,6));
        ok(f.size==6,"All simultaneous server titles queued");read(f,events(100000,10,6,1,1,2,3,4,5,6));ok(f.size==6,"Duplicate snapshots do not repeat");
        read(f,events(100000,9,2,1,1,2));ok(f.size==6&&f.seen==6,"Older snapshot cannot rewind queue");
        f.advance(1000);f.advance(2499);ok(f.size==6&&f.queue[f.head]==1,"Title lasts full 1499ms");
        f.advance(2500);ok(f.size==5&&f.queue[f.head]==2&&f.started==2500,"Exactly 1500ms advances to second title");
        f.advance(3999);ok(f.size==5,"Second title gets its own full duration");
        f.advance(4000);ok(f.size==4&&f.queue[f.head]==3,"Sequential order preserved");
        f.advance(100000);ok(f.size==3,"A render stall does not discard unseen titles");
        f.advance(500);ok(f.started==500&&f.size==3,"Backward wall clock is safe");
        var malformed=events(100000,12,7,7,7);int seen=f.seen,size=f.size;
        try{read(f,malformed);throw new AssertionError("Invalid title accepted");}catch(IOException expected){ok(f.seen==seen&&f.size==size,"Malformed packet does not mutate queue");}
        read(f,new byte[0]);ok(f.size==size,"Legacy snapshot without extension accepted");
        var stale=events(100001,0,1,1,1);stale[11]=100;read(f,stale);ok(f.size==0&&f.seen==1,"Reconnect skips stale historical title");
        read(f,events(100002,1,1,1,1));ok(f.size==1&&f.seen==1,"New match stream clears old queue");
        read(f,events(100001,1,1,1,1));ok(f.stream==100002&&f.size==1,"Old match cannot replace new stream");
        f.release();f.prepare();int loads=f.loads;
        for(int i=1;i<=6;i++){
            f.release();f.prepare();loads+=6;read(f,events(200000+i,1,1,1,i));f.started=System.currentTimeMillis()-500;
            screenshot(c,"title-"+i);ok(f.art[i-1].getWidth()==176*c.s,"Handset title is prescaled, no runtime resizing");
            ok(f.size==1,"Paint retains active title");
        }
        var image=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);var graphics=image.getGraphics();
        long start=System.nanoTime();for(int i=0;i<250;i++){f.started=System.currentTimeMillis()-500;c.paint(graphics);}
        ok(f.loads==loads,"Repeated paint performs no image loading");
        System.out.println("Title battle paint: scale="+c.s+", average_us="+(System.nanoTime()-start)/250000);
        c.mode=5;f.started=System.currentTimeMillis()-500;screenshot(c,"result-title");ok(f.size==1,"Final titles continue on result screen");c.mode=1;
        f.release();for(var art:f.art)ok(art==null,"Leaving encounter releases title images");ok(f.size==0&&f.stream==-1,"Leaving clears title stream and names");
    }
    static void wire(PhoneCanvas c)throws Exception {
        var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"TitleWire",70);
        host.sulan7912=host.tribal797=host.clock793=host.vip=host.delta=host.tribal=host.playerUi=host.prefetch=host.expansion=host.campaign=host.flock=host.actors=host.itemFx=host.items=host.equipment=host.arsenal=host.modern=host.async=host.events=host.progress=host.bagLayout=host.social=host.matchmaking=host.roomFix=host.waitBot=host.emptyKit=true;host.itemVersion=2;host.live=false;
        try(var server=new GunnyServer(new java.net.InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
            server.clock.shutdownNow();var room=server.new Room(host,0,0,0);room.selectedBots[1]=0;room.refreshWaiting();room.start();
            var net=c.net;net.worker=Thread.currentThread();net.logged=true;net.capabilities(GunnyServer.capabilities(false,true));
            var bytes=new ByteArrayOutputStream();server.lobby(new DataOutputStream(bytes),room,host);net.inBattle=false;
            net.readLobby(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));net.prepareBattle();
            var b=room.battle;b.beginTurn(0);int actor=0,target=1;
            b.units[0].x=140;b.units[1].x=260;
            for(int i=0;i<2;i++)b.units[i].y=room.ground.surface(b.units[i].x,0);
            b.units[0].statsEnabled=true;b.units[0].luck=10000;b.units[1].statsEnabled=false;b.units[1].hp=b.units[1].maxHp=50000;b.pow=true;
            var shot=b.make(45,60);shot.x=b.units[target].x*256;shot.y=Battle.targetY(b.units[target])*256;
            while(!CombatBalance.special(b,actor,target,shot.damage,shot.x,shot.y,shot.age))shot.age++;
            b.impact(shot);
            bytes.reset();server.snapshot(new DataOutputStream(bytes),room,0,host);byte[] packet=bytes.toByteArray();
            var input=new DataInputStream(new ByteArrayInputStream(packet));net.readSnapshot(input);
            ok(input.available()==0&&c.combatTitles.size==1,"Real server snapshot conveys authoritative title");
            ok(c.combatTitles.queue[c.combatTitles.head]==FightTitles.CRITICAL,"Title ID survives transport");
            ok(c.combatTitles.names[c.combatTitles.head].equals(c.actorName(actor)),"Title labels correct player/Bot");
            ok(c.game.damagePopupCount>0&&c.game.damagePopups[c.game.damagePopupCount-1].style==Battle.DamagePopup.STYLE_SPECIAL,"Actual BPOW critical arrives with red damage style");
            net.readSnapshot(new DataInputStream(new ByteArrayInputStream(packet)));ok(c.combatTitles.size==1,"Repeated real snapshot deduplicated");
            net.readSnapshot(new DataInputStream(new ByteArrayInputStream(Arrays.copyOf(packet,packet.length-27))));ok(c.combatTitles.size==1,"Old server snapshot without tail remains readable");
            c.combatTitles.release();net.chunks.readFrame(packet);ok(c.combatTitles.size==1,"Recorded authoritative frame reads same extension");
            ok(c.game.combatObserver==null,"Client prediction never evaluates achievement rules");
            c.training=false;c.prepareBattleAssets();c.mode=1;net.phase=1;c.game.pendingNext=true;
            c.combatTitles.started=System.currentTimeMillis()-500;screenshot(c,"live-critical");
            c.game.pendingNext=false;c.game.pow=false;c.game.blastCount=c.game.damagePopupCount=0;c.combatTitles.clearQueue();
            c.mode=1;ok(c.battleControlsVisible(),"Authoritative own aiming snapshot restores controls");screenshot(c,"own-aiming");
            c.game.active=1;ok(!c.battleControlsVisible(),"Authoritative enemy turn hides controls");screenshot(c,"enemy-aiming");
        }
    }
    public static void main(String[] args)throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
        var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
        common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
        var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
        common.initMIDlet(true);Thread.sleep(250);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
        c.popup.opened=false;c.presentation.boot=2;c.presentation.music=false;c.presentation.effects=true;c.tutorialDone=true;c.openLobby();c.training=true;c.owned=1023;c.wornMask=3;c.equipped=0;c.beginMatch(0);c.prepareBattleAssets();c.mode=1;
        ok(c.combatTitles.loads==6,"All six images preloaded before battle");presentation(c);queue(c);wire(c);c.net.stop();c.stop();
        System.out.println("PASS UiCombatTitlesCheck: "+checks+" checks at "+(320*scale)+"x"+(240*scale));System.exit(0);
    }
}

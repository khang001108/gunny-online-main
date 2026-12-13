import javax.microedition.lcdui.*;
import nativegunny.Host;

/** Keeps the complete original offline rules reachable in the AOT program. */
public final class NativeGame {
    private static GunnyMIDlet app;private static Graphics screen=new Graphics(null);
    public static void main(String[] args){
        if(Host.command(98,0,0,0,0,0,0,0,0,null)!=0)try{NativeAdaptersCheck.run();}catch(Exception failure){throw new RuntimeException(failure.toString());}
        app=new GunnyMIDlet();app.startApp();String check=Host.text(80,0,"");if(check.length()>0)NativeOnlineCheck.start(app.game,check,Host.text(81,0,""));Host.loop();
        if(app.game!=null)app.destroyApp(true);
    }
    static boolean keyboardTest;
    private static int lastScan,lastCode,lastMapped;
    static String keyboardStatus(){return keyboardTest?"Scan:"+Integer.toHexString(lastScan)+" Code:"+Integer.toHexString(lastCode)+" MIDP:"+lastMapped:"K: Kiem tra phim / cham";}
    static void toggleKeyboardTest(){keyboardTest=!keyboardTest;lastScan=lastCode=lastMapped=0;}
    // Native callbacks remain statically reachable without a reflection runtime.
    public static int dispatch(int kind,int a,int b,int c){
        try{return dispatchImpl(kind,a,b,c);}catch(Throwable error){System.out.println("NATIVE_DISPATCH_FAILURE "+kind+" "+error);error.printStackTrace();Host.command(97,kind,0,0,0,0,0,0,0,error.toString());return -99;}
    }
    private static int dispatchImpl(int kind,int a,int b,int c){
        if(kind==9){main(null);return 0;}
        if(kind==8&&Host.command(98,0,0,0,0,0,0,0,0,null)!=0){NativeAdaptersCheck.paintCheck(screen);return 0;}
        if((kind==10||kind==11)&&Host.command(98,0,0,0,0,0,0,0,0,null)!=0){
            PhoneCanvas p=app.game;
            if(kind==10){p.presentation.music=false;p.presentation.confirmSound();try{p.combatWeapons.prepare((1<<2)|(1<<13)|(1<<19));}catch(Exception error){throw new RuntimeException(error.toString());}}
            else{screen.reset();screen.setColor(0x24364a);screen.fillRect(0,0,nativegunny.Platform.WIDTH,nativegunny.Platform.HEIGHT);Graphics old=p.g;p.g=screen;
                try{for(int i=0;i<a;i++){int weapon=i%3==0?19:i%3==1?13:2;
                    p.combatWeapons.draw(weapon,(i/3&1)!=0,WeaponCombatArt.IMPACT,(b+i*3)%25,58+(i%4)*65,65+(i/4)*40,0);}}
                finally{Host.flush();p.g=old;}}
            return 0;
        }
        if(kind==6&&Host.command(98,0,0,0,0,0,0,0,0,null)!=0)return smoke(a,b);
        if(kind==7&&app.game!=null){PhoneCanvas p=app.game;return a==10?(p.typing.active()?1:0):a==0?p.mode:a==1?p.presentation.boot:a==2?p.game.ballCount:a==3?p.game.units[p.game.active].hp:a==4?p.game.active:a==5?p.game.unitCount:a==7?(int)Runtime.getRuntime().totalMemory():a==8?(int)Runtime.getRuntime().freeMemory():a==9?MapCatalog.PVP_COUNT:p.game.over?1:0;}
        if(kind==13&&app.game!=null){if(keyboardTest&&app.game.keyBindings.opened){lastScan=a;lastCode=b;lastMapped=c;}return 0;}
        if(kind==12&&app.game!=null){
            PhoneCanvas p=app.game;
            synchronized(p){
                p.clearAimInput();p.held=p.cameraHeld=0;
                // Same online release policy as the existing suspend() path.
                if(p.onlineBattle()&&p.fireKey!=0&&p.game.charging)p.net.command(2,0);
                p.fireKey=0;p.game.charging=false;p.keyBindings.awaitRelease=false;
            }
            return 0;
        }
        Displayable d=Display.getDisplay(app).getCurrent();
        if(d instanceof Canvas){Canvas canvas=(Canvas)d;
            if(kind==0&&app.game!=null)return app.game.nativeTick();
            if(kind==1){screen.reset();try{canvas.nativePaint(screen);}finally{Host.flush();}}
            if(kind==2)canvas.nativeKey(a,b);
            if(kind==3)canvas.nativePointer(a,b,c);
            if(kind==4)canvas.nativeShow(a!=0);
        }
        if(kind==5){if(d instanceof Alert&&((Alert)d).next!=null)Display.getDisplay(app).setCurrent(((Alert)d).next);
            else if(d!=null&&d.listener!=null&&a>=0&&a<d.commands.size())d.listener.commandAction((Command)d.commands.elementAt(a),d);}
        return 33;
    }
    private static int smoke(int action,int value){
        PhoneCanvas c=app.game;if(c==null)return -1;
        try{
            if(action==0){c.presentation.music=false;c.presentation.confirmSound();c.presentation.intro=System.currentTimeMillis()-10000;}
            else if(action==1){c.playerName="Native Offline";c.enterCharacter();}
            else if(action==2)c.openBag();
            else if(action==3){c.openShop();c.shop.tab=value;c.shop.chooseCategory(0);}
            else if(action==4){c.openLobby();c.forge.open();c.forge.tab=c.forge.tabSelection=value;}
            else if(action==5){c.openLobby();c.offlineLobby.open(value);}
            else if(action==6){c.openLobby();c.quests.openBoard();}
            else if(action==7){c.openLobby();c.quests.opened=true;c.quests.lab.open();}
            else if(action==8){c.quests.lab.map=value;c.quests.lab.start();}
            else if(action==9){c.game.units[c.game.active].angle=55;c.game.units[c.game.active].power=50;c.game.fire();}
            else if(action==10){c.openLobby();c.offlineDungeon.open();}
            else if(action==11){c.openLobby();c.quests.openAchievements();}
            else if(action==12)c.openLobby();
            else if(action==13){c.saveProfile();c.saveSettings();c.saveExperience();c.inventory.save();c.economy.save();}
            else if(action==14){c.quests.lab.active=c.quests.practice.active=false;c.openLobby();c.training=false;c.beginMatch(value>=1000?MapCatalog.pvpId(value-1000):value);}
            else if(action==15){c.quests.lab.active=c.quests.practice.active=false;c.openLobby();c.offlineDungeon.open();c.offlineDungeon.stage=value;c.offlineDungeon.begin();}
            else if(action==16){for(int n=0;n<2400&&c.game.busy();n++){c.game.tick();c.quests.lab.tick();}c.quests.lab.tick();if(!c.game.changeWeapon(value))throw new IllegalStateException("Cannot change audit weapon");c.combatWeapons.prepare(1<<value);}
            else if(action==17){for(int n=0;n<2400&&c.game.busy();n++){c.game.tick();c.quests.lab.tick();}c.quests.lab.tick();c.game.units[c.game.active].rage=100;if(!c.game.prop(5))throw new IllegalStateException("POW prop unavailable");c.startPowCutin();c.powShotPending=true;}
            else if(action==19){if(c.powCutinTicks<=0||c.powCutin==null)throw new IllegalStateException("POW cutin did not render");if(nativegunny.Platform.SCALE==2&&(!c.nativePowFast||!c.nativePowCaptured||c.powWorldPixels!=null||c.powZoomPixels!=null))throw new IllegalStateException("E6 POW allocated CPU full-frame zoom");System.out.println(nativegunny.Platform.SCALE==2?"NATIVE_LIVE_POW_CHECK passed: preloaded portrait, GPU snapshot and no Java full-frame zoom allocation":"NATIVE_LIVE_POW_CHECK passed: preloaded portrait and original CPU zoom");}
            else if(action==18)c.quests.lab.swap();
            if(action==1){c.quests.guide.tour.skipOnExit();c.quests.guide.close();}
            System.gc();
            return c.mode;
        }catch(Throwable error){System.out.println("NATIVE_SMOKE_FAILURE "+action+" "+error);return -99;}
    }
    public static String formText(int part,int index,String value){return NativeForms.text(app,screen,part,index,value);}
    static {if(Host.command(99,0,0,0,0,0,0,0,0,null)!=0){dispatch(0,0,0,0);formText(0,0,null);}}
}

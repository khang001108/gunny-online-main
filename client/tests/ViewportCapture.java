import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.microedition.lcdui.Image;
import org.microemu.MIDletBridge;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;

/** Headless snapshots compare existing handset layouts with the full-screen viewport. */
public final class ViewportCapture {
    static void saveImage(Image image,Path path)throws Exception{
        int w=image.getWidth(),h=image.getHeight();int[] rgb=new int[w*h];image.getRGB(rgb,0,w,0,0,w,h);
        BufferedImage png=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);png.setRGB(0,0,w,h,rgb,0,w);ImageIO.write(png,"png",path.toFile());
    }
    static void capture(PhoneCanvas c,int width,int height,Path path)throws Exception{
        Image image=Image.createImage(width,height);c.paint(image.getGraphics());
        int[] rgb=new int[width*height];image.getRGB(rgb,0,width,0,0,width,height);
        BufferedImage png=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        png.setRGB(0,0,width,height,rgb,0,width);ImageIO.write(png,"png",path.toFile());
    }
    public static void main(String[] args) throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { e.printStackTrace(); System.exit(1); });
        System.setProperty("java.awt.headless", "true");
        int width = Integer.parseInt(args[0]), height = Integer.parseInt(args[1]);
        Path out = Path.of(args[2]);
        Files.createDirectories(out);
        var headless = new Headless();
        var field = Headless.class.getDeclaredField("emulator");
        field.setAccessible(true);
        var common = (Common) field.get(headless);
        common.initParams(new ArrayList<String>(Arrays.asList("--rms", "memory", "--appclassloader", "system", "GunnyMIDlet")),
                new DeviceEntry("Nokia", null, DeviceImpl.RESIZABLE_LOCATION, true, false), J2SEDevice.class);
        var display = (J2SEDeviceDisplay) DeviceFactory.getDevice().getDeviceDisplay();
        display.setDisplayRectangle(new Rectangle(0, 0, width, height));
        display.setDisplayPaintable(new Rectangle(0, 0, width, height));
        common.initMIDlet(true);
        Thread.sleep(200);
        var app = (GunnyMIDlet) MIDletBridge.getCurrentMIDlet();
        if (app.game == null) app.game = new PhoneCanvas(app);
        var c = app.game;
        c.running = false;
        Thread.sleep(150);
        c.net.alive = false;
        c.net.startupTried = true;
        c.net.logged = c.net.inBattle = false;
        c.presentation.boot = 2;
        c.presentation.music = false;
        c.tutorialDone = true;
        c.quests.guide.close();
        c.quests.local.book.storySeen = Long.MAX_VALUE;
        c.playerName = "Viewport Test";
        c.frame = 0;
        c.shop.focus = 8; // Avoid the clock-driven animated item selection border.
        synchronized (c) {
            for (int mode : new int[] { 0, 6, 8, 10, 17, 7, 12, 13, 14, 15, 16, 18, 19 }) {
                c.mode = mode;
                Image image = Image.createImage(width, height);
                c.paint(image.getGraphics());
                int[] rgb = new int[width * height];
                image.getRGB(rgb, 0, width, 0, 0, width, height);
                BufferedImage png = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                png.setRGB(0, 0, width, height, rgb, 0, width);
                ImageIO.write(png, "png", out.resolve("mode-" + mode + ".png").toFile());
                if(mode==8){saveImage(c.bag.preview,out.resolve("character-native.png"));saveImage(c.weapons[0],out.resolve("weapon-native.png"));}
            }
            c.mode=0;c.presentation.settings=true;
            capture(c,width,height,out.resolve("settings-all.png"));c.presentation.settings=false;
            c.popup.open("Kiểm tra","Kiểm tra cửa sổ với bốn lựa chọn.",new String[]{"Một","Hai","Ba","Đóng"},-9999);
            capture(c,width,height,out.resolve("popup-all.png"));c.popup.opened=false;
            if (width == 640 && height == 360 && c.wideLayout != null) {
                if (c.s != 2 || c.ox != 0 || c.oy != 0 || c.portraitSurface != null)
                    throw new AssertionError("Native 640x360 must draw directly on the screen");
                c.entry.offline = true;
                c.popup.opened = false;
                c.mode = 6;
                c.shop.tab = 0;
                c.paint(Image.createImage(width, height).getGraphics());
                c.pointerPressed(420, 68);
                c.pointerReleased(420, 68);
                if (c.shop.tab != 1) throw new AssertionError("Native shop tab cannot be pressed");
                c.shopReturnMode = 0;
                c.pointerPressed(596, 27);
                c.pointerReleased(596, 27);
                if (c.mode != 0) throw new AssertionError("Native shop close cannot be pressed");
                c.held = 1;
                c.pointerReleased(640, 250);
                if (c.held != 0) throw new AssertionError("Outside release left a button held");
                c.mode=17;c.maps.choice=c.maps.focus=0;c.maps.stage=0;
                c.paint(Image.createImage(width,height).getGraphics());
                c.pointerPressed(512,86);
                if(c.maps.choice!=2)throw new AssertionError("Three-column native map touch failed");
                c.maps.focus=0;c.maps.key(0,8,false);
                if(c.maps.focus!=3)throw new AssertionError("Three-column native keyboard navigation failed");
                c.mode=0;c.presentation.settings=true;c.presentation.music=false;
                capture(c,width,height,out.resolve("settings.png"));
                c.pointerPressed(506,166);
                if(!c.presentation.music)throw new AssertionError("Native settings checkbox touch failed");
                c.presentation.music=false;c.presentation.settings=false;
                c.popup.open("Kiểm tra",("Nội dung kiểm tra bố cục và cuộn trong cửa sổ. ").repeat(10),new String[]{"Một","Hai","Ba","Đóng"},-9999);
                capture(c,width,height,out.resolve("popup.png"));
                c.popup.scroll=c.popup.rows-c.popup.visibleRows;
                capture(c,width,height,out.resolve("popup-last.png"));
                if(c.popup.scroll+c.popup.visibleRows!=c.popup.rows)throw new AssertionError("Native popup cannot scroll to the final line");
                for(int i=0;i<c.popup.options.length;i++){
                    int w=c.popup.buttonWidth(c.popup.options[i]),x=c.popup.choiceX(c.popup.options.length,i,w),y=c.popup.choiceY(c.popup.options.length,i);
                    if(y<0||y+20>180||c.popup.choiceAt(c.popup.options,x+w/2,y+10)!=i)throw new AssertionError("Native popup choices clipped or mismatched");
                }
                c.popup.opened=false;
                c.openShop();c.shop.cartMode=2;c.shop.cartCount=1;c.shop.cartItems[0]=0;c.shop.cartPrices[0]=500;c.shop.cartOpen=true;c.shop.checkedMask=1;c.shop.cartQuantity=5;
                capture(c,width,height,out.resolve("shop-cart.png"));
                c.pointerPressed(116,100);
                if(c.shop.checkedMask!=0)throw new AssertionError("Native purchase item checkbox touch failed");
                c.shop.closeCart();
                System.out.println("PASS: native 640x360 renderer and touch controls");
            }
            c.entry.offline = true;
            c.offlineTest = true;
            c.hasProfile = true;
            c.game.seed = 37183;
            c.beginMatch(0);
            c.quests.guide.close();
            c.popup.opened = false;
            c.frame = 0;
            c.game.active = 0;
            c.game.charging = true;
            c.game.units[0].power = 50;
            c.followCamera();
            for (int mode : new int[] {1, 3, 4}) {
                c.mode = mode;
                int camera = c.cameraY, hp = c.game.units[0].hp, x = c.game.units[0].x, y = c.game.units[0].y;
                Image image = Image.createImage(width,height);
                c.paint(image.getGraphics());
                if (c.cameraY != camera || hp != c.game.units[0].hp || x != c.game.units[0].x || y != c.game.units[0].y)
                    throw new AssertionError("Rendering changed battle state");
                int[] rgb = new int[width*height]; image.getRGB(rgb,0,width,0,0,width,height);
                BufferedImage png = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
                png.setRGB(0,0,width,height,rgb,0,width);
                ImageIO.write(png,"png",out.resolve("mode-"+mode+".png").toFile());
            }
            if(width==640&&height==360&&c.wideLayout!=null){
                c.mode=1;c.paint(Image.createImage(width,height).getGraphics());
                if(c.pointerY(390,230)/c.s!=175)throw new AssertionError("Native kit toolbar touch failed");
                c.game.pow=true;c.startPowCutin();c.powCutinTicks=12;
                capture(c,width,height,out.resolve("pow.png"));
                if(c.powWorld!=null&&c.powWorld.getHeight()!=360)throw new AssertionError("POW still uses the old viewport size");
            }
        }
        System.out.println("Captured " + width + "x" + height + " at asset scale " + c.s);
        c.stop();
        System.exit(0);
    }
}

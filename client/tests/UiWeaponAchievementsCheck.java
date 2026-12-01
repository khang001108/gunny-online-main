import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public class UiWeaponAchievementsCheck {
 static int checks;static Path output;
 static void ck(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static javax.microedition.lcdui.Image canvas(PhoneCanvas c){c.ox=c.oy=0;var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();return im;}
 static void save(PhoneCanvas c,javax.microedition.lcdui.Image im,String name)throws Exception{
  int w=im.getWidth(),h=im.getHeight();int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);javax.imageio.ImageIO.write(png,"png",output.resolve(name+"-"+c.s+".png").toFile());
 }
 static void home(PhoneCanvas c,String name)throws Exception{var im=canvas(c);c.home.draw();save(c,im,name);}
 static void shop(PhoneCanvas c,int page,String name)throws Exception{c.mode=6;c.shop.open();c.shop.page=page;var im=canvas(c);c.shop.draw();save(c,im,name);}
 static void board(PhoneCanvas c,String name)throws Exception{var im=canvas(c);c.home.draw();c.quests.draw();save(c,im,name);}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  boolean asha=args.length>1&&args[1].contains("asha");if(asha){var jad=Common.class.getDeclaredField("jad");jad.setAccessible(true);((org.microemu.util.JadProperties)jad.get(common)).getMainAttributes().putValue("Gunny-Device-Profile","asha302");}
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
  common.initMIDlet(true);Thread.sleep(300);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  output=Path.of("client/build/weapon-unlock-review",args.length>1?args[1]:"after");Files.createDirectories(output);
  ck(c.lite==asha,"Device profile matches installer");
  c.presentation.music=c.presentation.effects=false;c.presentation.boot=2;c.popup.opened=false;c.net.startupTried=true;c.net.logged=c.net.inBattle=c.net.busy=false;c.net.pending=c.net.operation="";c.hasProfile=true;c.entry.offline=true;c.quests.guide.close();c.openLobby();c.toastTicks=0;c.net.alive=false;c.playerName="Kenji";c.mode=0;
  c.quests.local.book.storySeen=-1L;c.quests.local.book.storyAvailable=0;c.quests.autoChecked=true;c.quests.awaiting=false;c.quests.guide.tour.reset();
  home(c,"home-offline");var portrait=c.home.homeAvatar;home(c,"home-offline-cache");ck(portrait!=null&&portrait==c.home.homeAvatar,"Home caches selected appearance");
  ck(c.home.achievementHit(60,22)&&!c.home.modeSwitchHit(60,22)&&c.home.modeSwitchHit(60,39),"Achievement and mode buttons have separate touch regions");
  c.keyPressed('a');ck(c.quests.opened&&c.quests.view==1&&c.quests.category==4,"A key opens achievement category directly");board(c,"achievements-start");
  c.quests.closeBoard();c.pointerPressed(65*scale,22*scale);ck(c.quests.opened&&c.quests.category==4,"Touch cap/label opens achievements");c.quests.closeBoard();c.net.logged=true;home(c,"home-online");c.net.logged=false;
  c.owned=1;c.shoppingMoney=5000;int[] cart=new int[7];for(int w=10;w<=14;w++)cart[0]|=1<<w;
  ck(c.inventory.buy(cart)&&c.shoppingMoney==3770,"Offline shop grants all five at intended prices");
  ck(c.shop.count()==13,"Shop has original eight and five new weapons");
  for(int i=0;i<c.shop.count();i++)ck(WeaponCatalog.sold(c.shop.item(i)),"Shop excludes all achievement-only weapons");
  shop(c,1,"shop-new-weapons");shop(c,2,"shop-football");
  var q=c.quests;q.local.book=new QuestBook(0);q.local.book.storySeen=-1L;q.local.book.storyAvailable=0;q.local.playerLevel=35;q.local.refresh();c.mode=0;
  int[] d=new int[QuestData.COUNT];d[QuestData.KILL]=99;q.local.book.apply(d);q.openAchievements();
  QuestBook.Row target=q.local.book.rows[102];ck(!target.ready(),"99 kills cannot claim Na Than");
  d[QuestData.KILL]=1;q.local.book.apply(d);ck(target.ready(),"100 actual kills complete Na Than");q.load();
  for(int i=0;i<q.count;i++)if(q.rows[i].id==90){q.selected=i;q.details();}
  board(c,"na-than-ready");q.claim();ck((c.owned&(1<<18))!=0&&q.local.book.rows[102].claimed,"Claim places Na Than in equipment ownership");
  int owned=c.owned;c.owned=1;c.equipped=0;c.loadSettings();ck(c.owned==owned,"High weapon bits survive RMS settings and bag reload");
  c.owned|=(1<<19)|(1<<17);c.equipped=19;c.saveSettings();c.owned=1;c.equipped=0;c.loadSettings();ck((c.owned&(1<<19))!=0&&c.equipped==19,"Highest weapon ID survives save/restart");
  c.bag.open();c.bag.tab=0;c.wornMask=0;c.bag.list();boolean found=false;for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==0&&c.bag.items[i]==18)found=true;ck(found,"New reward appears in weapon bag");
  var bag=canvas(c);c.bag.draw();save(c,bag,"bag-new-weapons");
  c.equipped=12;c.wornMask=3;c.mode=0;c.training=true;c.owned|=WeaponCatalog.MASK;c.beginMatch(0);c.prepareBattleAssets();
  for(int w=10;w<20;w++){
   c.combatWeapons.prepare(1<<w);ck(c.combatWeapons.ready(w),"Native pack available");var pack=c.combatWeapons.weapons[w];
   ck(pack.frames[0].length>=16&&pack.frames[1].length>=16,"Both projectile modes keep 16 directions");
   ck(pack.frames[6].length>0&&pack.frames[7].length>0,"Both native impact timelines present");
   c.game.units[0].weapon=w;ItemRules.apply(c.game.units[0],3);ForgeRules.apply(c.game.units[0],new int[3],c.economy.ranks());
   for(int section=0;section<8;section++){var im=canvas(c);ck(c.combatWeapons.draw(w,(section&1)!=0,section&~1,0,100,100,0),"Every packed section draws");}
   ck(c.heldArt(w)!=null&&c.backArt(w).getWidth()/scale==288,"Equipped hand and back art present with correct native geometry");
   c.combatWeapons.release();
  }
  c.equipped=12;c.game.units[0].weapon=12;c.combatWeapons.prepare((1<<12)|(1<<c.game.units[1].weapon));c.mode=1;c.presentation.effects=true;
  var battle=canvas(c);c.drawBattle();save(c,battle,"ak48-battle");
  c.quests.closeBoard();c.mode=0;c.net.logged=true;c.net.questParcelsCap=true;c.owned=1;
  try(var in=new DataInputStream(Files.newInputStream(Path.of("client/build/weapon-unlock-review/online-reward.bin")))){q.read("questclaim3",in);ck(in.available()==0&&(c.owned&(1<<18))!=0,"Actual server claim response delivers high ownership bits to client");}
  c.net.logged=false;c.net.stop();c.stop();System.out.println("PASS UiWeaponAchievementsCheck scale="+scale+": "+checks+" checks");System.exit(0);
 }
}

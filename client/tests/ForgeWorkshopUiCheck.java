import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public final class ForgeWorkshopUiCheck {
 static int checks;static void ok(boolean v,String why){if(!v)throw new AssertionError(why);checks++;}
 static void shot(PhoneCanvas c,String name)throws Exception{
  int w=320*c.s,h=(c.wideLayout==null?240:180)*c.s;var im=javax.microedition.lcdui.Image.createImage(w,h);c.paint(im.getGraphics());int[] rgb=new int[w*h];im.getRGB(rgb,0,w,0,0,w,h);
  var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,rgb,0,w);Path p=Path.of("D:/gunny/output/forge-workshop",name+"-"+w+"x"+h+".png");Files.createDirectories(p.getParent());javax.imageio.ImageIO.write(png,"png",p.toFile());
 }
 static void checkPopup(PhoneCanvas c){
  NativePopup p=c.popup;ok(p.left>=0&&p.top>=0&&p.left+p.width<=320&&p.top+p.height<=(c.wideLayout==null?240:180),"Forge popup stays inside viewport");
  for(int i=0;i<p.rows;i++)ok(c.pcWidth(p.lines[i])<=p.width-28,"Popup line fits content width");
  ok(p.top+31+(p.visibleRows-1)*13+11<=p.choiceY(p.options.length,0),"Body text does not overlap confirmation buttons");
 }
 static void yes(PhoneCanvas c){ok(c.popup.opened&&c.popup.action==ForgeWorkshop.CONFIRM,"Confirmation shown");c.popup.selected=1;c.popup.choose();}
 static DataInputStream packet(PhoneCanvas c,String op)throws Exception{var in=new DataInputStream(new ByteArrayInputStream(c.net.body(op)));in.readInt();ok(in.readUTF().equals(op),"Wire operation");return in;}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});System.setProperty("java.awt.headless","true");int profile=Integer.parseInt(args[0]),scale=profile==1?1:2,height=profile==3?360:240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));common.initMIDlet(true);Thread.sleep(250);
  var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(150);c.net.stop();c.net.logged=false;c.net.busy=false;c.net.operation=c.net.pending="";
  c.entry.offline=true;c.presentation.boot=2;c.presentation.music=false;c.presentation.showFps=false;c.tutorialDone=true;c.quests.guide.close();c.popup.dismiss();c.openLobby();c.gender=0;c.owned=3;c.economy.offlineStones=100;c.shoppingMoney=5000;c.coins=100000;c.economy.supplies.local[0]=10;
  ok(c.s==scale&&(c.wideLayout!=null)==(profile==3),"Correct native profile");
  c.forge.open();
  ok(c.forge.compact()==(profile==3),"Native layout selection");
  c.keyPressed('0');c.keyReleased('0');ok(c.forge.tabsFocused,"Canvas routes zero key to sidebar");c.forge.key(0,8,false);c.forge.key(10,0,true);ok(c.forge.tab==2&&!c.forge.tabsFocused,"Keyboard sidebar selects transfer second");
  var sidebar=c.forge.workshop;int tx=sidebar.tabX();ok(tx+ForgeWorkshop.TAB_WIDTH==c.forge.contentX(35)+2,"Source tabs join the workspace rim");
  ok(sidebar.tabY(0)==c.forge.panelY()+6&&sidebar.tabY(1)==sidebar.tabY(0)+ForgeWorkshop.TAB_HEIGHT-1&&sidebar.tabY(2)==sidebar.tabY(1)+ForgeWorkshop.TAB_HEIGHT-1,"Source tabs meet without gaps");
  int thirdLeft=sidebar.tabLeft(2);ok(!sidebar.tabPointer(thirdLeft-1,sidebar.tabY(2)+18)&&!sidebar.tabPointer(thirdLeft+ForgeWorkshop.TAB_WIDTH,sidebar.tabY(2)+18),"Touches outside sidebar do not change tab");
  c.forge.pointer(tx+13,sidebar.tabY(2)+18);ok(c.forge.tab==1,"Third sidebar tab opens fusion");c.forge.pointer(tx+13,sidebar.tabY(1)+18);ok(c.forge.tab==2,"Second sidebar tab opens transfer");c.forge.pointer(tx+13,sidebar.tabY(0)+18);ok(c.forge.tab==0,"Visible sidebar touch opens strengthening");
  c.economy.offlineMaterials[4]=2;c.economy.offlineMaterials[5]=2;c.forge.refresh();c.forge.key(10,0,true);c.forge.key(10,0,true);ok(c.forge.step==2,"Existing equipment/stone workflow");
  c.forge.pointer(c.forge.contentX(45),c.forge.workY(157)+5);ok(c.forge.lucky25,"Shifted luck control hitbox");c.forge.pointer(c.forge.contentX(45),c.forge.workY(173)+5);ok(c.forge.protect,"Shifted protection control hitbox");c.forge.lucky25=c.forge.protect=false;c.forge.step=0;c.forge.focus=0;
  int[] emptyCell=null;Set<Integer> workThemes=new HashSet<>(),bagThemes=new HashSet<>();for(int tab=0;tab<3;tab++){
   c.forge.changeTab(tab);int w=320*c.s,h=(profile==3?180:240)*c.s;var render=javax.microedition.lcdui.Image.createImage(w,h);c.paint(render.getGraphics());
   int joinY=c.forge.workshop.tabY(c.forge.workshop.tabAt(tab))+12;int[] actualJoin=new int[1],expectedJoin=new int[1];
   render.getRGB(actualJoin,0,1,(c.forge.contentX(35)+3)*scale,joinY*scale,1,1);var activePanel=tab==0?c.forge.left:c.forge.themeLeft;activePanel.getRGB(expectedJoin,0,1,7*scale,(joinY-c.forge.panelY())*scale,1,1);
   ok(actualJoin[0]==expectedJoin[0],"Selected tab opens into matching native page background without divider");
   for(int inactive=0;inactive<3;inactive++)if(c.forge.workshop.tabAt(inactive)!=tab){int iy=c.forge.workshop.tabY(inactive)+12;render.getRGB(actualJoin,0,1,(c.forge.contentX(35)+3)*scale,iy*scale,1,1);activePanel.getRGB(expectedJoin,0,1,3*scale,(iy-c.forge.panelY())*scale,1,1);ok(actualJoin[0]==expectedJoin[0],"Inactive tab remains behind uninterrupted gold panel border: tab="+tab+" position="+inactive+" actual="+Integer.toHexString(actualJoin[0])+" expected="+Integer.toHexString(expectedJoin[0]));}
   int patchSide=(c.forge.gridCell()-12)*scale;int[] patch=new int[patchSide*patchSide];render.getRGB(patch,0,patchSide,(c.forge.gridX(16)+6)*scale,(c.forge.gridRowY(16)+6)*scale,patchSide,patchSide);if(emptyCell==null)emptyCell=patch;else ok(Arrays.equals(emptyCell,patch),"Slot artwork stays identical across themed pages");
   int[] pixel=new int[1];render.getRGB(pixel,0,1,c.forge.contentX(40)*c.s,(c.forge.panelY()+c.forge.left.getHeight()/scale-8)*c.s,1,1);workThemes.add(pixel[0]);render.getRGB(pixel,0,1,(c.forge.gridX(0)+c.forge.gridCell())*c.s,(c.forge.gridRowY(20)+12)*c.s,1,1);bagThemes.add(pixel[0]);
  }
  ok(workThemes.size()==3&&bagThemes.size()==3,"All three functions have their own backgrounds in both work and inventory panels");
  ok(StoneShop.NAMES.length==18&&Arrays.equals(ForgeWorkshop.FUSION_ITEMS,new int[]{0,1,2,3,4,15,17}),"Shop and fusion show only the distinct current charm types");
  for(int type:new int[]{5,16,17})ok(c.stoneShop.icon(type)!=null,"Every luck charm has actual source artwork");
  c.forge.changeTab(0);ok(c.forge.left.getWidth()/scale==136&&c.forge.inventoryPanel.getWidth()/scale==136&&c.forge.left.getHeight()==c.forge.inventoryPanel.getHeight(),"Both panels have equal native dimensions");ok(c.forge.cell.getWidth()/scale==c.forge.gridCell()&&ForgeScreen.GRID_COLUMNS==5,"Native icon size retained in five-column inventory");shot(c,"strengthen");c.forge.key('*',0,false);ok(c.forge.tab==2,"Star opens transfer after strengthen");c.forge.key('*',0,false);ok(c.forge.tab==1,"Star opens fusion last");shot(c,"fusion");var f=c.forge.workshop;
  int wy=c.forge.panelY();
  ok(f.result.getWidth()/scale==45&&f.result.getHeight()/scale==44,"Result frame uses its real native bounds");
  ok(Math.abs(2*(f.resultX()-c.forge.contentX(35))+f.result.getWidth()/scale-134)<=1&&2*(f.resultY()-f.workTop())+f.result.getHeight()/scale==2*(profile==3?85:99),"Result frame is centred in the source dark well");
  for(int type:new int[]{5,16,17})ok(c.stoneShop.icon(type).getWidth()==23*scale&&c.stoneShop.icon(type).getHeight()==23*scale,"Luck charm keeps complete square source artwork");
  c.forge.pointer(c.forge.contentX(155),f.suppliesY()+5);ok(f.charm==5,"Touch selects the only gold 25% fusion charm");f.charm=0;
  c.forge.pointer(c.forge.contentX(103),f.suppliesY()+11);ok(c.popup.opened&&c.popup.action==QuestInventory.QUANTITY,"New fusion quantity row opens slider");shot(c,"fusion-quantity");c.quests.gifts.quantityPicker.confirm();ok(!c.popup.opened,"Quantity confirmation closes slider");
  f.quantity=3;c.forge.pointer(c.forge.contentX(90),f.actionY()+10);shot(c,"fusion-confirm");checkPopup(c);yes(c);ok(c.economy.offlineStones==88&&c.economy.material(1)==3,"Fusion action hitbox consumes and grants");c.popup.dismiss();
  var saved=new EconomyInventory(c);saved.load();ok(saved.offlineStones==88&&saved.offlineMaterials[0]==3&&saved.supplies.local[0]==7,"Fusion survives RMS reload");
  f.grade=4;c.forge.nextAt=0;f.confirm();ok(c.popup.opened&&c.popup.action!=ForgeWorkshop.CONFIRM,"Insufficient stone popup");c.popup.dismiss();f.grade=1;
  c.forge.key('#',0,false);ok(c.forge.tab==2,"Reverse shortcut returns from fusion to transfer");c.economy.offlineRanks[0]=12;c.economy.offlineProgress[0]=25;c.economy.offlineRanks[1]=2;c.economy.offlineProgress[1]=10;
  f.refresh();int sourceIndex=-1;for(int i=0;i<f.count;i++)if(f.kinds[i]==0&&f.items[i]==0)sourceIndex=i;ok(sourceIndex>=0,"Source list contains owned forged weapon");f.selection=sourceIndex;f.pick();f.refresh();
  c.forge.pointer(c.forge.contentX(59),wy+60);ok(f.source==-1&&f.stage==0,"Source slot allows choosing another source at new location");f.refresh();f.selection=sourceIndex;f.pick();f.refresh();
  int targetIndex=-1;for(int i=0;i<f.count;i++)if(f.items[i]==1&&f.kinds[i]==0)targetIndex=i;ok(targetIndex>=0,"Destination contains lower-ranked same kind");f.selection=targetIndex;f.pick();shot(c,"transfer");
  c.forge.pointer(c.forge.contentX(123),wy+60);ok(f.stage==1&&f.focus==0&&f.source==0,"Receiver slot opens target selection at new location");f.selection=targetIndex;f.pick();
  c.forge.pointer(c.forge.contentX(90),f.actionY()+10);shot(c,"transfer-confirm");checkPopup(c);yes(c);
  ok(c.economy.offlineRanks[0]==1&&c.economy.offlineRanks[1]==12&&c.economy.offlineProgress[1]==0&&c.coins==57000,"Offline transfer exact state");c.popup.dismiss();saved=new EconomyInventory(c);saved.load();ok(saved.offlineRanks[0]==1&&saved.offlineRanks[1]==12&&saved.offlineProgress[1]==0,"Transferred state persists");ok(c.shoppingMoney==5000&&c.owned==3,"Ownership and wallet stay intact");
  c.forge.changeTab(1);shot(c,"fusion-touch");
  int y=c.forge.gridY()+12;int px=(c.forge.gridX(2)+12)*c.s,py=y*c.s;
  if(c.wideLayout!=null){ok(c.wideLayout.pointerX(px,py)==px&&c.wideLayout.pointerY(px,py)==py,"Native wide touch coordinates");}
  c.forge.pointer(c.forge.gridX(2)+12,y);ok(f.grade==3,"Touch chooses third stone grade");
  c.net.exchangeGrade=4;c.net.exchangeQuantity=1000;c.net.exchangeCharm=5;c.net.forgeQuote=c.economy.supplies.quote();c.net.forgeExchangeKey="fusion-wire";var in=packet(c,"fusepc");ok(in.readUnsignedByte()==4&&in.readUnsignedShort()==1000&&in.readUnsignedByte()==5&&in.readUTF().equals(c.net.forgeQuote)&&in.readUTF().equals("fusion-wire")&&in.available()==0,"Fusion wire payload");
  c.net.exchangeKind=6;c.net.exchangeSource=29;c.net.exchangeTarget=0;c.net.exchangeRank=15;c.net.exchangeProgress=0;c.net.exchangeTargetRank=2;c.net.exchangeTargetProgress=31;c.net.forgeExchangeKey="transfer-wire";in=packet(c,"transferpc");ok(in.readUnsignedByte()==0&&in.readUnsignedByte()==6&&in.readUnsignedByte()==29&&in.readUnsignedByte()==0&&in.readUnsignedByte()==15&&in.readUnsignedShort()==0&&in.readUnsignedByte()==2&&in.readUnsignedShort()==31&&in.readUTF().equals("transfer-wire")&&in.available()==0,"Transfer wire payload and no trailing bytes");
  f.grade=3;f.charm=0;f.quantity=1;c.economy.offlineMaterials[1]=8;c.economy.offlineMaterials[2]=0;c.economy.supplies.settings[2]=0;int coins=c.coins,ngung=c.economy.supplies.local[0];c.economy.fuseStones(3,1,0);ok(c.economy.offlineMaterials[1]==6&&c.economy.offlineMaterials[2]==0&&c.coins==coins-1000&&c.economy.supplies.local[0]==ngung-1,"Failed offline fusion consumes exactly two stones and all mandatory costs");c.economy.supplies.settings[2]=7500;c.economy.supplies.save();
  byte[] pending=ForgeLocal.state(c);int committedCoins=c.coins,committedStones=c.economy.offlineStones;QuestLocalPayout.write(ForgeLocal.JOURNAL,pending);byte[] broken=QuestLocalPayout.read("gunny-v2");QuestLocalPayout.put(broken,4,0);QuestLocalPayout.write("gunny-v2",broken);ForgeLocal.recover();c.loadSettings();c.economy.load();c.economy.supplies.load();ok(c.coins==committedCoins&&c.economy.offlineStones==committedStones&&!OfflineReset.exists(ForgeLocal.JOURNAL),"Interrupted offline transaction replays complete state exactly once");
  c.forge.changeTab(0);int[] wardrobe=c.inventory.offlineMale.clone();Arrays.fill(c.inventory.offlineMale,-1);c.forge.refresh();ok(c.forge.count>25,"Inventory spans multiple twenty-five-item pages");
  c.forge.select(0);c.forge.key(0,8,false);ok(c.forge.selection==5,"Down key moves one row in five-column equipment grid");c.forge.select(0);
  c.forge.pointer(c.forge.contentX(295),c.forge.navY()+5);ok(c.forge.page==1&&c.forge.selection==25,"Next arrow opens item twenty-five");
  int expectedItem=c.forge.items[28],expectedKind=c.forge.kinds[28];c.forge.pointer(c.forge.gridX(3)+12,c.forge.gridY()+12);ok(c.forge.selection==28&&c.forge.item==expectedItem&&c.forge.kind==expectedKind,"Five-column grid touch selects exact item on second page");
  c.forge.step=1;c.forge.gradeCount=5;for(int i=0;i<5;i++)c.forge.ownedGrades[i]=i+1;c.forge.stoneSelection=3;c.forge.key(0,2,false);ok(c.forge.stoneSelection==4&&c.forge.grade==5,"Fifth stone is reachable in the five-column row");
  System.arraycopy(wardrobe,0,c.inventory.offlineMale,0,wardrobe.length);c.forge.step=0;c.forge.selection=0;c.forge.refresh();
  int[] spritePixels=new int[7*scale*9*scale];for(int yy=0;yy<5*scale;yy++)for(int xx=0;xx<3*scale;xx++)spritePixels[yy*7*scale+xx]=0xff13579b;
  var sprite=javax.microedition.lcdui.Image.createRGBImage(spritePixels,7*scale,9*scale,true);var target=javax.microedition.lcdui.Image.createImage(64*scale,64*scale);var previousGraphics=c.g;c.g=target.getGraphics();c.forge.centerIcon(sprite,10,10,25,25);c.g=previousGraphics;
  int[] targetPixels=new int[64*scale*64*scale];target.getRGB(targetPixels,0,64*scale,0,0,64*scale,64*scale);int minX=999,minY=999,maxX=-1,maxY=-1;
  for(int yy=0;yy<64*scale;yy++)for(int xx=0;xx<64*scale;xx++)if((targetPixels[yy*64*scale+xx]&0xffffff)==0x13579b){minX=Math.min(minX,xx);maxX=Math.max(maxX,xx);minY=Math.min(minY,yy);maxY=Math.max(maxY,yy);}
  ok(Math.abs(minX+maxX-(45*scale-1))<=1&&Math.abs(minY+maxY-(45*scale-1))<=1,"Visible artwork is centred despite transparent source margins");
  ok(maxX-minX+1==3*scale&&maxY-minY+1==5*scale,"Small icon pixels retain their native size and aspect");
  c.popup.notice("Thông tin dài","Dòng một\nDòng hai\nDòng ba\nDòng bốn\nDòng năm\nDòng sáu\nDòng bảy\nDòng tám\nDòng chín\nDòng mười\nDòng mười một\nDòng mười hai\nDòng mười ba\nDòng cuối");shot(c,"forge-long-popup");checkPopup(c);int lastScroll=c.popup.rows-c.popup.visibleRows;
  ok(lastScroll>0,"Long forge notice is scrollable");c.popup.key(0,8,false);ok(c.popup.scroll==1,"Keyboard scrolls long forge popup");
  c.popup.pointer(c.popup.left+30,c.popup.top+c.popup.height-45);ok(c.popup.scroll==2,"Touch scrolls long forge popup");
  while(c.popup.scroll<lastScroll)c.popup.key(0,8,false);ok(c.popup.lines[c.popup.scroll+c.popup.visibleRows-1].equals("Dòng cuối"),"Last line remains reachable");c.popup.dismiss();
  c.economy.supplies.local[5]=2;c.economy.supplies.local[6]=3;c.economy.offlineMaterials[4]=4;c.economy.offlineRanks[0]=2;c.economy.offlineStones=20;
  ok(c.economy.forgeChance(0,0,2,1,1,15,false)&&c.economy.supplies.local[5]==1&&c.economy.supplies.local[6]==3&&c.economy.offlineMaterials[4]==4,"Offline red15 consumes only its own stock");
  c.economy.fuseStones(1,1,5);ok(c.economy.supplies.local[6]==2&&c.economy.supplies.local[5]==1&&c.economy.offlineMaterials[4]==4,"Offline fusion consumes only yellow25");
  saved=new EconomyInventory(c);saved.load();ok(saved.supplies.local[5]==1&&saved.supplies.local[6]==2&&saved.offlineMaterials[4]==4,"Separate offline charm stocks survive reload");
  c.economy.supplies.local[5]=0;int heldStones=c.economy.offlineStones;ok(!c.economy.forgeChance(0,0,c.economy.offlineRanks[0],1,1,15,false)&&c.economy.offlineStones==heldStones,"Missing red15 cannot borrow red25 or yellow25");
  c.net.forgeExchangeVersion=3;c.net.craftLucky=true;c.net.craftLuckyPercent=15;c.net.economyKey="red15-wire";in=packet(c,"forgechance");in.skipBytes(6);ok(in.readBoolean()&&!in.readBoolean()&&in.readUTF().equals("red15-wire")&&in.readUnsignedByte()==15&&in.available()==0,"New strengthening wire identifies red15 explicitly");
  c.net.forgeExchangeVersion=2;in=packet(c,"forgechance");in.skipBytes(8);ok(in.readUTF().equals("red15-wire")&&in.available()==0,"Older strengthening wire format remains intact");
  c.net.forgeExchangeVersion=3;c.toastTicks=0;c.mode=6;c.shop.open();c.shop.focus=14;shot(c,"shop-buy-source");
  c.shop.selected=2;c.shop.activateWear();c.shop.activateWear();ok(!c.shop.cartOpen&&c.shop.buyCount()>0,"Adding equipment stages basket");var buyBox=c.shop.box(14);c.shop.pointer(buyBox[0]+3,buyBox[1]+10);ok(c.shop.cartOpen,"Source Buy button touch opens the equipment cart at its displayed location");c.shop.closeCart();
  c.shop.tab=3;c.stoneShop.focus=16;c.shop.focus=4;shot(c,"shop-charm-types");
  c.mode=18;c.forge.changeTab(0);ok(c.forge.tab==0,"Existing strengthen page remains accessible");c.forge.step=0;c.forge.focus=0;c.forge.info=true;shot(c,"strengthen-info");if(profile==3)ok(c.tooltip.lastBox[1]+c.tooltip.lastBox[3]<=180,"Forge tooltip fits native 640x360 height");c.forge.info=false;
  var legacyBytes=new ByteArrayOutputStream();var legacyOut=new DataOutputStream(legacyBytes);legacyOut.writeInt(2);for(int i=0;i<5;i++)legacyOut.writeInt(11+i);for(int n:ForgeExchangeRules.DEFAULT)legacyOut.writeInt(n);QuestLocalPayout.write("gunny-forge-supplies2",legacyBytes.toByteArray());var migrated=new ForgeSupplies(c);
  ok(Arrays.equals(migrated.local,new int[]{11,12,13,14,15,0,0}),"Offline version2 stock migrates without converting or losing old charms");migrated.local[5]=6;migrated.local[6]=7;migrated.save();ok(Arrays.equals(new ForgeSupplies(c).local,new int[]{11,12,13,14,15,6,7}),"Offline version3 keeps all seven stock slots");
  c.stop();System.out.println("PASS ForgeWorkshopUiCheck profile="+profile+": "+checks+" checks");System.exit(0);
 }
}

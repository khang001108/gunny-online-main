import java.nio.file.*;
import java.io.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Actual handset rendering and menu interactions, using an in-memory profile. */
public final class PlayerPresentationCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void arenaCard(DataOutputStream out,ArenaScreen.Entry e)throws IOException{
  out.writeUTF(e.id);out.writeUTF(e.name);out.writeInt(e.points);out.writeInt(e.xp);out.writeByte(e.sex);out.writeByte(e.skin);out.writeBoolean(e.custom);out.writeByte(e.mask);out.writeByte(e.weapon);for(int v:e.look)out.writeByte(v);out.writeInt(e.vip);out.writeByte(e.wing);out.writeByte(e.pet);
 }
 static void arenaDetail(DataOutputStream out,ArenaScreen.Entry e)throws IOException{
  out.writeByte(e.hidden);out.writeInt(e.wins);for(int v:e.ranks)out.writeByte(v);for(int i=0;i<5;i++){out.writeShort(e.jewels[i]);out.writeByte(e.jewelRanks[i]);}out.writeByte(e.auxiliary);
 }
 static void capture(PhoneCanvas c,String tag)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/presentation-review/"+tag+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});
  int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.inventory.load();
  UiSound ui=c.presentation.ui;
  ok(ui.observe(13)==UiSound.PANEL&&ui.observe(13)==0,"Sound003 only once for opening a bag");
  ok(ui.observe(10)==UiSound.PANEL&&ui.observe(13)==0,"Closing nested settings never replays parent open sound");
  ui.observe(0);ok(ui.observe(21)==UiSound.HOUSE,"Sound047 for arena buildings");ui.observe(0);
  ok(ui.changedSecond(0,60)&&!ui.changedSecond(0,60)&&ui.changedSecond(0,59),"One Sound014 per visible second");
  ui.observe(0);ok(!ui.changedSecond(0,59),"Frames do not reset countdown");
  ok(ui.changedSecond(1,59)&&!ui.changedSecond(1,59),"Loading countdown separate");
  ok(UiSound.resource(UiSound.PANEL)==3&&UiSound.resource(UiSound.HOUSE)==47&&UiSound.resource(UiSound.COUNTDOWN)==14&&UiSound.resource(UiSound.NAVIGATION)==43,"Exact source cues");
  c.tutorialDone=true;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.presentation.masterAudio=false;c.presentation.applyLevels();c.net.startupTried=true;
  c.customLook=true;c.wornMask=253;c.look[5]=18;c.loadLook();c.beginMatch(0);c.prepareBattleAssets();c.mode=1;c.game.over=false;c.game.unitCount=2;
  for(int a=0;a<2;a++){c.game.units[a].hp=c.game.units[a].maxHp=1000;c.game.units[a].npc=0;c.game.units[a].dead=false;}
  c.hitReactions.prepare();ok(c.hitReactions.eyes!=null&&c.hitReactions.black[0]!=null&&c.hitReactions.black[1]!=null,"Both black silhouettes");
  int[] silhouette=new int[c.hitReactions.black[0].getWidth()*c.hitReactions.black[0].getHeight()];c.hitReactions.black[0].getRGB(silhouette,0,c.hitReactions.black[0].getWidth(),0,0,c.hitReactions.black[0].getWidth(),c.hitReactions.black[0].getHeight());boolean ink=false;
  for(int pixel:silhouette){ok((pixel&0xffffff)==0,"Burn preserves alpha and sets RGB black");if((pixel>>>24)>0)ink=true;}ok(ink,"Mask retains silhouette");
  int seed=c.game.seed;c.hitReactions.serial=1;c.game.units[0].hp-=100;c.hitReactions.observe(System.currentTimeMillis());c.hitReactions.serial=0;c.game.units[1].hp-=80;c.hitReactions.observe(System.currentTimeMillis());
  ok(c.hitReactions.active(0)&&c.hitReactions.active(1),"Both reactions active");ok(c.game.seed==seed,"Visual reacts without gameplay RNG");
  for(int a=0;a<2;a++){c.game.units[a].x=220+a*95;c.game.units[a].y=210;}c.cameraX=110;c.cameraY=90;capture(c,"burn");
  c.hitReactions.until[0]=0;c.hitReactions.until[1]=0;
  PetCombat.Data pet=new PetCombat.Data();pet.species=0;pet.level=40;pet.mp=60;
  int slot=0;for(int id:PetPcCatalog.learned(0,40))if(PetPcCatalog.active(id)&&slot<4)pet.skills[slot++]=id;
  c.game.units[0].pet=pet;c.petBattle.prepare();capture(c,"pet-magic");
  int hp=c.game.units[0].hp;ok(!c.hitReactions.active(0)&&c.game.units[0].hp==hp&&c.look[5]==18,"Reaction expires without affecting equipment");
  c.game.over=true;c.game.winner=0;c.mode=5;c.presentation.sfxMode=1;c.presentation.tick();
  ok(c.presentation.resultPrelude()&&c.presentation.resultBadge(),"Muted result has badge");ok(c.presentation.resultBadgeUntil>c.presentation.resultIntroUntil,"Bounded badge interval");capture(c,"victory");
  c.game.winner=1;capture(c,"defeat");c.presentation.resultBadgeUntil=System.currentTimeMillis()-1;ok(!c.presentation.resultPrelude(),"Result proceeds");
  c.hitReactions.release();ok(c.hitReactions.eyes==null&&c.hitReactions.black[0]==null,"Release reaction textures");
  Set<Integer> maps=new HashSet<>();int prior=-1;for(int i=0;i<120;i++){int m=c.randomPvpMap();ok(MapCatalog.pvp(m)&&m!=prior,"Valid random map without immediate repeat");maps.add(m);prior=m;}ok(maps.size()>25,"Random map coverage");
  c.mode=0;c.toastTicks=0;c.offlineVip.exp=3300;c.experience=Progression.experienceForLevel(29);c.shoppingMoney=999999;c.openBag();
  c.bag.switchTab(1);capture(c,"bag-layout");
  c.bag.switchTab(0);c.bag.choose(4);c.keyPressed(54);ok(c.bag.focus==25&&c.bag.tab==0,"Right edge enters equipment tab");c.keyPressed(56);ok(c.bag.tab==2&&c.bag.focus==44,"Down switches to props and retains tab focus");capture(c,"bag-tabs");c.keyPressed(56);ok(c.bag.tab==1&&c.bag.focus==26,"Down switches to fashion tab");c.keyPressed(52);ok(c.bag.focus==0&&c.bag.tab==1,"Left enters selected tab");
   PetState fragments=c.pets.state();for(int i=0;i<PetPcCatalog.COUNT;i++)fragments.fragments[i]=1;c.bag.switchTab(2);ok(c.bag.lastPage()>0,"Multiple real inventory pages");c.keyPressed(32);ok(c.bag.tab==2&&c.bag.page==1,"Space changes page only");capture(c,"bag-pages");while(c.bag.page<c.bag.lastPage())c.keyPressed(32);c.keyPressed(32);ok(c.bag.page==0&&c.bag.tab==2,"Space wraps page");
  var picker=c.quests.gifts.quantityPicker;picker.open(20);ok(picker.mark(0)==1&&picker.mark(1)==5&&picker.mark(2)==10&&picker.mark(3)==15&&picker.mark(4)==20,"Actual quantity ticks");c.pointerPressed(c.ox+105*c.s,c.oy+(picker.y()+59)*c.s);c.pointerReleased(c.ox+105*c.s,c.oy+(picker.y()+59)*c.s);capture(c,"quantity-slider");ok(picker.value==10,"Slider midpoint");picker.setAt(161);ok(picker.value==20,"Slider maximum");c.popup.dismiss();
  QuestBook book=c.quests.local.book;book.addParcel(0,7,500,1000);QuestParcel single=null;for(QuestParcel p:book.parcels)if(p!=null&&p.same(0,7,500,1000))single=p;ok(single!=null,"Single gift lot exists");for(int i=0;i<11;i++)book.addParcel(0,7,1000,2000);c.quests.gifts.use(single.id);ok(c.popup.action==QuestInventory.QUANTITY&&picker.max==1&&picker.total>=12,"Single lot uses same quantity slider");capture(c,"quantity-single-lot");picker.point(290,picker.y()+10);ok(!c.popup.opened,"Quantity close button");
  c.bag.openPet();PetState state=c.pets.state();state.gp[0]=PetPcCatalog.XP[28];state.hunger[0]=10000;state.active=0;state.items[0]=2;int[] learned=PetPcCatalog.learned(0,29);for(int i=0;i<Math.min(4,learned.length);i++)state.equipped[0][i]=learned[i];c.bag.pet.choice=0;capture(c,"pet-round-slots");for(int i=0;i<30;i++)state.items[i]=1;c.keyPressed(32);ok(c.bag.pet.goodsPosition()/25==1,"Pet Space advances goods page");c.keyPressed(32);ok(c.bag.pet.goodsPosition()/25==0,"Pet Space wraps goods page");
  var round=c.bag.pet.skillIcon(learned[0],16,true);int[] rgb=new int[round.getWidth()*round.getHeight()];round.getRGB(rgb,0,round.getWidth(),0,0,round.getWidth(),round.getHeight());ok((rgb[0]>>>24)==0&&(rgb[round.getWidth()-1]>>>24)==0,"Skill icon corners transparent");
  c.bag.pet.release();c.openShop();c.shoppingMoney=999999;c.shop.selectTab(1);c.shop.chooseCategory(4);c.shop.selected=1;c.shop.previewArmed=true;c.shop.activateWear();if(c.shop.buyCount()==0){c.shop.selected=2;c.shop.previewArmed=true;c.shop.activateWear();}ok(!c.shop.cartOpen&&c.shop.buyCount()==1,"Wear remains in shopping basket");
  c.shop.selectTab(0);c.shop.chooseCategory(9);int ring=JewelryShop.item(0);c.jewels.buy(ring);ok(c.popup.action==QuestInventory.QUANTITY&&c.popup.opened,"Jewelry quantity slider");picker.value=3;picker.confirm();ok(!c.shop.cartOpen&&c.shop.buyCount()==2&&c.shop.pickedJewels[ring]==3,"Jewelry stays in basket");
  c.shop.selectTab(3);c.stoneShop.group=0;c.stoneShop.focus=0;int prop=c.stoneShop.selectedType();c.shop.chooseProp(prop);ok(c.popup.action==QuestInventory.QUANTITY&&c.popup.opened,"Consumable quantity uses common slider");picker.value=2;picker.confirm();ok(!c.shop.cartOpen&&c.shop.buyCount()==3,"Consumable stays in basket");capture(c,"shop-props");
  c.shop.checkout();ok(c.shop.cartOpen&&c.shop.cartCount==3&&c.shop.cartMode==4,"All categories in one purchase review");capture(c,"shop-cart");int propRow=-1;for(int i=0;i<c.shop.cartCount;i++)if(c.shop.cartKinds[i]==ShopScreen.PROP_ROW)propRow=i;ok(propRow>=0,"Consumable row exists");c.shop.checkedMask=1<<propRow;int oldStock=c.stoneShop.stock(prop),wallet=c.shoppingMoney;long charge=c.shop.checkedTotal();c.shop.confirmCart();while(c.shop.batchBuying)c.shop.tickPurchases();ok(c.stoneShop.stock(prop)==oldStock+2&&c.shoppingMoney==wallet-charge&&c.shop.buyCount()==2,"Only checked items are paid and remaining selections survive");
  c.shop.checkout();ok(c.shop.cartOpen&&c.shop.cartCount==2,"Remaining items can be paid together");int jewelryBefore=c.shop.stockFor(ShopScreen.JEWEL_ROW,ring);wallet=c.shoppingMoney;charge=c.shop.checkedTotal();c.shop.confirmCart();for(int k=0;k<10&&c.shop.batchBuying;k++)c.shop.tickPurchases();ok(c.shop.buyCount()==0&&c.shop.stockFor(ShopScreen.JEWEL_ROW,ring)==jewelryBefore+3&&c.shoppingMoney==wallet-charge,"Mixed wear and jewelry purchase finishes and clears checked rows");
  c.mode=18;c.forge.open();c.forge.tab=0;c.keyPressed(52);ok(c.forge.tabsFocused,"Forge arrow enters tabs");c.keyPressed(56);ok(c.forge.tab==2&&c.forge.tabsFocused,"Forge down selects transfer");c.keyPressed(56);ok(c.forge.tab==1&&c.forge.tabsFocused,"Forge down selects fusion");c.keyPressed(13);ok(!c.forge.tabsFocused&&c.forge.tab==1,"OK enters forge tab");c.keyPressed(32);ok(c.forge.tab==1,"Forge Space changes pages, not tabs");capture(c,"forge-pages");
  c.forge.changeTab(0);capture(c,"forge-strength-layout");
  ok(c.forge.bagX(174)>=c.forge.contentX(35)+c.forge.left.getWidth()/c.s,"Forge panels meet without overlap");
  ok(c.forge.bagX(174)+c.forge.inventoryPanel.getWidth()/c.s<=311&&c.forge.panelY()+c.forge.inventoryPanel.getHeight()/c.s<c.viewHeight()-3,"Forge panels within the frame");
  c.mode=0;c.quests.guide.close();c.presentation.settings=true;capture(c,"settings-header");c.presentation.settings=false;
  c.quests.openBoard();capture(c,"quest-header");c.quests.closeBoard();c.battleAchievements.open();capture(c,"achievement-header");c.battleAchievements.close();
  c.toastTicks=0;c.arena.open();capture(c,"arena-header");int usedBefore=c.arena.local.used;ArenaScreen.Entry opponent=c.arena.entries[c.arena.selected+1];c.keyPressed(13);ok(c.arena.profileEntry==opponent&&c.arena.local.used==usedBefore&&!c.arena.battleActive,"First OK opens opponent inspection without consuming an attempt");ok(c.net.social.infoName.equals(opponent.name)&&c.net.social.infoMask==opponent.mask,"Inspection uses opponent equipped appearance");capture(c,"arena-profile");c.keyPressed(56);c.keyPressed(13);ok(c.net.social.itemInfo&&c.arena.local.used==usedBefore,"Gear inspection is read-only");c.keyPressed(-7);ok(c.arena.opened&&c.arena.profileEntry==null&&c.arena.local.used==usedBefore,"Back returns to same arena board");int[] arenaSlot=c.arena.slot(1);c.arena.pointer(arenaSlot[0]+2,arenaSlot[1]+2);ok(c.arena.profileEntry==c.arena.entries[2]&&c.arena.local.used==usedBefore,"Touch opens the selected opponent profile");c.arena.closeProfile();
  ArenaScreen.Entry leader=c.arena.entries[0],detail=c.arena.entries[1];detail.jewels[0]=23;detail.jewelRanks[0]=7;detail.ranks[0]=5;detail.pet=0;detail.auxiliary=BattleProps.AEGIS;detail.hidden=1;detail.wins=12;
  ByteArrayOutputStream arenaWire=new ByteArrayOutputStream();DataOutputStream arenaOut=new DataOutputStream(arenaWire);arenaOut.writeInt(20);arenaOut.writeByte(5);arenaOut.writeInt(2);arenaOut.writeByte(0);arenaOut.writeByte(1);arenaCard(arenaOut,c.arena.entries[0]);arenaOut.writeByte(1);arenaCard(arenaOut,detail);byte[] oldWire=arenaWire.toByteArray();
  c.arena.read(new DataInputStream(new ByteArrayInputStream(oldWire)));ok(!c.arena.entries[1].detailsKnown,"Legacy Arena board can still be read");c.arena.openProfile();ok(c.arena.profileEntry!=null&&c.net.social.arenaGear[5]!=null,"Legacy card displays known Pet and appearance");c.arena.closeProfile();
  arenaOut.writeByte(ArenaScreen.PROFILE_DETAILS);arenaOut.writeByte(2);arenaDetail(arenaOut,leader);arenaDetail(arenaOut,detail);byte[] extendedWire=arenaWire.toByteArray();c.arena.read(new DataInputStream(new ByteArrayInputStream(extendedWire)));c.arena.openProfile();ok(c.arena.profileEntry.detailsKnown&&c.net.social.infoRanks[0]==5&&c.net.social.arenaGear[0]!=null&&c.net.social.arenaGear[6]!=null,"Extended Online profile exposes actual upgraded jewelry, weapon ranks, auxiliary item");capture(c,"arena-profile-online");c.arena.closeProfile();c.arena.opened=false;
  c.openShop();c.gender=1;c.shop.trialCustom=true;c.shop.trialMask=29;c.shop.trialLook[1]=13;c.shop.trialLook[2]=18;c.shop.chooseCategory(4);c.shop.selectTab(1);c.shop.chooseCategory(4);c.shop.selected=18;c.shop.page=18/6;c.shop.focus=0;c.shop.previewSelected();c.toastTicks=0;ok(!HairArt.trimmed(1,29,13)&&c.layerName(1,2,18,29,"cutin",13).equals("cutin1_3_18"),"Red headband uses full butterfly hairstyle");ok(HairArt.trimmed(1,29,4),"Closed witch hat still uses the trimmed hairstyle");capture(c,"shop-headband");c.shop.leave();c.mode=0;

  final int[] chosen={0};picker.openCustom("Quantity",20,new InlineText.Done(){public void accept(String v){chosen[0]=Integer.parseInt(v);}});ok(c.popup.options.length==1,"Quantity confirmation is the only footer button");picker.point(250,picker.y()+94);ok(c.popup.opened&&chosen[0]==0,"Empty footer does not confirm or cancel");picker.value=10;picker.point(160,picker.y()+94);ok(chosen[0]==10&&!c.popup.opened,"Centered confirm uses the selected amount");
  picker.openCustom("Hold",184,new InlineText.Done(){public void accept(String v){}});c.keyPressed(54);int first=picker.value;long now=System.currentTimeMillis();c.tickSliderHold(now+450);int early=picker.value-first;first=picker.value;c.tickSliderHold(now+4400);ok(early>0&&picker.value-first>early,"Quantity hold accelerates");int stopped=picker.value;c.keyReleased(54);c.tickSliderHold(now+5000);ok(picker.value==stopped,"Release stops hold");c.popup.dismiss();
  c.presentation.settings=true;c.presentation.controls.begin();c.presentation.controls.tab=0;c.presentation.controls.focus=3;c.presentation.controls.change(10);c.keyPressed(54);now=System.currentTimeMillis();first=c.presentation.controls.value();c.tickSliderHold(now+450);early=c.presentation.controls.value()-first;first=c.presentation.controls.value();c.tickSliderHold(now+2500);ok(early>0&&c.presentation.controls.value()-first>early,"Settings hold accelerates");c.keyReleased(54);c.presentation.controls.finish(false);
  c.mode=0;c.arena.open();usedBefore=c.arena.local.used;c.arena.openProfile();int[] challenge=c.net.social.arenaChallengeBox();c.arena.pointer(challenge[0]+2,challenge[1]+2);ok(c.arena.local.used==usedBefore+1&&c.arena.battleActive&&c.resetPending,"Only the explicit challenge button starts the match and consumes an attempt");
  System.out.println("PASS PlayerPresentationCheck: "+checks+" checks");c.stop();System.exit(0);
 }
}

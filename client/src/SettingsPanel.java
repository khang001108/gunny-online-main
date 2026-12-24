import javax.microedition.lcdui.Image;

/** PC settings artwork; two tabs, real volume/effect controls and commit/cancel. */
final class SettingsPanel {
 final PhoneCanvas c;final GamePresentation p;
 int tab,focus,scroll,drag=-1;boolean opened,dataLocationAvailable;int[] saved=new int[13];
 Image frame,button,tabOn,tabOff,section,rail,fill,empty,thumb,thumbOff;
 WideModalArt scrollArt;boolean scrollDrag;
 static final int W=188;
 int width(){return c.wideLayout!=null?204:W;}
 SettingsPanel(PhoneCanvas canvas,GamePresentation owner){c=canvas;p=owner;}
 int h(){return Math.min(238,c.viewHeight()-2);}int x(){return (320-width())/2;}int y(){return (c.viewHeight()-h())/2;}
 int bottom(){return y()+h()-27;}int body(){return y()+(c.wideLayout!=null?51:48);}
 boolean supportsDataLocation(){return false;}
 void selectDataLocation(){}
 void begin(){if(opened)return;opened=true;dataLocationAvailable=supportsDataLocation();tab=focus=scroll=0;drag=-1;scrollDrag=false;
  saved[0]=p.music?1:0;saved[1]=p.effects?1:0;saved[2]=p.sfx?1:0;saved[3]=p.showFps?1:0;saved[4]=p.vibration?1:0;
  saved[5]=p.musicVolume;saved[6]=p.sfxVolume;saved[7]=p.effectsLevel;saved[8]=p.explosionEffects?1:0;saved[9]=p.vibrationLevel;saved[10]=p.masterAudio?1:0;saved[11]=p.masterVolume;saved[12]=p.showKeyHints?1:0;
 }
 void finish(boolean apply){
  c.stopSliderHold();
  if(!apply){p.music=saved[0]!=0;p.effects=saved[1]!=0;p.sfx=saved[2]!=0;p.showFps=saved[3]!=0;p.vibration=saved[4]!=0;p.musicVolume=saved[5];p.sfxVolume=saved[6];p.effectsLevel=saved[7];p.explosionEffects=saved[8]!=0;p.vibrationLevel=saved[9];p.masterAudio=saved[10]!=0;p.masterVolume=saved[11];p.showKeyHints=saved[12]!=0;}
  else p.save();
  if(!p.vibration||p.vibrationLevel==0)p.cancelVibration();
  p.applyLevels();p.settings=false;c.popup.resumeOffline();opened=false;drag=-1;scrollDrag=false;
 }
 void load(){if(frame!=null&&frame.getHeight()==h()*c.s)return;
  frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),width(),h(),c.s);
  button=NativeUi.fit(c.combatRoomArt("popup751-button"),64*c.s,20*c.s,5*c.s);
  tabOn=NativeUi.fit(c.combatRoomArt("popup751-button"),78*c.s,19*c.s,5*c.s);
  tabOff=NativeUi.fit(c.combatRoomArt("popup751-button"),78*c.s,19*c.s,4*c.s);
  tabOff=dim(tabOff);
  section=c.combatRoomArt("settingspc-section");rail=c.combatRoomArt("settingspc-rail");fill=c.combatRoomArt("settingspc-fill");empty=c.combatRoomArt("settingspc-empty");thumb=c.combatRoomArt("settingspc-thumb");thumbOff=dim(thumb);
 }
 Image dim(Image im){int w=im.getWidth(),h=im.getHeight();int[] rgb=new int[w*h];im.getRGB(rgb,0,w,0,0,w,h);for(int i=0;i<rgb.length;i++){int v=rgb[i],r=(v>>16)&255,g=(v>>8)&255,b=v&255;int gray=(r*3+g*6+b)/15;rgb[i]=(v&0xff000000)|(gray<<16)|(gray<<8)|gray;}return Image.createRGBImage(rgb,w,h,true);}
 void label(String text,int px,int py){c.pcText(text,px,py);}
 void check(String text,boolean on,int px,int py){c.ui.checkbox(on,px,py,14);label(text,px+18,py+3);}
 void band(String text,int py){c.img(section,x()+12,py);label(text,x()+16,py+1);}
 void slider(int id,int value,int py,boolean enabled){
  int px=x()+12;drawSlider(c,rail,empty,fill,enabled?thumb:thumbOff,px,py,value,enabled);
  if(id>=0)label(value+"%",x()+139,py-14);
  if(focus==id)c.drawSelectionGlow(px-1,py-1,166,23);
 }
 static void drawSlider(PhoneCanvas c,Image rail,Image empty,Image fill,Image thumb,int px,int py,int value,boolean enabled){
  c.img(rail,px,py);c.img(empty,px+20,py+5);
  int cx=c.g.getClipX(),cy=c.g.getClipY(),cw=c.g.getClipWidth(),ch=c.g.getClipHeight();
  if(enabled&&value>0){c.g.clipRect(c.ox+(px+20)*c.s,c.oy+(py+5)*c.s,124*c.s*value/100,12*c.s);c.img(fill,px+20,py+5);c.g.setClip(cx,cy,cw,ch);}
  c.img(thumb,px+11+112*value/100,py+4);
 }
 void draw(){begin();load();boolean wide=c.wideLayout!=null;if(wide)c.wideLayout.direct=true;
  try{c.all();c.img(frame,x(),y());HeaderArt.panel(c,HeaderArt.PANEL_SETTINGS,x()+11,y()+13);c.img(p.settingsClose,x()+width()-26,y()+6);
   for(int i=0;i<2;i++){c.img(tab==i?tabOn:tabOff,x()+13+(width()-W)/2+i*80,y()+27);c.pcCenter(i==0?"Tính năng":"Âm thanh",x()+52+(width()-W)/2+i*80,y()+32);}
   int cx=c.g.getClipX(),cy=c.g.getClipY(),cw=c.g.getClipWidth(),ch=c.g.getClipHeight();c.g.clipRect(c.ox+(x()+8)*c.s,c.oy+body()*c.s,(width()-(wide?25:16))*c.s,(bottom()-body()-2)*c.s);
   int t=body()-scroll;
   if(tab==0){
    band("Thiết lập hiển thị",t);check("Hiệu ứng vũ khí",p.effects,x()+14,t+18);check("Hiệu ứng nổ",p.explosionEffects,x()+14,t+38);check("Hiện FPS",p.showFps,x()+101,t+38);
    label("Chất lượng hiệu ứng",x()+16,t+61);slider(3,p.effectsLevel,t+76,p.effects);
    check("Hiện phím tắt",p.showKeyHints,x()+14,t+110);if(focus==4)c.drawSelectionGlow(x()+12,t+108,164,20);
    band("Thiết lập tính năng",t+132);label("Gán phím điều khiển",x()+17,t+152);if(focus==5)c.drawSelectionGlow(x()+12,t+148,164,20);
    label(c.onlineAccount()?"Đăng xuất":p.canResetOffline()?"Khôi phục Offline":"Thông tin phiên bản",x()+17,t+170);if(focus==6)c.drawSelectionGlow(x()+12,t+166,164,20);
    if(dataLocationAvailable){label("Đường dẫn dữ liệu",x()+17,t+190);if(focus==7)c.drawSelectionGlow(x()+12,t+186,164,20);}
    if(focus<3)c.drawSelectionGlow(x()+12+(focus==2?87:0),t+(focus==0?16:36),focus==0?164:focus==1?85:78,20);
   }else{
    band("Thiết lập âm thanh",t);
    check("Âm thanh tổng",p.masterAudio,x()+14,t+18);slider(1,p.masterVolume,t+32,p.masterAudio);
    check("Nhạc nền",p.music,x()+14,t+53);slider(3,p.musicVolume,t+67,p.music&&p.masterAudio);
    check("Hiệu ứng âm thanh",p.sfx,x()+14,t+88);slider(5,p.sfxVolume,t+102,p.sfx&&p.masterAudio);
    check("Rung",p.vibration,x()+14,t+123);slider(7,p.vibrationLevel,t+137,p.vibration);
    if(focus<8&&focus%2==0)c.drawSelectionGlow(x()+12,t+16+35*(focus/2),164,20);

   }
   c.g.setClip(cx,cy,cw,ch);
   {if(scrollArt==null)scrollArt=new WideModalArt(c);int sx=x()+width()-15,sy=body(),end=bottom()-3,trackH=end-sy-20;
    scrollArt.img("invite-up",sx,sy,10,10);scrollArt.img("invite-track",sx,sy+10,10,trackH);scrollArt.img("invite-down",sx,end-10,10,10);
    scrollArt.img("invite-thumb",sx+1,sy+10+scroll*Math.max(0,trackH-14)/maxScroll(),8,14);
    if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);
   }
   c.img(button,x()+18+(width()-W)/2,bottom()+2);c.pcCenter("Xác nhận",x()+50+(width()-W)/2,bottom()+7);c.img(button,x()+106+(width()-W)/2,bottom()+2);c.pcCenter("Hủy",x()+138+(width()-W)/2,bottom()+7);
   int count=count();if(focus>=count)c.drawSelectionGlow(x()+(focus==count?17:105),bottom()+1,66,22);
  }finally{if(wide)c.wideLayout.direct=false;}
 }
 int count(){return tab==0?(dataLocationAvailable?8:7):8;}
 int maxScroll(){return Math.max(1,(tab==0?(dataLocationAvailable?212:192):169)-(bottom()-body()-2));}
 void scrollTo(int py){int t=body()+10,h=Math.max(1,bottom()-3-body()-20-14);scroll=Battle.clamp((py-t-7)*maxScroll()/h,0,maxScroll());}
 void visible(){int pos=tab==0?(focus==0?18:focus<3?38:focus==3?76:focus==4?110:focus==5?152:focus==6?170:190):(18+35*(focus/2)+(focus%2==1?14:0));int room=bottom()-body()-3;
  if(focus>=count())return;if(pos-scroll<0)scroll=pos;else if(pos+32-scroll>room)scroll=pos+32-room;scroll=Battle.clamp(scroll,0,maxScroll());
 }
 void change(int value){value=Battle.clamp(value,0,100);if(tab==0){p.setEffectsLevel(value);}else if(focus==1)p.masterVolume=value;else if(focus==3)p.musicVolume=value;else if(focus==5)p.sfxVolume=value;else if(focus==7){p.vibrationLevel=value;if(value==0)p.cancelVibration();}p.applyLevels();}
 int value(){return tab==0?p.effectsLevel:focus==1?p.masterVolume:focus==3?p.musicVolume:focus==7?p.vibrationLevel:p.sfxVolume;}
 boolean isSlider(){return tab==0?focus==3:(focus==1||focus==3||focus==5||focus==7);}
 void activate(){
  if(focus==count()){finish(true);return;}if(focus==count()+1){finish(false);return;}
  if(tab==0){if(focus==0)p.setEffectsLevel(p.effects?0:100);else if(focus==1)p.explosionEffects=!p.explosionEffects;else if(focus==2)p.showFps=!p.showFps;else if(focus==4)p.showKeyHints=!p.showKeyHints;else if(focus==5)c.keyBindings.open();else if(focus==6){if(c.onlineAccount()||p.canResetOffline()){finish(true);p.lastOption();}else c.message("Gunny Java "+c.app.appVersion());}else if(focus==7&&dataLocationAvailable)selectDataLocation();}
  else if(focus==0)p.masterAudio=!p.masterAudio;else if(focus==2)p.music=!p.music;else if(focus==4)p.sfx=!p.sfx;else if(focus==6){p.vibration=!p.vibration;if(p.vibration)p.vibrate(140);else p.cancelVibration();}p.applyLevels();
 }
 void key(int key,int dir,boolean ok){begin();if(key==-6){finish(true);return;}if(key==-7){finish(false);return;}if(key=='1'||key=='2'||key=='*'){tab=key=='*'?1-tab:key-'1';focus=scroll=0;return;}
  if(dir==4||dir==8){focus=(focus+(dir==4?count()+1:1))%(count()+2);visible();}
  else if(dir==1||dir==2){if(isSlider()){change(Battle.clamp(value()+(dir==1?-5:5),0,100));if(tab==1&&focus==7)p.vibrate(140);}else{tab=1-tab;focus=scroll=0;}}
  else if(ok)activate();
 }
 boolean point(int px,int py){begin();if(px<x()||px>=x()+width()||py<y()||py>=y()+h()){finish(false);return true;}if(px>=x()+width()-27&&py<y()+25){finish(false);return true;}
  if(py>=y()+27&&py<y()+47){tab=px<160?0:1;focus=scroll=0;return true;}
  if(py>=bottom()){if(px<160)finish(true);else finish(false);return true;}
  if(px>=x()+width()-17&&py>=body()&&py<bottom()){if(py<body()+10)scroll=Math.max(0,scroll-20);else if(py>=bottom()-13)scroll=Math.min(maxScroll(),scroll+20);else{scrollDrag=true;scrollTo(py);}return true;}
  int local=py-body()+scroll;
  if(px<x()||px>=x()+width()||py<y()||py>=y()+h()){finish(false);return true;}
  if(py<body()||local<16)return true;
  if(tab==0)focus=local<34?0:local<59?(px<x()+98?1:2):local<108?3:local<130?4:local<165?5:local<186||!dataLocationAvailable?6:7;
  else focus=local<31?0:local<53?1:local<67?2:local<88?3:local<102?4:local<123?5:local<137?6:7;
  if(isSlider()){drag=focus;move(px);}else activate();visible();return true;
 }
 void move(int px){if(drag>=0){focus=drag;change(Battle.clamp((px-x()-32)*100/124,0,100));}}
 void move(int px,int py){if(scrollDrag)scrollTo(py);else move(px);}
 void release(){if(tab==1&&drag==7)p.vibrate(140);drag=-1;scrollDrag=false;}
}

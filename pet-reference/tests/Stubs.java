import javax.microedition.lcdui.Image;
class BagScreen { final PhoneCanvas c=new PhoneCanvas();boolean wide;Image close;boolean wideBag(){return wide;}void load(){}void loadPcSkinForPet(boolean b){}Image petFrame(boolean b){return null;}void switchTab(int tab){} }
class PhoneCanvas {boolean online;int experience=25;Native360Layout wideLayout=new Native360Layout();GamePresentation presentation=new GamePresentation();boolean onlineAccount(){return online;}void clip(int x,int y,int w,int h){}void drawMenuBackground(){}void img(Image i,int x,int y){}void pcText(String s,int x,int y){}void pcCenter(String s,int x,int y){}String pcShort(String s,int w){return s;}Image combatRoomArt(String s){return null;}void rect(int x,int y,int w,int h,int col){}void button(String s,int x,int y,int w,int h,boolean b){}void drawItemSelection(int x,int y,int w,int h,boolean b){}void all(){}int pcWidth(String s){return s.length()*6;}void message(String s){} }
class Native360Layout {boolean direct;void control(int a,int b,int c,int d,int e,int f,int g,int h){}}
class GamePresentation{int sound;void cue(int i){sound=i;}}
class Progression{static int level(int x){return x;}}

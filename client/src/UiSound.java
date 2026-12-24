/** Original Flash menu cues, isolated from combat event IDs and frame redraws. */
final class UiSound {
 static final int PANEL=180,HOUSE=181,COUNTDOWN=182,NAVIGATION=183;
 final PhoneCanvas c;
 final int[] stack=new int[8];int depth,lastChannel=-1,lastSeconds=-1;
 UiSound(PhoneCanvas canvas){c=canvas;}
 static boolean transition(int event){return event==8||event==PANEL||event==HOUSE;}
 static boolean group(int event){return event==8||original(event);}
 static boolean original(int event){return event>=PANEL&&event<=NAVIGATION;}
 static int resource(int event){return event==PANEL?3:event==HOUSE?47:event==NAVIGATION?43:14;}
 int surface(){
  if(c.presentation.boot!=2)return 0;
  if(c.presentation.settings)return 10;
  if(c.mode==6)return 12;
  if(c.mode==8)return c.bag.pet.opened?14:13;
  if(c.net.social.opened&&(c.mode==0||c.mode==10||c.mode==15||c.mode==16||c.mode==19))return 11;
  if(c.mode==0&&c.arena.opened)return 21;
  if(c.mode==0&&c.ranking.opened)return 22;
  if(c.mode==0&&c.battleAchievements.opened)return 23;
  if(c.quests.opened||c.quests.guide.opened)return 24;
  if(c.mode==0&&c.offlineLobby.opened)return 25;
  if(c.mode==10||c.mode==12||c.mode==13||c.mode==16||c.mode==17||c.mode==18||c.mode==19)return 30+c.mode;
  return 0;
 }
 int observe(int key){
  if(key==0){depth=0;return 0;}
  if(depth>0&&stack[depth-1]==key)return 0;
  for(int i=0;i<depth;i++)if(stack[i]==key){depth=i+1;return 0;}
  if(depth==stack.length){for(int i=1;i<depth;i++)stack[i-1]=stack[i];depth--;}
  stack[depth++]=key;return key<20?PANEL:HOUSE;
 }
 void inputFinished(boolean click){int event=observe(surface());if(event!=0)c.presentation.cue(event);else if(click)c.presentation.cue(8);}
 void navigation(){c.presentation.cue(NAVIGATION);}
 void tick(){int cue=observe(surface());if(cue>0)c.presentation.cue(cue);}
 boolean changedSecond(int channel,int seconds){
  if(seconds<0){lastChannel=lastSeconds=-1;return false;}
  if(channel==lastChannel&&seconds==lastSeconds)return false;
  lastChannel=channel;lastSeconds=seconds;return seconds>0;
 }
 void countdown(int channel,int seconds){if(changedSecond(channel,seconds))c.presentation.cue(COUNTDOWN);}
}

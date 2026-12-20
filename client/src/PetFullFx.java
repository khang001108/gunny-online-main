import javax.microedition.lcdui.Image;
/** Source FX pages share a six-page cache, regardless of catalog size. */
final class PetFullFx {
 private final Image[] cache=new Image[6];private final String[] keys=new String[6];int next;
 private final int[] playing=new int[6],seen=new int[6],ticks=new int[6],turn=new int[6];private final long[] at=new long[6];
 void clear(){for(int i=0;i<6;i++){cache[i]=null;keys[i]=null;playing[i]=-1;seen[i]=turn[i]=-1;ticks[i]=0;}next=0;}
 Image page(PhoneCanvas c,int effect,int page){String key="petfull-fx-"+PetFullFxData.NAME[effect]+"-"+page;for(int i=0;i<6;i++)if(key.equals(keys[i]))return cache[i];Image image=c.combatRoomArt(key);keys[next]=key;cache[next]=image;next=(next+1)%6;return image;}
 int warm(PhoneCanvas c,PetCombat.Data p,int budget){if(p==null)return budget;int bytes=256*256*c.s*c.s*4;for(int i=0;i<4;i++){if(p.skills[i]<100)continue;int e=PetFullFxData.skill(p.skills[i]);if(e<0)continue;for(int n=0;n<(PetFullFxData.COUNT[e]+15)/16;n++){if(bytes>budget)break;page(c,e,n);budget-=bytes;}}return budget;}
 void observe(int actor,PetCombat.Data p,long now){if(p.fx<100)return;boolean changed=p.fx!=seen[actor]||p.usedTurn!=turn[actor]||p.fxTicks>ticks[actor];seen[actor]=p.fx;turn[actor]=p.usedTurn;ticks[actor]=p.fxTicks;if(changed&&p.fxTicks>0){playing[actor]=PetFullFxData.skill(p.fx);at[actor]=now;}}
 void draw(PhoneCanvas c,int actor,int x,int y,long now){int e=playing[actor];if(e<0)return;long age=Math.max(0,now-at[actor]);int frame=(int)(age*PetFullFxData.FPS[e]/1000);if(frame>=PetFullFxData.COUNT[e]){playing[actor]=-1;return;}Image image=page(c,e,frame/16);if(image!=null)c.part(image,frame%4*64,frame%16/4*64,64,64,x-32,y-48,false);}
}

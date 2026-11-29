import java.io.*;
/** Bounded ledger. New reward metadata is snapshotted; version 1 saves remain readable. */
final class QuestBook {
 static final int VERSION=2,BASE=45,CUSTOM=32,DEFS=77,ROWS=89,REWARDS=12;
 static final String[] CATEGORIES={"Cố định","Hằng ngày","Hằng tuần","Tuần hoàn","Thành tựu"};
 static final class Def {
  int id,target,minLevel,maxLevel=70,metric,category;boolean enabled=true,autoRewards=true,present;String name,description;
  final int[][] rewards=new int[5][REWARDS],rewardMax=new int[5][REWARDS],icons=new int[5][REWARDS];
  Def(int n){id=n;present=n<BASE;if(n>=BASE){target=1;minLevel=1;metric=QuestData.PVP_WIN;category=1;name="Nhiệm vụ mới";description="Thắng một trận PVP";enabled=false;autoRewards=false;return;}
   target=QuestData.TARGET[n];minLevel=QuestData.MIN_LEVEL[n];metric=QuestData.METRIC[n];category=QuestData.category(n);name=QuestData.NAMES[n];description=QuestData.DESCRIPTIONS[n];
   for(int c=0;c<5;c++){QuestGifts.defaults(rewards[c],rewardMax[c],icons[c],n,c,1);for(int i=0;i<REWARDS;i++)icons[c][i]=0;}
  }
 }
 static final class Row {
  int slot,id,category,target,progress,tier,round,metric,level=1,roll;boolean claimed;String name="",description="",ticket="";
  final int[] reward=new int[REWARDS],rewardMax=new int[REWARDS],icons=new int[REWARDS];
  boolean ready(){return !claimed&&progress>=target;}
  void write(DataOutputStream o)throws IOException{write(o,2);}
  void write(DataOutputStream o,int version)throws IOException{o.writeByte(slot);o.writeByte(id);o.writeByte(category);o.writeInt(target);o.writeInt(progress);o.writeByte(tier);o.writeInt(round);o.writeBoolean(claimed);o.writeUTF(name);o.writeUTF(description);o.writeUTF(ticket);for(int i=0;i<(version==1?11:REWARDS);i++)o.writeInt(reward[i]);if(version>=2){o.writeByte(metric);o.writeByte(level);o.writeInt(roll);for(int i=0;i<REWARDS;i++){o.writeInt(Math.max(reward[i],rewardMax[i]));o.writeByte(icons[i]);}}}
  static Row read(DataInputStream in)throws IOException{return read(in,2);}
  static Row read(DataInputStream in,int version)throws IOException{Row r=new Row();r.slot=in.readUnsignedByte();r.id=in.readUnsignedByte();r.category=in.readUnsignedByte();r.target=in.readInt();r.progress=in.readInt();r.tier=in.readUnsignedByte();r.round=in.readInt();r.claimed=in.readBoolean();r.name=in.readUTF();r.description=in.readUTF();r.ticket=in.readUTF();if(r.slot>=ROWS||r.id>=DEFS||version==1&&r.id>=BASE||r.category>4||r.target<1||r.tier>4||r.name.length()>80||r.description.length()>240)throw new IOException("Sai nhiệm vụ");for(int i=0;i<(version==1?11:REWARDS);i++){r.reward[i]=in.readInt();r.rewardMax[i]=r.reward[i];if(r.reward[i]<0||r.reward[i]>999999)throw new IOException("Sai thưởng");}if(version>=2){r.metric=in.readUnsignedByte();r.level=in.readUnsignedByte();r.roll=in.readInt();if(r.metric>=QuestData.COUNT||r.level<1||r.level>70)throw new IOException("Sai điều kiện");for(int i=0;i<REWARDS;i++){r.rewardMax[i]=in.readInt();r.icons[i]=in.readUnsignedByte();if(r.rewardMax[i]<r.reward[i]||r.rewardMax[i]>999999||!QuestGifts.valid(r.icons[i],i))throw new IOException("Sai quà");}}else r.metric=QuestData.METRIC[r.id];return r;}
 }
 final Row[] rows=new Row[ROWS];final int[] totals=new int[QuestData.COUNT];int scope,day=-1,week=-1,cycleClaims,weaponMask,mapMask,drawSeed;long storySeen,storyAvailable;int tutorialStep;boolean legacyRewards;final int[] wallet=new int[REWARDS];
 QuestBook(int s){scope=s;}
 static Def[] defaults(){Def[] a=new Def[DEFS];for(int i=0;i<a.length;i++)a[i]=new Def(i);return a;}
 static int day(long now){return (int)((now+25200000L)/86400000L);}
 static int week(int d){return (d+3)/7;}
 static int add(int a,int b){return (int)Math.min(1000000000L,Math.max(0L,(long)a+b));}
 static boolean allowed(Def d,int scope){return d.id<BASE?QuestData.allowed(d.id,scope):scope==1;}
 static boolean available(Def d,int scope,int level){return d.enabled&&allowed(d,scope)&&level>=d.minLevel&&level<=d.maxLevel;}
 void rewards(Row r,Def d,int level){r.level=Math.max(1,Math.min(70,level));r.roll=drawSeed^(r.slot*19349663)^(day*83492791)^(r.round*73856093);if(d.autoRewards){QuestGifts.defaults(r.reward,r.rewardMax,r.icons,d.id,r.category,r.level);for(int i=0;i<REWARDS;i++)if(d.icons[r.category][i]>0)r.icons[i]=d.icons[r.category][i];}else{for(int i=0;i<REWARDS;i++){r.reward[i]=d.rewards[r.category][i];r.rewardMax[i]=Math.max(r.reward[i],d.rewardMax[r.category][i]);r.icons[i]=d.icons[r.category][i]==0?QuestGifts.icon(i,r.level):d.icons[r.category][i];}}}
 Row make(Def d,int slot,int cat,int level,int tier,int round,int[][] tiers){Row r=new Row();r.id=d.id;r.slot=slot;r.category=cat;r.metric=d.metric;r.name=d.name;r.description=d.description;r.tier=tier;r.round=round;r.target=cat==3?tiers[d.id-33][tier]:d.target;
  if(d.id<BASE&&(cat==1||cat==2)&&r.target>1)r.target=(int)Math.min(100000000L,Math.max(1,(long)r.target*(100+(Math.max(1,Math.min(70,level))-1)*2)/100*(cat==2?2:1)));rewards(r,d,level);return r;}
 void refresh(long now,int level,int seed,Def[] defs,int[][] tiers){int d=day(now),w=week(d);boolean nd=day!=d,nw=week!=w;drawSeed=seed;
  if(legacyRewards){for(int i=0;i<57;i++){Row r=rows[i];if(r!=null&&!r.claimed&&defs[r.id].autoRewards)rewards(r,defs[r.id],level);}legacyRewards=false;}
  for(int i=0;i<BASE;i++)if(rows[i]==null&&available(defs[i],scope,level)){int cat=defs[i].category;rows[i]=make(defs[i],i,cat,level,0,0,tiers);if(cat!=3)rows[i].progress=Math.min(rows[i].target,totals[defs[i].metric]);}
  if(nd){day=d;cycleClaims=0;if(rows[15]!=null)rows[15]=make(defs[15],15,0,level,0,0,tiers);randomRows(45,5,1,level,seed^d,defs,tiers);}
  if(nw){week=w;randomRows(50,7,2,level,seed^w^0x239721,defs,tiers);}
  if(scope==1)for(int i=BASE;i<DEFS;i++){Def def=defs[i];if(!available(def,scope,level))continue;int slot=i+12;Row r=rows[slot];if(r==null||nd&&def.category==1||nw&&def.category==2)rows[slot]=make(def,slot,def.category,level,0,r==null?0:r.round+1,tiers);}
 }
 void randomRows(int start,int n,int cat,int level,int seed,Def[] defs,int[][] tiers){int[] pool=new int[BASE];int count=0;for(int i=0;i<BASE;i++)if(available(defs[i],scope,level)&&QuestData.repeatable(i))pool[count++]=i;
  for(int i=0;i<n;i++){rows[start+i]=null;if(i>=count)continue;seed=seed*1103515245+12345;int j=i+((seed&0x7fffffff)%(count-i)),id=pool[j];pool[j]=pool[i];pool[i]=id;rows[start+i]=make(defs[id],start+i,cat,level,0,0,tiers);}
 }
 void apply(int[] delta){for(int m=0;m<totals.length;m++)totals[m]=add(totals[m],delta[m]);for(int i=0;i<rows.length;i++){Row r=rows[i];if(r!=null&&!r.claimed)r.progress=Math.min(r.target,add(r.progress,delta[r.metric]));}}
 void gauge(int metric,int value){totals[metric]=Math.max(0,value);for(int i=0;i<rows.length;i++){Row r=rows[i];if(r!=null&&!r.claimed&&!r.ready()&&r.metric==metric)r.progress=Math.min(r.target,totals[metric]);}}
 int ready(int cat){int n=0;for(int i=0;i<rows.length;i++)if(rows[i]!=null&&rows[i].category==cat&&rows[i].ready())n++;return n;}
 int[] claim(int slot,String ticket,Def[] defs,int[][] tiers,int cap,int level){if(slot<0||slot>=rows.length)throw new IllegalArgumentException("Sai nhiệm vụ");Row r=rows[slot];if(r==null||!r.ticket.equals(ticket)||!r.ready()||!defs[r.id].enabled||!allowed(defs[r.id],scope))throw new IllegalArgumentException("Nhiệm vụ chưa hoàn thành hoặc đã nhận.");if(r.category==3&&cycleClaims>=cap)throw new IllegalArgumentException("Đã nhận đủ thưởng tuần hoàn hôm nay.");int[] reward=new int[REWARDS];for(int i=0;i<REWARDS;i++)reward[i]=QuestGifts.roll(r.reward[i],Math.max(r.reward[i],r.rewardMax[i]),r.roll,i);if(r.category==3){cycleClaims++;rows[slot]=make(defs[r.id],slot,3,level,(r.tier+1)%5,r.round+1,tiers);}else r.claimed=true;return reward;}
 void write(DataOutputStream out)throws IOException{out.writeInt(0x51535431);out.writeByte(VERSION);out.writeByte(scope);out.writeInt(day);out.writeInt(week);out.writeInt(cycleClaims);out.writeInt(weaponMask);out.writeInt(mapMask);out.writeLong(storySeen);out.writeLong(storyAvailable);out.writeByte(tutorialStep);for(int i=0;i<totals.length;i++)out.writeInt(totals[i]);for(int i=0;i<wallet.length;i++)out.writeInt(wallet[i]);for(int i=0;i<rows.length;i++){out.writeBoolean(rows[i]!=null);if(rows[i]!=null)rows[i].write(out);}}
 static QuestBook read(DataInputStream in)throws IOException{if(in.readInt()!=0x51535431)throw new IOException("Sai sổ nhiệm vụ");int version=in.readUnsignedByte();if(version<1||version>VERSION)throw new IOException("Sai phiên bản nhiệm vụ");QuestBook b=new QuestBook(in.readUnsignedByte());if(b.scope>1)throw new IOException("Sai chế độ");b.legacyRewards=version==1;b.day=in.readInt();b.week=in.readInt();b.cycleClaims=in.readInt();b.weaponMask=in.readInt();b.mapMask=in.readInt();b.storySeen=in.readLong();b.storyAvailable=in.readLong();b.tutorialStep=in.readUnsignedByte();for(int i=0;i<b.totals.length;i++)b.totals[i]=in.readInt();for(int i=0;i<(version==1?11:REWARDS);i++)b.wallet[i]=in.readInt();for(int i=0;i<(version==1?57:ROWS);i++)if(in.readBoolean()){b.rows[i]=Row.read(in,version);if(b.rows[i].slot!=i)throw new IOException("Sai ô nhiệm vụ");}return b;}
 static String rewardText(int[] r){String s="";String[] names={" xu"," EXP"," đá Lv1"," đá Lv2"," đá Lv3"," đá Lv4"," đá Lv5"," bùa may mắn"," bùa bảo vệ"," thẻ VIP1"," hộp quà"," tiền"};for(int i=0;i<r.length;i++)if(r[i]>0)s+=(s.length()>0?", ":"")+r[i]+names[i];return s;}
 static String rewardText(Row r){String s="";for(int i=0;i<REWARDS;i++)if(r.reward[i]>0||r.rewardMax[i]>0)s+=(s.length()>0?", ":"")+QuestGifts.label(i,r.icons[i])+": "+QuestGifts.amount(i,r.reward[i],Math.max(r.reward[i],r.rewardMax[i]));return s;}
}

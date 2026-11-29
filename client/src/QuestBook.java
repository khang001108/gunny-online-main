import java.io.*;
/** Bounded quest ledger. Online books are mutated only on the server. */
final class QuestBook {
 static final int VERSION=1,ROWS=57,REWARDS=11;
 static final String[] CATEGORIES={"Cố định","Hằng ngày","Hằng tuần","Tuần hoàn","Thành tựu"};
 static final class Def {
  int id,target,minLevel;boolean enabled=true;String name,description;final int[][] rewards=new int[5][REWARDS];
  Def(int n){id=n;target=QuestData.TARGET[n];minLevel=QuestData.MIN_LEVEL[n];name=QuestData.NAMES[n];description=QuestData.DESCRIPTIONS[n];
   for(int c=0;c<5;c++){int[] r=rewards[c];r[0]=c==2?1200:c==3?300:150;r[1]=c==2?600:c==4?1000:100;if(c==1)r[2+(n%3)]=2;if(c==2){r[4+n%3]=2;r[7]=1;}if(c==3){r[2]=1;r[7]=1;}if(c==4){r[9]=1;r[10]=1;}}
  }
 }
 static final class Row {
  int slot,id,category,target,progress,tier,round;boolean claimed;String name,description,ticket="";final int[] reward=new int[REWARDS];
  boolean ready(){return !claimed&&progress>=target;}
  void write(DataOutputStream o)throws IOException{o.writeByte(slot);o.writeByte(id);o.writeByte(category);o.writeInt(target);o.writeInt(progress);o.writeByte(tier);o.writeInt(round);o.writeBoolean(claimed);o.writeUTF(name);o.writeUTF(description);o.writeUTF(ticket);for(int i=0;i<REWARDS;i++)o.writeInt(reward[i]);}
  static Row read(DataInputStream in)throws IOException{Row r=new Row();r.slot=in.readUnsignedByte();r.id=in.readUnsignedByte();r.category=in.readUnsignedByte();r.target=in.readInt();r.progress=in.readInt();r.tier=in.readUnsignedByte();r.round=in.readInt();r.claimed=in.readBoolean();r.name=in.readUTF();r.description=in.readUTF();r.ticket=in.readUTF();if(r.slot>=ROWS||r.id>=45||r.category>4||r.target<1||r.tier>4||r.name.length()>80||r.description.length()>240)throw new IOException("Sai nhiệm vụ");for(int i=0;i<REWARDS;i++){r.reward[i]=in.readInt();if(r.reward[i]<0||r.reward[i]>999999)throw new IOException("Sai thưởng");}return r;}
 }
 final Row[] rows=new Row[ROWS];final int[] totals=new int[QuestData.COUNT];int scope,day=-1,week=-1,cycleClaims,weaponMask,mapMask;long storySeen,storyAvailable;int tutorialStep;final int[] wallet=new int[REWARDS];
 QuestBook(int s){scope=s;}
 static Def[] defaults(){Def[] a=new Def[45];for(int i=0;i<a.length;i++)a[i]=new Def(i);return a;}
 static int day(long now){return (int)((now+25200000L)/86400000L);}
 static int week(int d){return (d+3)/7;}
 static int add(int a,int b){return (int)Math.min(1000000000L,Math.max(0L,(long)a+b));}
 Row make(Def d,int slot,int cat,int level,int tier,int round,int[][] tiers){Row r=new Row();r.id=d.id;r.slot=slot;r.category=cat;r.name=d.name;r.description=d.description;r.tier=tier;r.round=round;r.target=cat==3?tiers[d.id-33][tier]:d.target;
  if((cat==1||cat==2)&&r.target>1)r.target=(int)Math.min(100000000L,Math.max(1,(long)r.target*(100+(Math.max(1,Math.min(70,level))-1)*2)/100*(cat==2?2:1)));System.arraycopy(d.rewards[cat],0,r.reward,0,REWARDS);return r;}
 void refresh(long now,int level,int seed,Def[] defs,int[][] tiers){int d=day(now),w=week(d);boolean nd=day!=d,nw=week!=w;
  for(int i=0;i<45;i++)if(rows[i]==null&&defs[i].enabled&&QuestData.allowed(i,scope)&&level>=defs[i].minLevel){int cat=QuestData.category(i);rows[i]=make(defs[i],i,cat,level,0,0,tiers);if(cat!=3)rows[i].progress=Math.min(rows[i].target,totals[QuestData.METRIC[i]]);}
  if(nd){day=d;cycleClaims=0;if(rows[15]!=null){rows[15]=make(defs[15],15,0,level,0,0,tiers);}randomRows(45,5,1,level,seed^d,defs,tiers);}
  if(nw){week=w;randomRows(50,7,2,level,seed^w^0x239721,defs,tiers);}
 }
 void randomRows(int start,int n,int cat,int level,int seed,Def[] defs,int[][] tiers){int[] pool=new int[45];int count=0;for(int i=0;i<45;i++)if(defs[i].enabled&&QuestData.allowed(i,scope)&&QuestData.repeatable(i)&&level>=defs[i].minLevel)pool[count++]=i;
  for(int i=0;i<n;i++){rows[start+i]=null;if(i>=count)continue;seed=seed*1103515245+12345;int j=i+((seed&0x7fffffff)%(count-i)),id=pool[j];pool[j]=pool[i];pool[i]=id;rows[start+i]=make(defs[id],start+i,cat,level,0,0,tiers);}
 }
 void apply(int[] delta){for(int m=0;m<totals.length;m++)totals[m]=add(totals[m],delta[m]);for(int i=0;i<rows.length;i++){Row r=rows[i];if(r==null||r.claimed)continue;int m=QuestData.METRIC[r.id];r.progress=Math.min(r.target,add(r.progress,delta[m]));}}
 void gauge(int metric,int value){totals[metric]=Math.max(0,value);for(int i=0;i<45;i++){Row r=rows[i];if(r!=null&&!r.claimed&&!r.ready()&&QuestData.METRIC[r.id]==metric)r.progress=Math.min(r.target,totals[metric]);}}
 int ready(int cat){int n=0;for(int i=0;i<rows.length;i++)if(rows[i]!=null&&rows[i].category==cat&&rows[i].ready())n++;return n;}
 int[] claim(int slot,String ticket,Def[] defs,int[][] tiers,int cap,int level){if(slot<0||slot>=rows.length)throw new IllegalArgumentException("Sai nhiệm vụ");Row r=rows[slot];if(r==null||!r.ticket.equals(ticket)||!r.ready())throw new IllegalArgumentException("Nhiệm vụ chưa hoàn thành hoặc đã nhận.");if(r.category==3&&cycleClaims>=cap)throw new IllegalArgumentException("Đã nhận đủ thưởng tuần hoàn hôm nay.");int[] reward=new int[REWARDS];System.arraycopy(r.reward,0,reward,0,REWARDS);if(r.category==3){cycleClaims++;rows[slot]=make(defs[r.id],slot,3,level,(r.tier+1)%5,r.round+1,tiers);}else r.claimed=true;return reward;}
 void write(DataOutputStream out)throws IOException{out.writeInt(0x51535431);out.writeByte(VERSION);out.writeByte(scope);out.writeInt(day);out.writeInt(week);out.writeInt(cycleClaims);out.writeInt(weaponMask);out.writeInt(mapMask);out.writeLong(storySeen);out.writeLong(storyAvailable);out.writeByte(tutorialStep);for(int i=0;i<totals.length;i++)out.writeInt(totals[i]);for(int i=0;i<wallet.length;i++)out.writeInt(wallet[i]);for(int i=0;i<rows.length;i++){out.writeBoolean(rows[i]!=null);if(rows[i]!=null)rows[i].write(out);}}
 static QuestBook read(DataInputStream in)throws IOException{if(in.readInt()!=0x51535431||in.readUnsignedByte()!=VERSION)throw new IOException("Sai sổ nhiệm vụ");QuestBook b=new QuestBook(in.readUnsignedByte());if(b.scope>1)throw new IOException("Sai chế độ");b.day=in.readInt();b.week=in.readInt();b.cycleClaims=in.readInt();b.weaponMask=in.readInt();b.mapMask=in.readInt();b.storySeen=in.readLong();b.storyAvailable=in.readLong();b.tutorialStep=in.readUnsignedByte();for(int i=0;i<b.totals.length;i++)b.totals[i]=in.readInt();for(int i=0;i<b.wallet.length;i++)b.wallet[i]=in.readInt();for(int i=0;i<b.rows.length;i++)if(in.readBoolean()){b.rows[i]=Row.read(in);if(b.rows[i].slot!=i)throw new IOException("Sai ô nhiệm vụ");}return b;}
 static String rewardText(int[] r){String s="";String[] names={" xu"," EXP"," đá Lv1"," đá Lv2"," đá Lv3"," đá Lv4"," đá Lv5"," bùa may mắn"," bùa bảo vệ"," thẻ VIP1"," hộp quà"};for(int i=0;i<r.length;i++)if(r[i]>0)s+=(s.length()>0?", ":"")+r[i]+names[i];return s;}
}

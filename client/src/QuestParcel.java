import java.io.*;
/** Unopened quest rewards. Stable stack IDs and counter-based rolls make bulk opening retryable. */
final class QuestParcel {
 static final int CAPACITY=96,MAX=999999;
 int id,type,icon,min,max,quantity,opened,seed;
 String name(){return QuestGifts.label(type,icon);}
 boolean same(int t,int art,int low,int high){return type==t&&icon==art&&min==low&&max==high;}
 boolean sameGroup(QuestParcel p){return p!=null&&type==p.type&&icon==p.icon;}
 static boolean groupHead(QuestParcel[] all,int i){QuestParcel p=all[i];if(p==null)return false;for(int j=0;j<i;j++)if(p.sameGroup(all[j]))return false;return true;}
 static int groupQuantity(QuestParcel[] all,QuestParcel p){int n=0;if(p!=null)for(int i=0;i<all.length;i++)if(p.sameGroup(all[i]))n+=all[i].quantity;return n;}
 void write(DataOutputStream out)throws IOException{out.writeInt(id);out.writeByte(type);out.writeByte(icon);out.writeInt(min);out.writeInt(max);out.writeInt(quantity);out.writeInt(opened);out.writeInt(seed);}
 static QuestParcel read(DataInputStream in)throws IOException{QuestParcel p=new QuestParcel();p.id=in.readInt();p.type=in.readUnsignedByte();p.icon=in.readUnsignedByte();p.min=in.readInt();p.max=in.readInt();p.quantity=in.readInt();p.opened=in.readInt();p.seed=in.readInt();if(p.id<1||p.type>=12||!QuestGifts.valid(p.icon,p.type)||p.icon<1||p.min<0||p.max<p.min||p.max>MAX||p.quantity<1||p.quantity>MAX||p.opened<0)throw new IOException("Sai hòm quà");return p;}
 static long floorSum(long n,long m,long a,long b){long total=0;for(;;){if(a>=m){total+=(n-1)*n*(a/m)/2;a%=m;}if(b>=m){total+=n*(b/m);b%=m;}long y=a*n+b;if(y<m)return total;n=y/m;b=y%m;long swap=m;m=a;a=swap;}}
 static int gcd(int a,int b){while(b!=0){int next=a%b;a=b;b=next;}return a;}
 long contents(int count){long width=(long)max-min+1;if(width==1)return (long)min*count;int step=(int)((seed&0x7fffffffL)%width);if(step==0)step=1;while(gcd(step,(int)width)!=1)step++;long start=((seed&0x7fffffffL)+(long)opened*step)%width,n=count;return (long)min*n+step*n*(n-1)/2+start*n-width*floorSum(n,width,step,start);}
}

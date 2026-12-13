import java.io.*;
/** Deterministic cross-compiler oracle: compiled unchanged by Java and JCGO. */
public final class NativeRulesCheck {
    static long digest=0x123456789abcdefL;static int count;
    static void mix(int value){digest=(digest^value)*0x100000001b3L;count++;}
    static void yes(boolean condition){if(!condition)throw new RuntimeException("Native rule parity assertion "+count);}
    static byte[] save(QuestBook book)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();book.write(new DataOutputStream(b));return b.toByteArray();}
    static final class Ground implements Battle.Ground {
        public boolean solid(int x,int y){return y>=170;}
        public int surface(int x,int y){return Math.max(170,y);}
        public void crater(int x,int y,int r){mix(x);mix(y);mix(r);}
    }
    public static void main(String[] args)throws Exception{
        OfflineBotDiagnosticCheck.main(args);OfflineReturnCheck.main(args);
        for(int rank=0;rank<15;rank++)for(int grade=1;grade<=5;grade++)for(int q=1;q<=3;q++)for(int lucky=0;lucky<4;lucky++){
            mix(ForgeRules.chance(rank,grade,q,lucky==0?0:lucky==1?15:lucky==2?25:40));mix(ForgeRules.cost(rank));mix(ForgeRules.result(rank,false,false));mix(ForgeRules.result(rank,true,true));
        }
        for(int grade=1;grade<5;grade++)for(int charm=0;charm<=5;charm+=5)mix(ForgeExchangeRules.chance(grade,charm,ForgeExchangeRules.DEFAULT));
        for(int rank=1;rank<=15;rank++)for(int target=0;target<=15;target++){
            boolean allowed=true;try{ForgeExchangeRules.transfer(0,0,1,rank,0,target,0);}catch(IllegalArgumentException error){allowed=false;}
            yes(allowed==(target<rank));mix(allowed?1:0);
        }
        for(int n=0;n<50000;n++){
            int base=(n*73856093&0x7fffffff)%30000,def=(n*19349663&0x7fffffff)%10000,luck=(n*83492791&0x7fffffff)%5000;
            mix(CombatBalance.hit(base,def,luck,n%10000));mix(CombatBalance.projectileDamage(base,n%201,(n&1)!=0,n%3,(n&2)!=0,true));
            mix(Progression.level(n*31));mix(Progression.baseHp(n*17));
        }
        QuestBook.Def[] defs=QuestBook.defaults();
        for(int lv=1;lv<=70;lv++){
            QuestBook book=new QuestBook(0);book.refresh(1765670400000L,lv,lv*1103515245,defs,QuestData.TIERS);
            int[] delta=new int[QuestData.COUNT];for(int m=0;m<delta.length;m++)delta[m]=lv*31+m;book.apply(delta);
            byte[] original=save(book);QuestBook loaded=QuestBook.read(new DataInputStream(new ByteArrayInputStream(original)));byte[] again=save(loaded);
            yes(original.length==again.length);for(int i=0;i<original.length;i++){yes(original[i]==again[i]);mix(original[i]);}
            loaded.refresh(1765670400000L+86400000L,lv,lv*12345,defs,QuestData.TIERS);mix(loaded.day);mix(loaded.week);
        }
        for(int w=0;w<WeaponCatalog.COUNT;w++)if(WeaponCatalog.valid(w))for(int pow=0;pow<2;pow++)for(int power=10;power<=100;power+=10){
            Battle b=new Battle(new Ground());b.start(false);b.hotseat=true;b.deferNext=true;b.seed=12345;b.wind=power%21-10;
            b.units[0].weapon=w;b.units[0].x=90;b.units[0].y=170;b.units[0].face=1;b.units[0].angle=55;b.units[0].power=power;
            b.units[1].x=370;b.units[1].y=170;b.units[1].face=-1;b.units[1].maxHp=b.units[1].hp=100000;
            if(pow!=0){b.units[0].rage=100;yes(b.prop(5));}b.fire();
            for(int tick=0;tick<360;tick++){b.tick();if(tick%9==0){mix(b.ballCount);mix(b.active);mix(b.units[0].hp);mix(b.units[1].hp);for(int k=0;k<b.ballCount;k++){mix(b.balls[k].x);mix(b.balls[k].y);mix(b.balls[k].vx);mix(b.balls[k].vy);}}}
            System.gc();
        }
        System.out.println("NATIVE_RULE_PARITY "+count+" "+Long.toHexString(digest));
    }
}

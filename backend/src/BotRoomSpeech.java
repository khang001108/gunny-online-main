import java.util.Arrays;
import java.util.Random;

/** Room-scoped, ephemeral bot bubbles. Observes combat without touching gameplay RNG. */
final class BotRoomSpeech {
    static final long LIFE=3800, MIN_GAP=4800;
    private static final int[] WAIT_EVENTS={BotDialogue.READY,BotDialogue.GO,BotDialogue.CHALLENGE,BotDialogue.BOAST,BotDialogue.TEAM,BotDialogue.WAIT};
    record Bubble(int botId,int phase,String text,long sentAt) {}
    final Bubble[] bubbles=new Bubble[6];
    final int[] seen=new int[6], hp=new int[Battle.MAX_UNITS], hits=new int[Battle.MAX_UNITS], crit=new int[Battle.MAX_UNITS], fires=new int[Battle.MAX_UNITS];
    final BotDialogue dialogue=new BotDialogue();
    final Random random;
    Battle tracked;
    int phase=-1, turn, actor, props, cursor, waitingMask, pendingSeat=-1,pendingEvent,pendingPriority;
    boolean pow,triple;
    long nextAt,pendingUntil;
    BotRoomSpeech(){this(new Random());}
    BotRoomSpeech(Random random){this.random=random;Arrays.fill(seen,-1);}
    static boolean eligible(GunnyServer.Room r,int i){
        if(i<0||i>=r.count||r.members[i]!=null||r.avatars[i]==null)return false;
        GunnyServer.Avatar a=r.avatars[i];
        if(!a.bot||a.owner!=null||a.botId<0||a.botId>=BotRoster.COUNT)return false;
        if(r.phase==0)return (r.kind!=3||i%2==0)&&r.occupiedSeat(i);
        return r.phase==1&&r.battle!=null&&i<r.battle.unitCount&&r.battle.units[i].npc==0&&r.battle.units[i].hp>0;
    }
    Bubble visible(GunnyServer.Room r,int i,int p,long now){
        Bubble b=bubbles[i];return b!=null&&p==r.phase&&b.phase==p&&eligible(r,i)&&r.avatars[i].botId==b.botId&&now>=b.sentAt&&now-b.sentAt<LIFE?b:null;
    }
    private void reset(GunnyServer.Room r,long now){
        phase=r.phase;tracked=r.battle;Arrays.fill(bubbles,null);Arrays.fill(seen,-1);waitingMask=0;
        pendingSeat=-1;pendingPriority=0;nextAt=now+800+random.nextInt(1000);cursor=0;
        if(phase==1&&tracked!=null&&r.fightTitles!=null){snapshot(tracked,r.fightTitles);turn=tracked.turn;}
    }
    private int other(GunnyServer.Room r,int a,boolean ally){
        for(int k=0;k<r.count;k++){int i=(cursor+k)%r.count;if(i!=a&&eligible(r,i)&&r.battle.ally(a,i)==ally)return i;}return -1;
    }
    private int pick(GunnyServer.Room r){for(int k=0;k<r.count;k++){int i=(cursor+k)%r.count;if(eligible(r,i))return i;}return -1;}
    private void offer(GunnyServer.Room r,int seat,int event,int priority,long now){
        if(!eligible(r,seat))return;
        if(pendingSeat>=0&&pendingUntil>now&&pendingPriority>priority)return;
        pendingSeat=seat;pendingEvent=event;pendingPriority=priority;pendingUntil=now+7000;
    }
    private void emit(GunnyServer.Room r,long now){
        if(pendingSeat<0||pendingUntil<=now){pendingSeat=-1;return;}
        if(!eligible(r,pendingSeat)){pendingSeat=-1;return;}
        if(now<nextAt)return;
        int seat=pendingSeat,id=r.avatars[seat].botId;
        String line=r.phase==0?dialogue.pickContext(id,pendingEvent,true):dialogue.variant(id,pendingEvent);
        // All existing variants are short; cap to the legacy room speech wire contract.
        if(line.length()>96)line=line.substring(0,96);
        bubbles[seat]=new Bubble(id,r.phase,line,now);
        cursor=(seat+1)%r.count;pendingSeat=-1;nextAt=now+MIN_GAP+random.nextInt(2800);
    }
    void update(GunnyServer.Room r,long now){
        boolean changed=phase!=r.phase||tracked!=r.battle;
        if(changed)reset(r,now);
        if(phase==0){
            for(int i=0;i<r.count;i++){
                int id=eligible(r,i)?r.avatars[i].botId:-1;
                if(id!=seen[i]){bubbles[i]=null;if(pendingSeat==i)pendingSeat=-1;seen[i]=id;if(id>=0)offer(r,i,BotDialogue.JOIN,80,now);}
            }
            int mask=0;for(int i=0;i<r.count;i++)if(r.members[i]!=null&&r.members[i].armed)mask|=1<<i;
            if(mask!=waitingMask){waitingMask=mask;if(mask!=0)offer(r,pick(r),BotDialogue.READY_GO,65,now);}
            if(pendingSeat<0&&now>=nextAt){int a=pick(r);if(a>=0)offer(r,a,WAIT_EVENTS[random.nextInt(WAIT_EVENTS.length)],10,now);else nextAt=now+1000;}
            emit(r,now);return;
        }
        if(phase!=1||r.battle==null||r.fightTitles==null)return;
        Battle b=r.battle;CombatTracker t=r.fightTitles;
        if(changed){offer(r,pick(r),BotDialogue.START,70,now);return;}
        boolean newTurn=b.turn!=turn;
        int shooter=newTurn?actor:b.active;
        if(shooter<0||shooter>=b.unitCount)shooter=0;
        for(int i=0;i<b.unitCount&&i<r.count;i++)if(eligible(r,i)){
            Battle.Unit u=b.units[i];int delta=hp[i]-u.hp;
            if(delta>0&&hp[i]>0){
                if(shooter==i)offer(r,i,BotDialogue.SELF_HIT,95,now);
                else if(b.ally(shooter,i))offer(r,i,BotDialogue.FRIENDLY_FIRE,94,now);
                else if(t.critHits[shooter]>crit[shooter])offer(r,i,BotDialogue.HURT_CRIT,90,now);
                else if((long)u.hp*5<=u.maxHp&&(long)hp[i]*5>u.maxHp)offer(r,i,BotDialogue.LOW_HP,88,now);
                else if((long)delta*100>=30L*u.maxHp)offer(r,i,BotDialogue.BIG_HURT,82,now);
                else offer(r,i,BotDialogue.HURT,48,now);
            }else if(delta<0&&hp[i]>0)offer(r,i,shooter!=i&&b.ally(shooter,i)?BotDialogue.RESCUED:BotDialogue.HEAL,76,now);
        }
        if(!newTurn&&b.pow&&!pow){int a=eligible(r,b.active)?b.active:other(r,b.active,false);offer(r,a,a==b.active?BotDialogue.OWN_POW:BotDialogue.ENEMY_POW,78,now);}
        if(!newTurn&&b.triple&&!triple)offer(r,other(r,b.active,false),BotDialogue.ENEMY_TRIPLE,70,now);
        if(!newTurn&&b.usedPropCount>props)offer(r,other(r,b.active,false),BotDialogue.ENEMY_BUFF,45,now);
        for(int i=0;i<b.unitCount&&i<r.count;i++){
            if(t.hits[i]>hits[i]){
                boolean critical=t.critHits[i]>crit[i];int a=i,e=critical?BotDialogue.CRIT:BotDialogue.HIT;
                if(!eligible(r,a)){a=other(r,i,true);e=BotDialogue.ALLY_HIT;if(a<0){a=other(r,i,false);e=BotDialogue.PLAYER_PRECISE;}}
                offer(r,a,e,critical?85:60,now);
            }
            if(eligible(r,i)&&t.fires[i]>fires[i]&&b.units[i].weapon==3)offer(r,i,BotDialogue.BRICK,65,now);
        }
        // A resolved miss is detected via the tracker rather than a projectile frame.
        if(newTurn){
            if(t.fires[shooter]>0&&t.actions[shooter].turn==turn&&t.actions[shooter].hits==0&&!t.actions[shooter].excluded)
                offer(r,other(r,shooter,false),turn%2==0?BotDialogue.MISS_INSULT:BotDialogue.MISS_SARCASTIC,40,now);
            turn=b.turn;
        }
        if(pendingSeat<0&&now>=nextAt&&eligible(r,b.active)&&b.turn%3==0)offer(r,b.active,BotDialogue.BATTLE_BOAST,10,now);
        snapshot(b,t);emit(r,now);
    }
    private void snapshot(Battle b,CombatTracker t){
        for(int i=0;i<b.unitCount;i++){hp[i]=b.units[i].hp;hits[i]=t.hits[i];crit[i]=t.critHits[i];fires[i]=t.fires[i];}
        actor=b.active;props=b.usedPropCount;pow=b.pow;triple=b.triple;
    }
}

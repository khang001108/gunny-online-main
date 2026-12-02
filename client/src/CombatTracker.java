/** Allocation-bounded combat observations shared by server and isolated offline practice. */
class CombatTracker implements Battle.CombatObserver {
    static final int CRITICAL=1,PRECISION=2,BACKWARD=3,NUCLEAR=4,COMEBACK=5,TECHNIQUE=6;
    final Battle b;
    final Action[] actions=new Action[Battle.MAX_UNITS];
    final int[] streak=new int[Battle.MAX_UNITS],awardTurn=new int[Battle.MAX_UNITS],awarded=new int[Battle.MAX_UNITS];
    final int[] hits=new int[Battle.MAX_UNITS],highAngles=new int[Battle.MAX_UNITS],headwinds=new int[Battle.MAX_UNITS],bpowFires=new int[Battle.MAX_UNITS],critHits=new int[Battle.MAX_UNITS],receivedDamage=new int[Battle.MAX_UNITS],antKills=new int[Battle.MAX_UNITS],tribalKills=new int[Battle.MAX_UNITS],tripleHits=new int[Battle.MAX_UNITS],kills=new int[Battle.MAX_UNITS],fires=new int[Battle.MAX_UNITS];
    final int[] antRed=new int[Battle.MAX_UNITS],antBlue=new int[Battle.MAX_UNITS],higherKills=new int[Battle.MAX_UNITS],spearMobs=new int[Battle.MAX_UNITS],javelinMobs=new int[Battle.MAX_UNITS];
    final int[][] titleCounts=new int[Battle.MAX_UNITS][6];
    int clock,turnActor,turnToken;
    boolean turnClosed,turnShot,turnHit,turnMiss;
    final Battle.Ball melee=new Battle.Ball();
    static final class Action {
        int version,turn,owner,x,face,hp,maxHp,pending,volleyCount,angle,wind;
        final int[] enemyHp=new int[Battle.MAX_UNITS],enemyX=new int[Battle.MAX_UNITS];
        final int[] volleyResolved=new int[20],volleyCommon=new int[20];
        int hits,kills;boolean open,normalTriple,nuclear,excluded;
    }
    CombatTracker(Battle battle){b=battle;for(int i=0;i<actions.length;i++)actions[i]=new Action();clearState();}
    private void clearState(){clock=0;turnActor=b.active;turnToken=b.turn;turnClosed=turnShot=turnHit=turnMiss=false;for(int i=0;i<actions.length;i++){actions[i].open=false;actions[i].pending=0;streak[i]=awarded[i]=0;awardTurn[i]=-1;hits[i]=highAngles[i]=headwinds[i]=bpowFires[i]=critHits[i]=receivedDamage[i]=antKills[i]=tribalKills[i]=tripleHits[i]=kills[i]=fires[i]=0;antRed[i]=antBlue[i]=higherKills[i]=spearMobs[i]=javelinMobs[i]=0;for(int k=0;k<6;k++)titleCounts[i][k]=0;}}
    public void reset(){clearState();}
    public void turn(int actor){endTurn();turnActor=actor;turnToken=b.turn;turnClosed=turnShot=turnHit=turnMiss=false;}
    public void endTurn(){
        if(turnClosed)return;
        turnClosed=true;
        Action a=actions[turnActor];checkComeback(a);
        if(turnShot&&turnHit&&!turnMiss&&a.pending==0){
            if(streak[turnActor]<3&&++streak[turnActor]==3)award(turnActor,TECHNIQUE,turnToken);
        }else streak[turnActor]=0;
        for(int i=0;i<actions.length;i++)if(actions[i].turn==turnToken)actions[i].open=false;
    }
    private Action begin(int owner,boolean fired){
        Action a=actions[owner];Battle.Unit u=b.units[owner];
        a.angle=Battle.aimAngle(u);a.wind=b.wind;a.version++;a.turn=b.turn;a.owner=owner;a.x=u.x;a.face=u.face;a.hp=u.hp;a.maxHp=u.maxHp;
        a.pending=a.volleyCount=a.hits=a.kills=0;a.open=true;
        a.excluded=fired&&(b.fly||b.freezeShot);
        a.normalTriple=fired&&b.triple&&!b.pow&&!a.excluded;
        int extraUses=0,boostUses=0;
        for(int i=0;i<b.usedPropCount;i++){if(b.usedPropHistory[i]==0)extraUses++;if(b.usedPropHistory[i]==2)boostUses++;}
        a.nuclear=fired&&!a.excluded&&b.pow&&b.triple&&b.extra==4&&b.boost==100&&extraUses==2&&boostUses==2;
        for(int i=0;i<b.unitCount;i++){a.enemyHp[i]=b.ally(owner,i)?0:b.units[i].hp;a.enemyX[i]=b.units[i].x;}
        if(owner==turnActor){turnShot=true;if(a.excluded)turnMiss=true;}
        return a;
    }
    public void fire(){fires[b.active]++;begin(b.active,true);if(b.pow&&!b.fly&&!b.freezeShot)bpowFires[b.active]++;}
    public void strike(int owner,int target,int received,boolean critical,int hpBefore){
        if(received<=0)return;
        melee.owner=owner;melee.titleAction=0;melee.vx=0;
        direct(melee);hit(melee,target,received,critical,hpBefore);resolved(melee);
    }
    public void volley(int first,int size){
        Action a=actions[b.active];if(!a.open||a.turn!=b.turn)a=begin(b.active,true);
        // Separate three-ray groups even when several are airborne together.
        int group=-1;
        if(size==3&&a.volleyCount<a.volleyResolved.length){group=a.volleyCount++;a.volleyResolved[group]=0;a.volleyCommon[group]=-1;}
        for(int i=0;i<size;i++){Battle.Ball ball=b.balls[first+i];stamp(a,ball);ball.titleRay=group>=0?i:-1;ball.titleVolley=group;}
    }
    private void stamp(Action a,Battle.Ball ball){
        ball.titleAction=a.version;ball.titleRay=ball.titleVolley=-1;ball.titleHits=0;ball.titleResolved=false;
        ball.titleLaunchVx=ball.vx;a.pending++;
    }
    public void direct(Battle.Ball ball){
        if(ball.owner<0||ball.owner>=b.unitCount||ball.titleAction!=0)return;
        Action a=actions[ball.owner];if(!a.open||a.turn!=b.turn)a=begin(ball.owner,false);
        stamp(a,ball);
    }
    public void hit(Battle.Ball ball,int target,int received,boolean critical,int hpBefore){
        if(received<=0||ball.owner<0||ball.owner>=b.unitCount||b.ally(ball.owner,target))return;
        direct(ball);Action a=actions[ball.owner];if(ball.titleAction!=a.version)return;
        int bit=1<<target;
        if(ball.titleHits==0){hits[ball.owner]++;if(a.angle>60)highAngles[ball.owner]++;if(ball.titleLaunchVx*a.wind<0)headwinds[ball.owner]++;}
        if(critical)critHits[ball.owner]++;
        receivedDamage[ball.owner]+=received;
        if(hpBefore>0&&b.units[target].hp<=0){kills[ball.owner]++;int npc=b.units[target].npc;if(npc==1||npc==2)antKills[ball.owner]++;if(b.dungeonStage==1&&npc==1)antRed[ball.owner]++;if(b.dungeonStage==1&&npc==2)antBlue[ball.owner]++;if(npc==TribalRules.SPEAR)spearMobs[ball.owner]++;if(npc==TribalRules.JAVELIN)javelinMobs[ball.owner]++;if(npc==0&&b.units[ball.owner].npc==0&&b.dungeonStage==0&&Progression.level(b.units[target].experience)>Progression.level(b.units[ball.owner].experience))higherKills[ball.owner]++;if(npc==TribalRules.SPEAR||npc==TribalRules.JAVELIN||npc==TribalRules.ELITE)tribalKills[ball.owner]++;}
        ball.titleHits|=bit;a.hits|=bit;
        if(ball.owner==turnActor)turnHit=true;
        if(hpBefore>0&&b.units[target].hp<=0)a.kills|=bit;
        if(critical)award(ball.owner,CRITICAL,a.turn);
        if(ball.titleLaunchVx*a.face<0&&(a.enemyX[target]-a.x)*a.face<0)award(ball.owner,BACKWARD,a.turn);
    }
    public void resolved(Battle.Ball ball){
        if(ball.titleResolved||ball.owner<0||ball.owner>=b.unitCount)return;
        direct(ball);Action a=actions[ball.owner];ball.titleResolved=true;
        if(ball.titleAction!=a.version)return;
        if(a.pending>0)a.pending--;
        if(ball.titleHits==0&&ball.owner==turnActor)turnMiss=true;
        int group=ball.titleVolley;
        if(group>=0&&group<a.volleyCount&&ball.titleRay>=0&&ball.titleRay<3){
            a.volleyCommon[group]&=ball.titleHits;a.volleyResolved[group]|=1<<ball.titleRay;
            if(a.volleyResolved[group]==7&&a.volleyCommon[group]!=0){
                tripleHits[ball.owner]++;
                if(a.normalTriple)award(ball.owner,PRECISION,a.turn);
                if(a.nuclear)award(ball.owner,NUCLEAR,a.turn);
            }
        }
        // Check comeback on the next tick/end of turn, after NPC self-destruct aftermath.
    }
    private void checkComeback(Action a){
        if(!a.open||a.hp<=0||a.maxHp<=0||(long)a.hp*100>=(long)a.maxHp*15||b.units[a.owner].hp<=0)return;
        for(int i=0;i<b.unitCount;i++)if((a.kills&(1<<i))!=0&&a.enemyHp[i]>a.hp&&b.units[i].hp<=0){
            award(a.owner,COMEBACK,a.turn);return;
        }
    }
    public void tick(){clock++;for(int i=0;i<actions.length;i++)checkComeback(actions[i]);}
    private void award(int actor,int title,int turn){
        if(awardTurn[actor]!=turn){awardTurn[actor]=turn;awarded[actor]=0;}
        int flag=1<<title;if((awarded[actor]&flag)!=0)return;awarded[actor]|=flag;
        onTitle(actor,title,turn);
    }
    protected void onTitle(int actor,int title,int turn){titleCounts[actor][title-1]++;}
}

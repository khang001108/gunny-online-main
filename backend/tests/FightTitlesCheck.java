import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Rule boundaries, real impact hooks, server rooms and simulation non-interference. */
public final class FightTitlesCheck {
    static int checks;
    static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    static final class Ground implements Battle.Ground {
        int craters;
        public boolean solid(int x,int y){return y>=200;}
        public int surface(int x,int from){return 200;}
        public void crater(int x,int y,int radius){craters=craters*31+x*7+y*3+radius;}
    }
    static Battle battle(){
        Battle b=new Battle(new Ground());b.start(true);b.units[0].x=150;b.units[1].x=350;
        b.units[0].hp=b.units[1].hp=10000;b.units[0].maxHp=b.units[1].maxHp=10000;
        b.combatObserver=new FightTitles(b);return b;
    }
    static FightTitles titles(Battle b){return (FightTitles)b.combatObserver;}
    static boolean has(Battle b,int actor,int title){FightTitles f=titles(b);for(int i=0;i<f.count;i++)if(f.actors[i]==actor&&f.titles[i]==title)return true;return false;}
    static Battle.Ball[] volley(Battle b){b.ballCount=0;b.emit();return Arrays.copyOf(b.balls,b.ballCount);}
    static void land(Battle b,Battle.Ball ball,int target,boolean crit){
        if(target>=0){int before=b.units[target].hp;b.units[target].hp--;titles(b).hit(ball,target,1,crit,before);}
        titles(b).resolved(ball);
    }
    static void triple(Battle b){b.triple=true;titles(b).fire();}
    static void rules(){
        Battle b=battle();triple(b);var rays=volley(b);
        for(int i=0;i<2;i++)land(b,rays[i],1,false);
        ok(!has(b,0,FightTitles.PRECISION),"Two rays are insufficient");land(b,rays[2],1,false);
        ok(has(b,0,FightTitles.PRECISION),"Three distinct rays hit one enemy");
        int count=titles(b).count;land(b,rays[2],1,false);ok(titles(b).count==count,"Resolution is idempotent");
        b=battle();triple(b);rays=volley(b);land(b,rays[0],1,false);land(b,rays[1],1,false);land(b,rays[2],-1,false);
        ok(!has(b,0,FightTitles.PRECISION),"A missed third ray disqualifies precision");
        b=battle();b.unitCount=3;b.units[2].hp=1000;triple(b);rays=volley(b);
        land(b,rays[0],1,false);land(b,rays[1],1,false);land(b,rays[2],2,false);
        ok(!has(b,0,FightTitles.PRECISION),"Three hits on different enemies do not count");
        b=battle();triple(b);rays=volley(b);
        for(int i=0;i<3;i++)titles(b).hit(rays[0],1,1,false,1000);
        for(var ray:rays)titles(b).resolved(ray);
        ok(!has(b,0,FightTitles.PRECISION),"One splash projectile cannot impersonate three rays");
        b=battle();b.pow=true;triple(b);rays=volley(b);for(var ray:rays)land(b,ray,1,false);
        ok(!has(b,0,FightTitles.PRECISION)&&!has(b,0,FightTitles.NUCLEAR),"Plain BPOW triple is neither title");
        b=battle();b.units[0].energy=1000;b.units[0].rage=100;
        for(int prop:new int[]{0,0,2,2,1,5})ok(b.prop(prop),"Existing legal combo buff accepted");
        b.fire();rays=volley(b);for(var ray:rays)land(b,ray,1,false);
        ok(has(b,0,FightTitles.NUCLEAR),"One complete triple volley grants nuclear (not all fifteen)");
        ok(!has(b,0,FightTitles.PRECISION),"Nuclear is not ordinary precision");
        b=battle();b.pow=b.triple=true;b.extra=4;b.boost=100;titles(b).fire();rays=volley(b);for(var ray:rays)land(b,ray,1,false);
        ok(!has(b,0,FightTitles.NUCLEAR),"Aggregate buff fields without successful uses cannot forge combo");
        b=battle();b.units[0].x=400;b.units[1].x=200;b.units[0].face=1;titles(b).fire();
        var ball=new Battle.Ball();ball.owner=0;ball.vx=-100;titles(b).direct(ball);land(b,ball,1,false);
        ok(has(b,0,FightTitles.BACKWARD),"Facing away and launching backward qualifies");
        b=battle();b.units[0].x=400;b.units[1].x=200;b.units[0].face=1;titles(b).fire();
        ball=new Battle.Ball();ball.owner=0;ball.vx=100;titles(b).direct(ball);ball.vx=-100;land(b,ball,1,false);
        ok(!has(b,0,FightTitles.BACKWARD),"A forward launch curving backward does not qualify");
        for(int hp:new int[]{1499,1500}){
            b=battle();b.units[0].hp=hp;b.units[1].hp=2000;titles(b).fire();ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);
            b.units[1].hp=0;titles(b).hit(ball,1,2000,false,2000);titles(b).resolved(ball);titles(b).tick();
            ok(has(b,0,FightTitles.COMEBACK)==(hp==1499),"Strictly below 15% HP boundary");
        }
        b=battle();b.units[0].hp=100;b.units[1].hp=90;titles(b).fire();ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);b.units[1].hp=0;titles(b).hit(ball,1,90,false,90);titles(b).resolved(ball);
        ok(!has(b,0,FightTitles.COMEBACK),"Enemy must initially have more HP");
        b=battle();b.units[0].hp=100;b.units[1].hp=900;titles(b).fire();ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);
        b.units[0].hp=b.units[1].hp=0;titles(b).hit(ball,1,900,false,900);titles(b).resolved(ball);
        ok(!has(b,0,FightTitles.COMEBACK),"Mutual death is not a surviving comeback");
        for(int misses:new int[]{-1,1}){
            b=battle();
            for(int turn=0;turn<3;turn++){
                if(turn>0){b.beginTurn(1);b.beginTurn(0);}
                titles(b).fire();rays=volley(b);land(b,rays[0],1,false);
                if(turn==misses){ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);titles(b).resolved(ball);}
                titles(b).endTurn();
                if(turn<2)ok(!has(b,0,FightTitles.TECHNIQUE),"Technique needs three own turns");
            }
            ok(has(b,0,FightTitles.TECHNIQUE)==(misses==-1),"Any projectile miss breaks perfect turn streak");
        }
        b=battle();for(int i=0;i<3;i++){titles(b).fire();rays=volley(b);land(b,rays[0],1,false);b.ballCount=0;}
        titles(b).endTurn();ok(!has(b,0,FightTitles.TECHNIQUE),"Three actions in one turn are not three turns");
        b=battle();titles(b).streak[0]=2;b.fly=true;titles(b).fire();rays=volley(b);land(b,rays[0],-1,false);titles(b).endTurn();ok(titles(b).streak[0]==0,"Flight breaks streak");
        b=battle();titles(b).streak[0]=2;b.pass();ok(titles(b).streak[0]==0,"Passing breaks streak");
        b=battle();titles(b).streak[0]=2;b.freezeShot=true;titles(b).fire();rays=volley(b);land(b,rays[0],-1,false);titles(b).endTurn();ok(titles(b).streak[0]==0,"Ice utility breaks streak");
        b=battle();titles(b).strike(0,1,0,true,1000);ok(!has(b,0,FightTitles.CRITICAL),"Zero received damage never grants critical");
        b=battle();b.unitCount=3;b.teams=true;b.units[0].team=b.units[2].team=0;b.units[2].hp=1000;titles(b).strike(0,2,1,true,1001);ok(!has(b,0,FightTitles.CRITICAL),"Friendly damage cannot grant a combat title");
        b=battle();b.units[0].hp=100;b.units[1].hp=900;titles(b).fire();ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);
        b.units[1].hp=0;titles(b).hit(ball,1,900,false,900);titles(b).resolved(ball);b.units[0].hp=0;titles(b).tick();
        ok(!has(b,0,FightTitles.COMEBACK),"NPC self-destruct aftermath cannot grant comeback");
        b=battle();b.units[0].hp=100;b.units[1].hp=900;titles(b).fire();ball=new Battle.Ball();ball.owner=0;titles(b).direct(ball);
        b.units[1].hp=800;titles(b).hit(ball,1,100,false,900);titles(b).resolved(ball);b.units[1].hp=0;titles(b).tick();
        ok(!has(b,0,FightTitles.COMEBACK),"Another actor's later kill is not credited as comeback");
        b=battle();titles(b).strike(0,1,1,true,1000);titles(b).strike(0,1,1,true,1000);ok(titles(b).count==1,"Same title appears once per actor per turn");
        b.beginTurn(0);titles(b).strike(0,1,1,true,1000);ok(titles(b).count==2,"Title can trigger on a later turn");
    }
    static void actualImpacts(){
        for(boolean powered:new boolean[]{false,true}){
            Battle b=battle();b.pow=powered;b.units[0].statsEnabled=true;b.units[0].luck=10000;b.units[1].god=false;
            b.units[1].npc=TribalRules.SPEAR;b.units[1].team=1;b.teams=true;b.units[0].team=0;
            var shot=b.make(45,60);shot.x=b.units[1].x*256;shot.y=Battle.targetY(b.units[1])*256;
            while(!CombatBalance.special(b,0,1,shot.damage,shot.x,shot.y,shot.age))shot.age++;
            int seed=b.seed,damage=CombatBalance.damage(b,0,1,shot.damage,shot.x,shot.y,shot.age),hp=b.units[1].hp;
            b.impact(shot);
            ok(has(b,0,FightTitles.CRITICAL),"Real critical against dungeon NPC grants title");
            ok(b.damagePopups[b.damagePopupCount-1].style==Battle.DamagePopup.STYLE_SPECIAL,"Critical damage uses red digits even during BPOW");
            ok(hp-b.units[1].hp==damage&&b.seed==seed,"Observation does not reroll or change critical damage");
        }
        Battle b=battle();b.units[1].human=false;b.beginTurn(1);var shot=b.make(45,60);shot.x=b.units[0].x*256;shot.y=Battle.targetY(b.units[0])*256;
        b.units[1].statsEnabled=true;b.units[1].luck=10000;while(!CombatBalance.special(b,1,0,shot.damage,shot.x,shot.y,shot.age))shot.age++;
        b.impact(shot);ok(has(b,1,FightTitles.CRITICAL),"Server Bot AI shares actual projectile hooks");
        b=battle();b.units[1].hp=1000;titles(b).strike(0,1,1,true,1001);ok(has(b,0,FightTitles.CRITICAL),"NPC melee/periodic damage has authoritative critical hook");
    }
    static void invariant(){
        for(int weapon=0;weapon<10;weapon++){
            Battle a=battle(),b=battle();b.combatObserver=null;a.units[0].weapon=b.units[0].weapon=weapon;
            a.units[0].angle=b.units[0].angle=65;a.units[0].power=b.units[0].power=30;
            for(Battle x:new Battle[]{a,b}){x.units[0].energy=1000;x.units[0].rage=100;for(int id:new int[]{0,0,2,2,1,5})x.prop(id);x.fire();}
            for(int tick=0;tick<1200;tick++){
                a.tick();b.tick();
                ok(a.seed==b.seed&&a.turn==b.turn&&a.active==b.active&&a.ballCount==b.ballCount&&a.bursts==b.bursts&&a.settle==b.settle&&a.over==b.over,"Identical combat clock/RNG/projectiles");
                for(int i=0;i<2;i++)ok(a.units[i].hp==b.units[i].hp&&a.units[i].x==b.units[i].x&&a.units[i].y==b.units[i].y&&a.damage[i]==b.damage[i]&&a.kills[i]==b.kills[i],"Identical damage, movement and kills");
                for(int i=0;i<a.ballCount;i++)ok(a.balls[i].x==b.balls[i].x&&a.balls[i].y==b.balls[i].y&&a.balls[i].vx==b.balls[i].vx&&a.balls[i].vy==b.balls[i].vy,"Identical ball physics");
                ok(((Ground)a.ground).craters==((Ground)b.ground).craters,"Identical terrain craters");
                if(a.turn>1||a.over)break;
            }
        }
    }
    static void wire()throws Exception {
        Battle b=battle();for(int turn=0;turn<25;turn++){b.beginTurn(0);titles(b).strike(0,1,1,true,1000);}
        ok(titles(b).count==16&&titles(b).serial==26,"Bounded monotonic event history");
        var bytes=new ByteArrayOutputStream();FightTitles.write(new DataOutputStream(bytes),titles(b));var in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        ok(in.readInt()==FightTitles.MAGIC&&in.readInt()==titles(b).stream,"Typed per-match extension");in.readInt();ok(in.readInt()==26&&in.readUnsignedByte()==16,"Header latest serial/count");
        for(int id=11;id<=26;id++){ok(in.readInt()==id,"History order survives ring wrap");in.readInt();ok(in.readUnsignedByte()==0&&in.readUnsignedByte()==FightTitles.CRITICAL,"Authoritative actor and title");}
        ok(in.available()==0&&bytes.size()==177,"Snapshot cost bounded to 177 bytes");int stream=titles(b).stream;b.start(true);ok(titles(b).stream!=stream&&titles(b).count==0,"New match clears title history");
        var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"FightTitles",70);
        try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
            server.clock.shutdownNow();
            for(int kind:new int[]{0,1,3}){
                var room=kind==3?server.new Room(host,6,2,-1,true):server.new Room(host,0,0,0);room.kind=kind;room.selectedBots[1]=0;if(kind==3){room.dungeonStage=1;room.difficulty=0;}room.refreshWaiting();room.start();
                ok(room.fightTitles!=null&&room.battle.combatObserver==room.fightTitles,"Observer installed for PvP/Bot/dungeon kind "+kind);
                bytes.reset();server.snapshot(new DataOutputStream(bytes),room,0,host);byte[] packet=bytes.toByteArray();in=new DataInputStream(new ByteArrayInputStream(packet,packet.length-17,17));ok(in.readInt()==FightTitles.MAGIC,"Every room snapshot ends with extension");
            }
        }
    }
    public static void main(String[] args)throws Exception {rules();actualImpacts();invariant();wire();System.out.println("PASS FightTitlesCheck: "+checks+" checks");}
}




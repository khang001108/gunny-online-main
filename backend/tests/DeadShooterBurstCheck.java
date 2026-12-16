/** Run against both server and client Battle implementations. */
public final class DeadShooterBurstCheck {
    static int checks;
    static void ok(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }
    static class Flat implements Battle.Ground {
        public boolean solid(int x, int y) { return y >= 300; }
        public int surface(int x, int from) { return 300; }
        public void crater(int x, int y, int radius) {}
    }
    static Battle fresh(int extra, boolean triple) {
        Battle b = new Battle(new Flat()); b.start(true);
        b.units[0].x=100; b.units[1].x=500; b.units[0].y=b.units[1].y=300;
        b.units[0].angle=65; b.units[0].power=75; b.wind=0;
        b.units[0].hp=b.units[0].maxHp=b.units[1].hp=b.units[1].maxHp=30000;
        b.extra=extra; b.triple=triple; b.fire(); return b;
    }
    static void kill(Battle b) { b.units[b.active].hp=0; b.markFallen(b.units[b.active]); }
    static void beforeLaunch() {
        Battle b=fresh(1,false); kill(b); b.tick();
        ok(b.shotSerial==0 && b.ballCount==0 && b.bursts==0,"dead before first release");
        for(int i=0;i<200 && !b.over;i++)b.tick();
        ok(b.over && b.winner==1,"death completes duel");
    }
    static void midVolley(int extra, boolean triple, boolean actualImpact) {
        Battle b=fresh(extra,triple);
        for(int i=0;i<20 && b.shotSerial==0;i++)b.tick();
        ok(b.shotSerial==1 && b.ballCount>0 && b.bursts==extra,"first volley launched");
        if(actualImpact) {
            // Force an already launched projectile to hit its owner with lethal damage.
            b.units[0].hp=1;
            Battle.Ball p=b.balls[0]; p.x=b.units[0].x*256; p.y=Battle.targetY(b.units[0])*256;
            p.vx=p.vy=0; p.age=100; p.damage=100000; p.radius=32;
            b.tick();
            ok(b.units[0].hp==0 && b.units[0].dead,"real self impact killed shooter");
        } else {
            int before=b.ballCount; kill(b); b.tick();
            ok(b.ballCount>0 && b.ballCount<=before,"preserve airborne projectiles");
        }
        ok(b.bursts==0 && b.burstDelay==0 && b.shotSerial==1,"cancel queued volleys immediately");
        for(int i=0;i<1000 && !b.over;i++)b.tick();
        ok(b.shotSerial==1 && b.over && b.ballCount==0,"no post-death shot and no stuck match");
    }
    static void teamTurn(boolean deferred) {
        Battle b=fresh(1,false); b.teams=true; b.unitCount=4; b.deferNext=deferred;
        for(int i=0;i<4;i++) {
            Battle.Unit u=b.units[i]; u.team=i%2; u.human=true;
            u.x=100+i*120; u.y=300; u.hp=u.maxHp=30000; u.dead=false;
        }
        for(int i=0;i<20 && b.shotSerial==0;i++)b.tick();
        kill(b); int oldTurn=b.turn;
        for(int i=0;i<1000 && b.turn==oldTurn && !b.pendingNext && !b.over;i++)b.tick();
        ok(b.shotSerial==1 && b.ballCount==0 && b.bursts==0 && !b.over,"teammates survive, no ghost shot");
        if(deferred) { ok(b.pendingNext,"online waits for playback acknowledgement"); b.completeTurn(); }
        ok(b.turn==oldTurn+1 && b.active==1 && b.units[b.active].hp>0,"turn advances to a living actor");
    }
    public static void main(String[] args) {
        beforeLaunch(); midVolley(1,false,true); midVolley(2,false,false); midVolley(4,true,false); teamTurn(false); teamTurn(true);
        System.out.println("PASS "+checks+" dead-shooter checks");
    }
}

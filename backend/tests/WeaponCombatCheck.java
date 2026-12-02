/** Mixed Common/Special impacts, bounded visual trails, and compatible snapshot flag. */
public final class WeaponCombatCheck {
    static int checks;
    static void ok(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    public static void main(String[] args){
        Battle.Ground ground=new Battle.Ground(){public boolean solid(int x,int y){return y>=200;}public int surface(int x,int from){return 200;}public void crater(int x,int y,int radius){}};
        for(int weapon:WeaponCatalog.ACTIVE){
            Battle b=new Battle(ground);b.start(true);b.units[0].weapon=weapon;
            for(boolean powered:new boolean[]{false,true}){
                b.pow=powered;Battle.Ball shot=b.make(45,60);int damage=shot.damage,radius=shot.radius;
                ok(shot.weapon==weapon&&shot.powered==powered,"Shot keeps equipped weapon and mode");
                ok(!TribalRules.payload(weapon)&&weapon!=AntCaveRules.QUEEN_ARROW,"Player/NPC IDs disjoint");
                ok(b.pcProjectile(shot),"Player artillery uses player physics");
                b.stampTrail(shot);ok(b.trailPowered[b.trailCount-1]==powered&&b.trailWeapon[b.trailCount-1]==weapon,"Trail retains firing weapon and mode");
                shot.x=250*256;shot.y=200*256;b.impact(shot);
                Battle.Blast blast=b.blasts[b.blastCount-1];ok(blast.powered==powered&&blast.weapon==weapon,"Impact retains firing weapon and mode");
                ok(shot.damage==damage&&shot.radius==radius,"Art does not mutate combat values");
                Battle.Blast decoded=new Battle.Blast();decoded.powered=!powered;
                Battle.readBlastRadius(decoded,Battle.blastWireRadius(blast));
                ok(decoded.powered==powered&&decoded.radius==radius,"Snapshot mode and radius round trip/reset");
                ok((Battle.blastWireRadius(blast)&127)==radius,"Existing low radius bits stay identical");
            }
            for(int tick=0;tick<40;tick++){Battle.Ball p=b.make(45,60);p.age=tick;int frame=Battle.visualFrame(p);ok(frame>=0&&frame<16,"16-direction frame in range");}
        }
        for(int npc:new int[]{AntCaveRules.QUEEN_ARROW,TribalRules.SPEAR_SHOT,TribalRules.SPIRIT_SHOT,TribalRules.FIRE_SHOT,TribalRules.CHIEF_SHOT}){
            ok(!WeaponCatalog.valid(npc)&&npc<256,"NPC wire ID reserved and byte safe");
            ok(npc==AntCaveRules.QUEEN_ARROW||TribalRules.payload(npc),"NPC dispatch preserved");
        }
        Battle b=new Battle(ground);b.start(true);Battle.Ball shot=b.make(45,50);
        shot.weapon=9;int[][] v={{100,0,0},{0,-100,4},{-100,0,8},{0,100,12}};
        for(int[] a:v){shot.vx=a[0];shot.vy=a[1];ok(Battle.visualFrame(shot)==a[2],"Electricity follows real velocity");}
        shot.weapon=0;b.stampTrail(shot);b.trailAge[0]=14;shot.powered=true;b.stampTrail(shot);b.ageTrails();
        ok(b.trailCount==1&&b.trailPowered[0],"Trail compaction retains powered metadata");
        for(int i=0;i<20;i++){shot.powered=i%2==0;shot.x=(200+i)*256;b.impact(shot);}
        ok(b.blastCount==16,"Multi-projectile impacts stay bounded");
        for(int i=0;i<25;i++)b.tickVisuals();ok(b.blastCount==0,"Impact art keeps original lifetime");
        System.out.println("PASS WeaponCombatCheck: "+checks+" checks");
    }
}

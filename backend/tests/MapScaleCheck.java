import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Enlarged collision, dungeon registration and required matching release. */
public final class MapScaleCheck {
    static int checks;
    static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception {
        ok(Battle.W==600&&Battle.H==330,"Both map dimensions enlarged by 125%");
        ok(!GameRelease.accepts(GameRelease.HF46_MAGIC),"Old terrain clients cannot join new server");
        var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"MapScale",70);host.tribal=host.tribal797=true;
        try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
            server.clock.shutdownNow();
            for(int map=0;map<MapCatalog.COUNT;map++){
                var ground=server.new Ground(map);byte[] expected=Files.readAllBytes(Path.of("client/assets1/collision"+map+".dat"));
                ok(expected.length==24750,"Expanded masks cover 600x330");
                for(int y=0;y<Battle.H;y++)for(int x=0;x<Battle.W;x++){
                    int bit=y*Battle.W+x;
                    if(ground.solid(x,y)!=((expected[bit>>3]&(1<<(bit&7)))!=0))throw new AssertionError("Server/client collision mismatch: map "+map+", "+x+","+y);
                }
                ok(true,"Entire map agrees with client collision");
                var image=ImageIO.read(Path.of("backend/assets/land"+map+".png").toFile());ok(image.getWidth()==600&&image.getHeight()==330,"No artificial extra terrain rows");
                ground.crater(598,328,18);ok(!ground.solid(600,100)&&!ground.solid(100,330),"Edge crater respects expanded bounds");
            }
            for(int index=0;index<MapCatalog.PVP_COUNT;index++){
                int map=MapCatalog.pvpId(index);
                var room=server.new Room(host,map,0,0);room.start();
                for(int actor=0;actor<room.battle.unitCount;actor++){
                    var u=room.battle.units[actor];
                    ok(u.x>=0&&u.x<Battle.W&&u.y<Battle.H,"PvP actor stays on enlarged map "+map);
                    ok(room.ground.solid(u.x-2,u.y)||room.ground.solid(u.x+2,u.y),"PvP feet register with scaled terrain "+map);
                }
                if(map>=12){
                    int x=room.battle.units[0].x,y=room.battle.units[0].y;
                    ok(room.ground.solid(x-2,y)||room.ground.solid(x+2,y),"Selected PC map supplies a solid spawn");
                    room.ground.crater(x,y,18);
                    for(int px=x-2;px<=x+2;px++){
                        int bit=y*Battle.W+px;
                        boolean hard=(room.ground.hard[bit>>3]&(1<<(bit&7)))!=0;
                        ok(room.ground.solid(px,y)==hard,"PC crater removes soft terrain and preserves immutable terrain");
                    }
                }
            }
            for(int stage:new int[]{1,2,3,4,5,6}){
                var room=server.new Room(host,6,2,-1,true);room.kind=3;room.dungeonStage=stage;room.difficulty=0;room.refreshWaiting();room.start();var b=room.battle;
                for(int actor=0;actor<b.unitCount;actor++){
                    var u=b.units[actor];if(u.hp<=0)continue;
                    ok(u.x>=0&&u.x<Battle.W&&u.y<Battle.H,"Living actor stays on enlarged map: stage "+stage+", actor "+actor);
                    ok(room.ground.solid(u.x-2,u.y)||room.ground.solid(u.x+2,u.y),"Feet register with scaled native terrain: stage "+stage+", actor "+actor);
                }
                if(TribalRules.twins(b))for(int level=1;level<=3;level++)for(int kind:new int[]{TribalRules.BROTHER,TribalRules.SISTER})
                    ok(TribalRules.platformY(b,kind,level)<Battle.H,"Bulan tier remains on actual scaled platform");
            }
        }
        ok(Battle.projectileSize(0)==16&&Battle.projectileSize(4)==32,"Projectile art sizes unchanged");
        ok(Battle.gravity(new Battle.Ball())==11&&Battle.baseDamage(0)==290,"Gravity and base damage unchanged");
        System.out.println("PASS MapScaleCheck: "+checks+" checks");
    }
}



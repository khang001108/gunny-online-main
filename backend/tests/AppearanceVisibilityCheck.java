import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
public final class AppearanceVisibilityCheck {
 static int n;
 static void ck(boolean b){if(!b)throw new AssertionError("visibility check "+n);n++;}
 static int last(DataInputStream in)throws IOException{int last=-1;while(in.available()>0)last=in.readUnsignedByte();return last;}
 static int wire(DataInputStream in)throws IOException{in.readUTF();in.readUnsignedByte();in.readUnsignedByte();return in.readUnsignedByte();}
 public static void main(String[] args)throws Exception{
  for(int worn=0;worn<256;worn++)for(int flags=0;flags<8;flags++){
   int mask=AppearanceVisibility.visualMask(worn,flags);
   ck(mask==(worn&~(((flags&1)!=0?8:0)|((flags&2)!=0?64:0))));
   ck((mask&~72)==(worn&~72));
   boolean custom=AppearanceVisibility.custom(worn,flags);
   ck(custom==((worn&2)==0||(flags&4)!=0));
   int packed=AppearanceVisibility.wire(custom,flags);
   ck((packed!=0)==custom);if(custom)ck(AppearanceVisibility.fromWire(packed)==(flags&3));
  }
  CloudStore.Memory store=new CloudStore.Memory();store.register("visibility@local.test","test-password-123","Visibility");
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   ServerCheck.base="http://127.0.0.1:"+server.port();String token=Equipment718ServerCheck.login("visibility@local.test");
   CloudStore.Profile p=server.sessions.get(token).profile;p.wornMask=255;p.custom=false;p.skin=1;p.look=new int[]{1,2,3,4,5,6};
   int[] original=p.look.clone(),gear=ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p),p.gender,p.look[0],p.look[1],p.look[4]);
   for(int i=0;i<8;i++){
    final int flags=i;DataInputStream reply=Equipment718ServerCheck.call(token,"equip",o->{o.writeByte(9);o.writeByte(flags);});
    ck(wire(reply)==AppearanceVisibility.wire(p.custom,flags));ck(last(reply)==(flags&3));
    ck(p.wornMask==255&&p.skin==1&&Arrays.equals(original,p.look));
    ck(Arrays.equals(gear,ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p),p.gender,p.look[0],p.look[1],p.look[4])));
    ck(last(Equipment718ServerCheck.call(token,"shop",o->o.writeByte(0x49)))==(flags&3));
    ck(p.hiddenAccessories==(flags&3)&&p.custom==((flags&4)!=0));
   }
   try{Equipment718ServerCheck.call(token,"equip",o->{o.writeByte(9);o.writeByte(8);});throw new AssertionError("invalid flags accepted");}catch(IOException expected){n++;}
   ck(p.hiddenAccessories==3&&p.wornMask==255);
   // Old boolean readers still see true for layered appearances and false for a displayed set.
   ck(wire(Equipment718ServerCheck.call(token,"profile",null))==7);
  }
  System.out.println("PASS AppearanceVisibilityCheck: "+n+" checks (HTTP, wire, stats, flags)");
 }
}

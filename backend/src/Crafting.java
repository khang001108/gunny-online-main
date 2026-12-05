import java.io.*;
import java.util.*;

/** Server rolls are stored together with consumption under one idempotent receipt. */
final class Crafting {
    static boolean handles(String op) {
        return op.equals("forgechance") || op.equals("buycraft") || op.equals("fusestones") || op.equals("transferforge") || op.equals("fusepc") || op.equals("transferpc") || op.equals("forgegoods") || op.equals("forgestock");
    }

    static void handle(GunnyServer server,String op,GunnyServer.Session session,
                       DataInputStream in,DataOutputStream out)throws Exception {
        if(op.equals("fusestones")||op.equals("transferforge"))throw new IllegalArgumentException("Cập nhật game để dùng quy tắc Tiệm Rèn mới");
        if(op.equals("forgestock")){session.profile=server.store.profile(session.id);write(out,session.profile,0,0);return;}
        if(session.room!=0)throw new IllegalArgumentException("Rời phòng trước khi mua hoặc rèn.");
        Map<String,Object> payload=new LinkedHashMap<>();
        String action;int[] config=ForgeAdmin.active.clone();String quoted="";
        if(op.equals("buycraft")) {
            action="buy";
            int type=in.readUnsignedByte(), quantity=in.readUnsignedShort();
            if(type>6||quantity<1||quantity>1000)throw new IllegalArgumentException("Sai vật liệu.");
            payload.put("material",type);
            payload.put("quantity",quantity);
        }else if(op.equals("forgegoods")){
            action="supplybuy";int material=in.readUnsignedByte(),quantity=in.readUnsignedShort();quoted=in.readUTF();config=decode(quoted);
            if(material<0||material>6||quantity<1||quantity>1000)throw new IllegalArgumentException("Sai nguyên liệu rèn");
            payload.put("material",material);payload.put("quantity",quantity);payload.put("price",material<5?config[5+material]:ForgeExchangeRules.supplyPrice(material,config));
        }else if(op.equals("fusepc")){
            action="fusion2";int grade=in.readUnsignedByte(),quantity=in.readUnsignedShort(),charm=in.readUnsignedByte();quoted=in.readUTF();config=decode(quoted);
            if(grade<1||grade>4||quantity<1||quantity>1000||charm>5)throw new IllegalArgumentException("Sai yêu cầu dung luyện");
            payload.put("grade",grade);payload.put("quantity",quantity);payload.put("charm",charm);payload.put("rate",config[grade-1]);payload.put("fee",config[4]);
        }else if(op.equals("transferpc")){
            action="transfer";
            int sex=in.readUnsignedByte(),kind=in.readUnsignedByte(),source=in.readUnsignedByte(),target=in.readUnsignedByte();
            int rank=in.readUnsignedByte(),progress=in.readUnsignedShort(),targetRank=in.readUnsignedByte(),targetProgress=in.readUnsignedShort();
            ForgeRules.index(sex,kind,source);ForgeRules.index(sex,kind,target);
            ForgeExchangeRules.transfer(kind,source,target,rank,progress,targetRank,targetProgress);
            payload.put("sex",sex);payload.put("kind",kind);payload.put("source",source);payload.put("target",target);
            payload.put("rank",rank);payload.put("progress",progress);payload.put("targetRank",targetRank);payload.put("targetProgress",targetProgress);
        }else{
            action="forge";
            int sex=in.readUnsignedByte(),kind=in.readUnsignedByte(),item=in.readUnsignedByte();
            int rank=in.readUnsignedByte(),grade=in.readUnsignedByte(),quantity=in.readUnsignedByte();
            boolean lucky=in.readBoolean(),protect=in.readBoolean();
            if(!ForgeRules.allowed(kind)||ForgeRules.chance(rank,grade,quantity,lucky)==0)
                throw new IllegalArgumentException("Sai yêu cầu cường hóa.");
            ForgeRules.index(sex,kind,item);
            payload.put("sex",sex);payload.put("kind",kind);payload.put("item",item);
            payload.put("rank",rank);payload.put("grade",grade);payload.put("quantity",quantity);
            payload.put("lucky",lucky);payload.put("protect",protect);
        }
        String key=in.readUTF();
        if(op.equals("forgechance")&&in.available()>0){int percent=in.readUnsignedByte();if(in.available()!=0||(percent!=0&&percent!=15&&percent!=25&&percent!=40)||Boolean.TRUE.equals(payload.get("lucky"))!=(percent>0))throw new IllegalArgumentException("Sai vé cường hóa");payload.put("luckyPercent",percent);}
        if(!key.matches("[A-Za-z0-9_-]{1,64}"))throw new IllegalArgumentException("Sai mã giao dịch rèn");
        if(!quoted.isEmpty()&&!quoted.equals(ForgeAdmin.quote(ForgeAdmin.active))&&!server.store.craftingRecorded(session.id,action,payload,key))throw new IllegalArgumentException("Cấu hình hoặc giá đã đổi. Mở lại Tiệm Rèn để tải giá mới.");
        int roll=server.random.nextInt(10000);
        if(action.equals("fusion2")&&Json.num(payload,"charm",0)!=0&&Json.num(payload,"charm",0)!=5){if(!server.store.craftingRecorded(session.id,action,payload,key))throw new IllegalArgumentException("Dung luyện chỉ dùng bùa vàng 25%");roll=0;}else if(action.equals("fusion2")){roll=0;int chance=ForgeExchangeRules.chance(Json.num(payload,"grade",0),Json.num(payload,"charm",0),config);for(int i=0;i<Json.num(payload,"quantity",0);i++)if(server.random.nextInt(10000)<chance)roll++;}
        session.profile=server.store.crafting(session.id,action,payload,key,roll);
        if(action.equals("forge")&&!session.profile.testCheats)server.quests.forge(session.id,key,server.store.craftingSuccess(session.id,key,payload),Json.num(payload,"rank",0));
        if(op.equals("forgechance")||op.equals("buycraft")){GunnyServer.profile(out,session.profile);out.writeInt(session.profile.shoppingMoney);Expansion780.write(out,session.profile);}
        else write(out,session.profile,action.equals("fusion2")?server.store.fusionSuccesses(session.id,key):0,action.equals("fusion2")?Json.num(payload,"quantity",0):0);
    }
    static int[] decode(String quote){String[] parts=quote.split(",",-1);if(parts.length!=10)throw new IllegalArgumentException("Sai cấu hình rèn");int[] cfg=new int[10];for(int i=0;i<10;i++)cfg[i]=Integer.parseInt(parts[i]);return ForgeExchangeRules.validate(cfg);}
    static void write(DataOutputStream out,CloudStore.Profile p,int successes,int attempts)throws IOException{
        GunnyServer.profile(out,p);out.writeInt(p.shoppingMoney);Expansion780.write(out,p);for(int i=0;i<5;i++)out.writeInt(p.forgeSupplies[i]);for(int n:ForgeAdmin.active)out.writeInt(n);out.writeInt(successes);out.writeInt(attempts);out.writeInt(p.forgeSupplies[5]);out.writeInt(p.forgeSupplies[6]);
    }
}

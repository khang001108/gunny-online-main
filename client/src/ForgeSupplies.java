import java.io.*;import javax.microedition.rms.RecordStore;
/** Separate offline stock and online stock; only the public settings cache is shared. */
final class ForgeSupplies {
 final PhoneCanvas c;final int[] local=new int[7],online=new int[7],settings=new int[10];boolean loaded;
 int successes,attempts;
 ForgeSupplies(PhoneCanvas canvas){c=canvas;for(int i=0;i<10;i++)settings[i]=ForgeExchangeRules.DEFAULT[i];load();}
 int count(int i){return(c.onlineAccount()?online:local)[i];}
 int price(int i){return ForgeExchangeRules.supplyPrice(i,settings);}
 String quote(){String s="";for(int i=0;i<10;i++)s+=(i==0?"":",")+settings[i];return s;}
 void load(){try{RecordStore r=RecordStore.openRecordStore("gunny-forge-supplies2",true);if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));int version=in.readInt();if(version!=2&&version!=3)throw new IOException();for(int i=0;i<(version==2?5:7);i++)local[i]=in.readInt();for(int i=0;i<10;i++)settings[i]=in.readInt();ForgeExchangeRules.validate(settings);}r.closeRecordStore();}catch(Exception ignored){}}
 void write(DataOutputStream out)throws IOException{out.writeInt(3);for(int i=0;i<7;i++)out.writeInt(local[i]);for(int i=0;i<10;i++)out.writeInt(settings[i]);}
 void save(){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);write(out);out.close();RecordStore r=RecordStore.openRecordStore("gunny-forge-supplies2",true);byte[] data=b.toByteArray();if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);r.closeRecordStore();}catch(Exception ignored){}}
 void read(DataInputStream in)throws IOException{for(int i=0;i<5;i++){int n=in.readInt();if(n<0||n>999999)throw new IOException("Sai nguyên liệu rèn");online[i]=n;}int[] cfg=new int[10];for(int i=0;i<10;i++)cfg[i]=in.readInt();ForgeExchangeRules.validate(cfg);for(int i=0;i<10;i++)settings[i]=cfg[i];successes=in.readInt();attempts=in.readInt();if(c.net.forgeExchangeVersion>=3){online[5]=in.readInt();online[6]=in.readInt();for(int i=5;i<7;i++)if(online[i]<0||online[i]>999999)throw new IOException("Sai bùa rèn");}loaded=true;save();}
 void reset(){loaded=false;for(int i=0;i<7;i++)online[i]=0;}
 void refresh(){if(c.onlineAccount()&&c.net.forgeExchangeVersion>=2&&!loaded&&!c.net.busy&&c.net.operation.length()==0&&c.net.pending.length()==0)c.net.request("forgestock");}
 boolean buy(int type,int quantity){if(c.onlineAccount())return false;ForgeLocal.ready(c);if(!ForgeExchangeRules.activeSupply(type)||quantity<1||quantity>1000||local[type]>999999-quantity||c.shoppingMoney<price(type)*quantity)throw new IllegalArgumentException("Chưa đủ tiền hoặc túi nguyên liệu đầy");c.shoppingMoney-=price(type)*quantity;local[type]+=quantity;ForgeLocal.commit(c);return true;}
}

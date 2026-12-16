import java.lang.reflect.*;
import sun.misc.Unsafe;
public final class TouchNpcCheck {
 static int checks;
 static void ok(boolean c,String why){if(!c)throw new AssertionError(why);checks++;}
 static void set(Object o,String name,Object value)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
 static Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 public static void main(String[] args)throws Exception{
  Field uf=Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);Unsafe u=(Unsafe)uf.get(null);
  PhoneCanvas c=(PhoneCanvas)u.allocateInstance(PhoneCanvas.class);OnlineClient net=(OnlineClient)u.allocateInstance(OnlineClient.class);set(net,"c",c);
  OnlineSocial social=new OnlineSocial(net);social.opened=social.inviting=true;social.count=25;social.tab=0;
  for(int wide=0;wide<2;wide++){
   c.wideLayout=wide==1?new Native360Layout(c):null;int top=wide==1?48:66;
   int x=100,y=top+38;social.page=0;
   ok(social.listPress(x,y,100,100),"row captures before action");
   ok(social.listDrag(x,y-25),"swipe handled");ok(social.page==1,"up goes next");
   social.listDrag(x,y-45);social.listRelease(x,y-45);ok(social.page==1,"one page per swipe");
   social.listPress(x,y,100,100);social.listRelease(x,y+25);ok(social.page==0,"release-only down goes previous");
   social.listPress(x,y,100,100);social.listRelease(x,y+25);ok(social.page==0,"clamped at first page");
   social.page=4;social.listPress(x,y,100,100);social.listRelease(x,y-25);ok(social.page==4,"clamped at last page");
   int tx=wide==1?248:243,ty=wide==1?60:80;
   social.listPress(tx,ty,240,80);ok(social.page==0,"track top");social.listDrag(tx,wide==1?137:189);social.listRelease(tx,wide==1?137:189);ok(social.page==4,"track end");
   social.viewing=true;ok(!social.listPress(x,y,100,100),"profile unaffected");social.viewing=false;
   social.searching=true;ok(!social.listPress(x,y,100,100),"search unaffected");social.searching=false;
   social.friendsPopup=true;social.tab=3;social.page=0;social.listPress(x,y,100,100);social.listRelease(x,y-25);ok(social.page==1,"5-row search tab scroll");social.friendsPopup=false;social.tab=0;
  }
  c.mode=0;net.logged=true;
  LobbyChat chat=new LobbyChat(net);set(chat,"opened",true);set(chat,"channel",getStatic(LobbyChat.class,"CONTACTS"));
  Class<?> contact=Class.forName("LobbyChat$Contact");Constructor<?> ctor=contact.getDeclaredConstructor(int.class,String.class);ctor.setAccessible(true);Object contacts=Array.newInstance(contact,25);for(int i=0;i<25;i++)Array.set(contacts,i,ctor.newInstance(i+1,"Friend"+i));set(chat,"contacts",contacts);
  for(int wide=0;wide<2;wide++){
   c.wideLayout=wide==1?new Native360Layout(c):null;int top=wide==1?43:70;set(chat,"first",0);
   ok(chat.contactPress(100,top+35,100,100),"contact capture");chat.contactDrag(100,top+7);ok(((Integer)get(chat,"first")).intValue()==2,"contacts move two rows");chat.contactRelease(100,top+7);ok(((Integer)get(chat,"first")).intValue()==2,"contacts release stable");
   chat.contactPress(100,top+7,100,100);chat.contactRelease(100,top+70);ok(((Integer)get(chat,"first")).intValue()==0,"contacts clamp");
  }
  int[][] ids={{32,73,94},{33,115,106},{34,113,105},{35,33,95},{36,115,106}};
  for(int[] id:ids){ok(WeaponSound.resource(DungeonSound.launch(id[0],0))==id[1],"NPC launch "+id[0]);ok(WeaponSound.resource(DungeonSound.impact(id[0]))==id[2],"NPC impact "+id[0]);}
  ok(DungeonSound.melee(1)&&DungeonSound.melee(2)&&DungeonSound.melee(4)&&!DungeonSound.melee(3),"NPC melee types");
  ok(!DungeonSound.reserved(9)&&!DungeonSound.reserved(31)&&DungeonSound.reserved(32)&&DungeonSound.reserved(36)&&!DungeonSound.reserved(37),"reserved IDs do not overlap player weapons");
  System.out.println("TOUCH_NPC_CHECK: "+checks+" passed");
 }
 static Object getStatic(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f.get(null);}
}

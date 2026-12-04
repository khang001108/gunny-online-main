public final class CountedPropsCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static Battle fresh(int item){Battle b=AngelRulesCheck.fresh(item);b.wind=17;return b;}
 public static void main(String[] args){
  for(int id:new int[]{7,8,9,13}){
   Battle b=fresh(id);Battle.Unit u=b.units[0];int index=AngelRules.index(id);u.angelCounts[index]=0;ok(!b.item(0)&&u.itemUsed==0&&u.energy==1000,"new item requires purchased stock");u.angelCounts[index]=3;
   ok(b.item(0),"activate counted item");ok(u.angelCounts[index]==(id==9?3:2),"immediate buffs spend now; nuclear spends on throw");
   if(id==9){b.fire();ok(u.angelCounts[index]==2,"nuclear throw consumes exactly one");}
  }
  for(int prop=0;prop<=5;prop++){
   Battle b=fresh(9);b.units[0].rage=100;ok(b.prop(prop)&&!b.item(0)&&b.units[0].angelCounts[6]==3,"every ordinary buff blocks nuclear without stock debit");
   b=fresh(9);b.units[0].rage=100;ok(b.item(0),"nuclear activates alone");int energy=b.units[0].energy;ok(!b.prop(prop)&&b.units[0].energy==energy,"nuclear blocks buffs in reverse order");
  }
  for(int id:new int[]{7,8,13}){Battle b=fresh(id);b.units[0].angelCounts[AngelRules.index(id)]=1;ok(b.item(0)&&b.units[0].angelCounts[AngelRules.index(id)]==0&&b.units[0].itemUsed==1,"last immediate item is applied and spent exactly once");ok(id==7?b.piercingShot:id==8?b.wind==-17:b.units[0].armorBuff==1000,"last-item effect is not rejected after debit");}
  for(int item=0;item<15;item++)if(BattleProps.valid(item)&&item!=9){
   Battle b=fresh(9);b.units[0].kit[1]=item;b.units[0].rage=0;ok(b.item(1)&&!b.item(0),"every loadout item blocks nuclear");
   b=fresh(9);b.units[0].kit[1]=item;ok(b.item(0)&&!b.item(1),"nuclear blocks every other loadout item");
  }
  Battle b=fresh(9);ok(b.item(0),"standalone nuclear");b.units[0].angle=45;b.units[0].power=60;b.fire();int emitted=0;for(int t=0;t<300&&b.turn==1;t++){int before=b.shotSerial;b.tick();if(b.shotSerial>before)emitted++;}ok(emitted==1&&!b.triple&&!b.pow&&b.extra==0&&b.boost==0,"nuclear emits a single normal-power volley");
  System.out.println("PASS CountedPropsCheck: "+checks+" checks");
 }
}

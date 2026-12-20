/** Consumable angels: a selected item replaces this turn's shot. */
final class AngelRules {
 static final int REVIVE=14,COUNT=9,HOLY_TICK_FX=56;
 static final int[] IDS={10,11,12,14,7,8,9,13,15},PRICES={50,50,50,100,50,50,100,50,-1};
 static final String[] SHORT_NAMES={"Thánh","Khiết","Sát","Hồi sinh"};
 static final String[] NAMES={"Thiên sứ thánh","Thiên sứ khiết","Thiên sứ sát","Thiên sứ hồi sinh","Xuyên giáp","Đảo gió","Nguyên tử","Khiên phòng hộ","Khiên Aegis"};
 static int index(int id){for(int i=0;i<COUNT;i++)if(IDS[i]==id)return i;return -1;}
 static boolean buyable(int index){return index>=0&&index<COUNT&&PRICES[index]>=0;}
 static boolean stock(int id){return index(id)>=0;}
 static boolean is(int id){int index=index(id);return index>=0&&index<4;}
 static String description(int i){if(i>=4)return BattleProps.DETAILS[IDS[i]];return i==0?"Ném trúng: hồi 20% HP tối đa (tối đa 3.000) ngay và ở lượt kế của người nhận. Tổng 2 lượt.":i==1?"Ném trúng: tạo giáp hấp thụ 15% HP tối đa (tối đa 1.000) sát thương, giữ đến khi hết giáp.":i==2?"Ném trúng: +50% sát thương gốc (tối đa 1.000) trong lượt kế của người nhận.":"Ném trúng đồng đội đã ngã: hồi sinh với 75% HP tối đa.";}
 static boolean arm(Battle b,int id){Battle.Unit u=b.units[b.active];int i=index(id);if(i<0||u.angelCounts[i]<1)return false;u.angelHolding=b.angelShot=id;return true;}
 static void reset(Battle b){b.angelShot=0;b.angelFired=false;for(int i=0;i<b.units.length;i++){Battle.Unit u=b.units[i];u.angelHolding=u.angelShield=u.angelHoly=u.angelSlay=0;u.angelSlayActive=false;}}
 static void turn(Battle b,int actor){
  Battle.Unit previous=b.units[b.active];if(previous.angelSlayActive){previous.angelSlay=0;previous.angelSlayActive=false;}
  Battle.Unit u=b.units[actor];
  if(u.hp>0&&u.angelHoly>0){u.angelHoly--;heal(u,Math.min(3000,Math.max(1,u.maxHp/5)));u.lastBuff=HOLY_TICK_FX;}
  if(u.hp>0&&u.angelSlay>0)u.angelSlayActive=true;
 }
 static void heal(Battle.Unit u,int amount){amount=PetSpecialSkills.heal(u,amount);if(u.hp<=0||u.dead)return;u.propHeal=Math.min(amount,Math.max(0,u.maxHp-u.hp));u.hp+=u.propHeal;u.lastBuff=21;u.flashTicks=36;}
 static int absorb(Battle.Unit u,int damage){int amount=Math.min(u.angelShield,Math.max(0,damage));u.angelShield-=amount;return damage-amount;}
 static void impact(Battle b,Battle.Ball ball){
  int x=ball.x/256,y=ball.y/256,best=-1,distance=38*38;
  for(int i=0;i<b.unitCount;i++){
   Battle.Unit u=b.units[i];if(u.npc!=0||ball.angel==REVIVE&&!b.ally(ball.owner,i))continue;
   boolean dead=u.hp<=0;if((ball.angel==REVIVE)!=dead||dead&&!u.dead||!dead&&u.dead)continue;
   int dx=x-(dead?u.deathX:u.x),dy=y-(dead?u.deathY-12:Battle.targetY(u)),d=dx*dx+dy*dy;
   if(d<distance){distance=d;best=i;}
  }
  Battle.Blast fx=new Battle.Blast();fx.x=x;fx.y=y;fx.angel=ball.angel;fx.owner=ball.owner;if(b.blastCount<b.blasts.length)b.blasts[b.blastCount++]=fx;
  if(best>=0){
   Battle.Unit u=b.units[best];
   if(ball.angel==10){heal(u,Math.min(3000,Math.max(1,u.maxHp/5)));u.angelHoly=1;}
   else if(ball.angel==11){u.angelShield=Math.min(1000,Math.max(1,u.maxHp*15/100));u.lastBuff=22;u.flashTicks=36;}
   else if(ball.angel==12){u.angelSlay=1;u.angelSlayActive=false;u.lastBuff=23;u.flashTicks=36;}
   else {int px=u.deathX,py=b.ground.surface(px,Math.max(0,u.deathY-8));if(py>=Battle.H||!MapSpawns.safe(b.ground,px,py)){b.spawn(best,best,b.unitCount);px=u.x;py=u.y;}u.x=px;u.y=py;u.vy=0;u.dead=false;u.hp=Math.max(1,u.maxHp*75/100);u.freezeTurns=u.frozen=u.invisible=0;u.angelHoly=u.angelSlay=u.angelShield=0;u.angelSlayActive=false;u.propHeal=u.hp;u.lastBuff=25;u.flashTicks=36;b.refreshAim(u);}
  }
  b.hitSerial++;
 }
}

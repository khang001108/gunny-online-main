/** Owner volley -> automatic equipped attack -> animation -> one damage -> next turn. */
public final class PetTurnSequenceCheck {
 static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  for(boolean ice:new boolean[]{false,true}){
   Battle b=FullPetBattleCheck.make(0,3);int owner=b.active,turn=b.turn,hp=b.units[1].hp;
   b.freezeShot=ice;PetCombat.fired(b);b.freezeShot=false;PetCombat.end(b);
   ok(PetCombat.phase(b)&&PetCombat.waiting(b),"equipped passive starts after ordinary/ice shot");
   ok(b.units[1].hp==hp,"no damage before animation");int ticks=b.units[owner].pet.fxTicks;
   for(int i=0;i<ticks;i++){
    ok(b.turn==turn,"owner retains turn while pet animates");PetCombat.tick(b);
    if(i+1<ticks){ok(PetCombat.advance(b),"pet phase holds turn");ok(b.units[1].hp==hp,"damage must wait");}
   }
   PetCombat.advance(b);ok(b.units[1].hp<hp,"one automatic attack after animation");int after=b.units[1].hp;
   PetCombat.advance(b);ok(b.units[1].hp==after,"no duplicate passive damage");
   ok(!PetCombat.use(b,0),"passive cannot be activated as an item");
  }
  Battle b=FullPetBattleCheck.make(0,3);PetCombat.end(b);ok(!PetCombat.phase(b),"passing without firing does not invent a pet attack");
  b=FullPetBattleCheck.make(0,3);b.unitCount=3;b.units[0].x=100;b.units[0].y=280;b.units[1].x=550;b.units[1].y=280;b.units[2].x=200;b.units[2].y=280;b.units[2].hp=b.units[2].maxHp=30000;
  PetCombat.fired(b);Battle.Ball ray=new Battle.Ball();ray.owner=0;ray.x=550*256;ray.y=280*256;ray.radius=28;ray.damage=100;
  b.impact(ray);PetCombat.end(b);ok(b.units[0].pet.queuedTarget==1,"pet attacks the hit point, not the enemy nearest its owner");
  ok(PetCombat.beatCoordinate(b,0,true)==550&&PetCombat.beatCoordinate(b,0,false)==280,"pet beat marker records the actual projectile endpoint");
  int marker=-1;for(int i=0;i<b.blastCount;i++)if(PetCombat.beatMarker(b.blasts[i]))marker=i;ok(marker>=0,"beat anchor exists in the ordinary snapshot list");
  Battle remote=FullPetBattleCheck.make(0,3);remote.unitCount=b.unitCount;remote.active=b.active;remote.turn=b.turn;remote.blastCount=b.blastCount;
  for(int i=0;i<b.blastCount;i++){Battle.Blast copy=new Battle.Blast();copy.x=b.blasts[i].x;copy.y=b.blasts[i].y;copy.radius=b.blasts[i].radius;remote.blasts[i]=copy;}
  java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();PetWire.write(new java.io.DataOutputStream(bytes),b,true,true);PetWire.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())),remote,true,true);
  ok(PetCombat.beatCoordinate(remote,0,true)==550&&PetCombat.beatCoordinate(remote,0,false)==280,"online anchor survives existing PetWire snapshot without private queued target data");
  b=FullPetBattleCheck.make(0,3);PetCombat.fired(b);ray=new Battle.Ball();ray.owner=0;ray.radius=28;PetCombat.impactPoint(b,ray,1100,30);PetCombat.end(b);
  ok(PetCombat.phase(b)&&b.units[0].pet.queuedTarget==-1&&b.units[0].pet.queuedDamage==0,"a missed shot animates at its endpoint without remote auto-hit");
  int before=b.units[1].hp;while(b.units[0].pet.fxTicks>0)PetCombat.tick(b);PetCombat.advance(b);ok(b.units[1].hp==before,"missed impact cannot damage a distant enemy");
  System.out.println("PASS PetTurnSequenceCheck: shot/ice/passive animation and exactly-once damage");
 }
}

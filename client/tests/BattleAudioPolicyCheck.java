public final class BattleAudioPolicyCheck {
 static int count;
 static void ok(boolean b,String what){if(!b)throw new AssertionError(what);count++;}
 public static void main(String[] args){
  int launch=WeaponSound.shoot(0,false),impact=WeaponSound.bomb(0,false),next=WeaponSound.shoot(1,true);
  ok(BattleAudioPolicy.priority(impact)>BattleAudioPolicy.priority(launch),"impact ahead of queued launch");
  ok(BattleAudioPolicy.priority(launch)>BattleAudioPolicy.priority(39),"launch ahead of prop");
  ok(BattleAudioPolicy.priority(launch)>BattleAudioPolicy.priority(44),"launch ahead of walking");
  ok(BattleAudioPolicy.supersedes(impact,launch),"no delayed launch after impact");
  ok(BattleAudioPolicy.supersedes(launch,20),"charge cancelled by launch");
  ok(BattleAudioPolicy.supersedes(impact,44),"stale footstep purged");
  ok(!BattleAudioPolicy.supersedes(next,impact),"later launch does not remove prior impact");
  ok(!BattleAudioPolicy.supersedes(impact,WeaponSound.bomb(1,true)),"distinct impacts preserved");
  ok(!BattleAudioPolicy.supersedes(39,launch),"prop cannot supersede shot");
  ok(!BattleAudioPolicy.expired(launch,349)&&BattleAudioPolicy.expired(launch,350),"launch TTL");
  ok(!BattleAudioPolicy.expired(impact,449)&&BattleAudioPolicy.expired(impact,450),"impact TTL");
  ok(BattleAudioPolicy.expired(44,200),"old steps not replayed");
  ok(BattleAudioPolicy.duplicate(impact,64)&&!BattleAudioPolicy.duplicate(impact,65),"same-frame impacts coalesce");
  ok(!BattleAudioPolicy.duplicate(launch,10),"new volley preserved");
  ok(BattleAudioPolicy.priority(40)>BattleAudioPolicy.priority(impact),"results take precedence");
  System.out.println("PASS BattleAudioPolicyCheck: "+count+" checks");
 }
}

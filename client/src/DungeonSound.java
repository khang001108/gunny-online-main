/** Maps reserved Java NPC payloads to original Flash sound resources.
 * ThirdSimpleLongNpcFirst uses ball 58; ThirdSimpleKingThird 54/55;
 * ThirdSimpleKingFour 53. ThirteenNormalAntBoss uses 51 (queen fallback).
 * Local melee/spirit/totem adaptations have no proven original sound ID.
 */
final class DungeonSound {
 static final int MELEE_START=WeaponSound.SHOOT_BASE+33, MELEE_HIT=WeaponSound.BOMB_BASE+95;
 static int launch(int weapon,int npc){
  if(weapon==32)return WeaponSound.SHOOT_BASE+73;
  if(weapon==33)return WeaponSound.SHOOT_BASE+115;
  if(weapon==34)return WeaponSound.SHOOT_BASE+113;
  if(weapon==35)return WeaponSound.SHOOT_BASE+33;
  if(weapon==36)return WeaponSound.SHOOT_BASE+115;
  return WeaponSound.shoot(weapon,false);
 }
 static int impact(int weapon){
  switch(weapon){case 32:return WeaponSound.BOMB_BASE+94;case 33:return WeaponSound.BOMB_BASE+106;case 34:return WeaponSound.BOMB_BASE+105;case 35:return WeaponSound.BOMB_BASE+95;case 36:return WeaponSound.BOMB_BASE+106;default:return MELEE_HIT;}
 }
 static boolean reserved(int weapon){return weapon>=32&&weapon<=36;}
 static boolean melee(int npc){return npc==1||npc==2||npc==4;}
}

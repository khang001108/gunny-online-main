/** Weapon sound IDs from Gunny Flash BallList.xml, indexed by WeaponCatalog ID.
 * Source: phucdz2kk4/Gunny GameAdmin/Backup/XMLReader/XMLImport/BallList.xml.
 * Separate event namespace prevents collisions with UI, plane and landing cues.
 */
final class WeaponSound {
 static final int SHOOT_BASE=200, BOMB_BASE=400, EVENT_LIMIT=600;
 // Flash UseFlySkill selects Ball ID 3: ShootSound 023, BombSound 096.
 static final int PLANE_LAUNCH=SHOOT_BASE+23, PLANE_LAND=BOMB_BASE+96;
 // BallList: freeze ID 1, atomic ID 4, shared angel art ID 64.
 // Aegis has no verified Flash ball ID; reuse the support-impact sound.
 static final int PROP_ACTIVATE=39, SUPPORT_LAUNCH=SHOOT_BASE+23,
  SUPPORT_IMPACT=BOMB_BASE+93, NUCLEAR_LAUNCH=SHOOT_BASE+69,
  NUCLEAR_IMPACT=BOMB_BASE+88, AEGIS_BLOCK=SUPPORT_IMPACT;
 static int shot(boolean fly,boolean freeze,int angel,boolean nuclear,int weapon,boolean powered){
  if(fly)return PLANE_LAUNCH;
  if(nuclear)return NUCLEAR_LAUNCH;
  if(freeze||angel>0)return SUPPORT_LAUNCH;
  return shoot(weapon,powered);
 }
 static int hit(boolean freeze,int angel,boolean nuclear,boolean shield,int weapon,boolean powered){
  if(nuclear)return NUCLEAR_IMPACT;
  if(freeze||angel>0)return SUPPORT_IMPACT;
  if(shield)return AEGIS_BLOCK;
  return bomb(weapon,powered);
 }
 static boolean silentFallback(int event){return event==PLANE_LAND||event==SUPPORT_IMPACT;}
 private static final int[][] CUES={
  {23,87,69,88},
  {25,87,83,88},
  {111,103,112,104},
  {116,107,113,105},
  {110,100,109,99},
  {29,89,79,90},
  {0,0,0,0},
  {114,102,114,101},
  {115,106,113,105},
  {35,91,81,92},
  {33,95,75,95},
  {21,94,73,94},
  {31,87,71,88},
  {115,106,108,98},
  {116,107,113,105},
  {29,89,79,90},
  {111,103,112,104},
  {23,87,69,88},
  {21,166,73,166},
  {116,107,123,122}
 };
 static int shoot(int weapon,boolean powered){int id=lookup(weapon,powered?2:0);return id==0?19:SHOOT_BASE+id;}
 static int bomb(int weapon,boolean powered){int id=lookup(weapon,powered?3:1);return id==0?(powered?4:3):BOMB_BASE+id;}
 private static int lookup(int weapon,int slot){return weapon>=0&&weapon<CUES.length?CUES[weapon][slot]:0;}
 static boolean launch(int event){return event>SHOOT_BASE&&event<BOMB_BASE;}
 static boolean impact(int event){return event>BOMB_BASE&&event<EVENT_LIMIT;}
 static boolean weapon(int event){return launch(event)||impact(event);}
 static int resource(int event){return impact(event)?event-BOMB_BASE:event-SHOOT_BASE;}
 static int duration(int event){switch(resource(event)){
  case 21:return 1542;
  case 23:return 1787;
  case 25:return 2074;
  case 29:return 1244;
  case 31:return 1518;
  case 33:return 1761;
  case 35:return 1656;
  case 69:return 1290;
  case 71:return 1134;
  case 73:return 1954;
  case 75:return 1787;
  case 79:return 1160;
  case 81:return 1353;
  case 83:return 1222;
  case 87:return 1996;
  case 88:return 2570;
  case 89:return 873;
  case 90:return 1421;
  case 91:return 1091;
  case 92:return 1238;
  case 93:return 2110;
  case 94:return 1725;
  case 95:return 1343;
  case 96:return 1737;
  case 98:return 2973;
  case 99:return 1154;
  case 100:return 1520;
  case 101:return 1197;
  case 102:return 2033;
  case 103:return 709;
  case 104:return 612;
  case 105:return 1144;
  case 106:return 709;
  case 107:return 998;
  case 108:return 831;
  case 109:return 1104;
  case 110:return 1062;
  case 111:return 580;
  case 112:return 580;
  case 113:return 1104;
  case 114:return 998;
  case 115:return 455;
  case 116:return 1062;
  case 122:return 1032;
  case 123:return 1349;
  case 166:return 985;
  default:return 300;
 }}
}

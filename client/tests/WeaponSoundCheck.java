public final class WeaponSoundCheck {
 public static void main(String[] args){
  int[][] expected={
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
  for(int i=0;i<expected.length;i++){
   int[] row=expected[i];
   if(row[0]==0)continue;
   int[] events={WeaponSound.shoot(i,false),WeaponSound.bomb(i,false),WeaponSound.shoot(i,true),WeaponSound.bomb(i,true)};
   for(int j=0;j<4;j++){if(WeaponSound.resource(events[j])!=row[j]||WeaponSound.duration(events[j])<=100||!WeaponSound.weapon(events[j])||events[j]>=WeaponSound.EVENT_LIMIT)throw new AssertionError(i+":"+j);}
  }
  if(WeaponSound.shoot(6,false)!=19||WeaponSound.bomb(6,true)!=4||WeaponSound.shoot(-1,false)!=19||WeaponSound.bomb(20,false)!=3)throw new AssertionError("fallback");
  if(WeaponSound.resource(WeaponSound.PLANE_LAUNCH)!=23||WeaponSound.resource(WeaponSound.PLANE_LAND)!=96||!WeaponSound.launch(WeaponSound.PLANE_LAUNCH)||!WeaponSound.impact(WeaponSound.PLANE_LAND)||WeaponSound.duration(WeaponSound.PLANE_LAND)<1700)throw new AssertionError("plane");
  if(WeaponSound.PROP_ACTIVATE!=39)throw new AssertionError("activation");
  if(WeaponSound.shot(false,true,0,false,0,false)!=223||WeaponSound.hit(true,0,false,false,0,false)!=493)throw new AssertionError("freeze");
  if(WeaponSound.shot(false,false,0,true,0,false)!=269||WeaponSound.hit(false,0,true,false,0,false)!=488)throw new AssertionError("atomic");
  for(int id:new int[]{10,11,12,14}){
   if(WeaponSound.shot(false,false,id,false,0,false)!=223||WeaponSound.hit(false,id,false,false,0,false)!=493)throw new AssertionError("angel "+id);
  }
  if(WeaponSound.hit(false,0,false,true,0,false)!=493||WeaponSound.hit(false,0,true,true,0,false)!=488)throw new AssertionError("shield");
  if(WeaponSound.shot(true,false,0,false,0,false)!=223||WeaponSound.hit(false,0,false,false,0,true)!=488)throw new AssertionError("regression");
  if(!WeaponSound.silentFallback(493)||!WeaponSound.silentFallback(496)||WeaponSound.silentFallback(488))throw new AssertionError("fallback");
  System.out.println("PASS WeaponSoundCheck: 76 mapped events + fallback + plane + special props");
 }
}

import java.io.*;
/** Battle-only pet state. Never imports values from a client request or persists them in the pet bag. */
final class PetRuntimeState {
 int shield,shieldLeft,shieldCooldown,doomLeft,eggLeft,nirvanaCooldown;
 int foxMarks,foxLeft,foxOwner=-1,foxDamagePercent;
 int fireStacks,fireLeft,fury,rebounds,mpGained,uses;
 int stance,stanceLeft,hibernateLeft,hibernateHeal,phaseLeft,stealthMp;
 int shareOwner=-1,sharePercent,shareLeft,shareHealPercent,shareHealFlat;
 int blindLeft,healingReduction,healingLeft,damagePenalty,damagePenaltyLeft;
 int extraTurnPending,groundlessLeft,bonusShots,burnOwner=-1,burnPercent,burnBase,burnLeft;
 int dodgeFirstTurn=-1,fireShot=-1,zoneShot=-1,spellCounter;
 int castSkill,nextEnergy;
 final int[] pendingRaw=new int[Battle.MAX_UNITS],pendingTrue=new int[Battle.MAX_UNITS];
 boolean doomUsed,keepAliveUsed;
 final int[] zonesX=new int[3],zonesY=new int[3],zonesLeft=new int[3],zonesType=new int[3],zonesPower=new int[3];
 void write(DataOutputStream out)throws IOException{
  int[] a={shield,shieldLeft,shieldCooldown,doomLeft,eggLeft,nirvanaCooldown,foxMarks,foxLeft,foxOwner,foxDamagePercent,fireStacks,fireLeft,fury,rebounds,mpGained,uses,stance,stanceLeft,hibernateLeft,hibernateHeal,phaseLeft,stealthMp,shareOwner,sharePercent,shareLeft,shareHealPercent,shareHealFlat,blindLeft,healingReduction,healingLeft,damagePenalty,damagePenaltyLeft,extraTurnPending,groundlessLeft,bonusShots,burnOwner,burnPercent,burnBase,burnLeft,dodgeFirstTurn,fireShot,zoneShot,spellCounter};
  for(int i=0;i<a.length;i++)out.writeInt(a[i]);out.writeBoolean(doomUsed);out.writeBoolean(keepAliveUsed);out.writeInt(castSkill);out.writeInt(nextEnergy);for(int i=0;i<pendingRaw.length;i++){out.writeInt(pendingRaw[i]);out.writeInt(pendingTrue[i]);}
  for(int i=0;i<3;i++){out.writeInt(zonesX[i]);out.writeInt(zonesY[i]);out.writeInt(zonesLeft[i]);out.writeInt(zonesType[i]);out.writeInt(zonesPower[i]);}
 }
 void read(DataInputStream in)throws IOException{
  int[] a=new int[43];for(int i=0;i<a.length;i++){a[i]=in.readInt();if(a[i]<-1000000||a[i]>1000000)throw new IOException("Pet transient state");}
  int n=0;shield=a[n++];shieldLeft=a[n++];shieldCooldown=a[n++];doomLeft=a[n++];eggLeft=a[n++];nirvanaCooldown=a[n++];foxMarks=a[n++];foxLeft=a[n++];foxOwner=a[n++];foxDamagePercent=a[n++];fireStacks=a[n++];fireLeft=a[n++];fury=a[n++];rebounds=a[n++];mpGained=a[n++];uses=a[n++];stance=a[n++];stanceLeft=a[n++];hibernateLeft=a[n++];hibernateHeal=a[n++];phaseLeft=a[n++];stealthMp=a[n++];shareOwner=a[n++];sharePercent=a[n++];shareLeft=a[n++];shareHealPercent=a[n++];shareHealFlat=a[n++];blindLeft=a[n++];healingReduction=a[n++];healingLeft=a[n++];damagePenalty=a[n++];damagePenaltyLeft=a[n++];extraTurnPending=a[n++];groundlessLeft=a[n++];bonusShots=a[n++];burnOwner=a[n++];burnPercent=a[n++];burnBase=a[n++];burnLeft=a[n++];dodgeFirstTurn=a[n++];fireShot=a[n++];zoneShot=a[n++];spellCounter=a[n++];
  doomUsed=in.readBoolean();keepAliveUsed=in.readBoolean();castSkill=in.readInt();nextEnergy=in.readInt();if(nextEnergy<0||nextEnergy>300)throw new IOException("Pet extra energy");if(castSkill<0||castSkill>1303)throw new IOException("Pet cast skill");for(int i=0;i<pendingRaw.length;i++){pendingRaw[i]=in.readInt();pendingTrue[i]=in.readInt();if(pendingRaw[i]<0||pendingRaw[i]>1000000||pendingTrue[i]<0||pendingTrue[i]>1000000)throw new IOException("Pet pending damage");}
  for(int i=0;i<3;i++){zonesX[i]=in.readInt();zonesY[i]=in.readInt();zonesLeft[i]=in.readInt();zonesType[i]=in.readInt();zonesPower[i]=in.readInt();if(zonesLeft[i]<0||zonesLeft[i]>32767)throw new IOException("Pet zone timer");}
  if(foxMarks<0||foxMarks>5||shield<0||shield>30000||shieldLeft<0||sharePercent<0||sharePercent>100||healingReduction<0||healingReduction>100)throw new IOException("Pet transient range");
 }
}

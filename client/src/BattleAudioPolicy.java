/** Short-lived, event-driven SFX; never replay old combat sounds after a stall. */
final class BattleAudioPolicy {
 static int priority(int e){
  if(UiSound.original(e))return 5;
  if(e>=170&&e<=173||e>=600&&e<700)return 7; // explicit Pet sound preview
  if(e==40)return 12;
  if(WeaponSound.impact(e)||e==3||e==4)return 11;
  if(WeaponSound.launch(e))return 10;
  if(e==39||e==21||e==23||e==47||e==67)return 9;
  if(e==48)return 8;
  if(e==8||e==14)return 5;
  if(e==19||e==42||e==63||e==64||e==158)return 7;
  if(e==16||e==38)return 6;
  if(e==150)return 5;
  if(e==20||e==44)return 3;
  if(e==78)return 2;
  return 1;
 }
 static int maxAge(int e){
  if(UiSound.original(e))return 300;
  if(WeaponSound.impact(e)||e==3||e==4)return 450;
  if(WeaponSound.launch(e))return 350;
  if(e==44||e==6||e==20)return 200;
  if(e==39||e==67||e==16||e==38||e==42||e==78)return 450;
  if(e==40||e==63||e==64)return 600;
  if(e==8||e==14||e==47||e==48)return 300;
  if(e==150||e==158)return 450;
  return 600;
 }
 static boolean expired(int e,long age){return age>=maxAge(e);}
 static boolean supersedes(int incoming,int queued){
  if(!WeaponSound.weapon(incoming)&&incoming!=3&&incoming!=4)return false;
  // An impact must not wait for a shot that hasn't started yet. The old launch
  // is no longer true of the picture on screen. Keep other real impacts.
  if((WeaponSound.impact(incoming)||incoming==3||incoming==4)&&WeaponSound.launch(queued))return true;
  return queued==6||queued==20||queued==44||queued==19;
 }
 static boolean presentation(int e){return UiSound.original(e)||e==8||e==14||e==47||e==48||e==150||e==158;}
 static boolean interruptPresentation(int incoming,int playing,long age){
  // Never interrupt the onset of a join, notification or result melody.
  if(incoming==150&&playing==158)return age>=120;
  if(playing==63||playing==64)return incoming==48||incoming==8&&age>=250;
  return presentation(incoming)&&presentation(playing)&&age>=80;
 }
 static boolean duplicate(int e,long age){return WeaponSound.impact(e)&&age<65||presentation(e)&&age<80;}
}

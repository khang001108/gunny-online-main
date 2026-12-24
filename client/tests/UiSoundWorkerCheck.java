/** Verify actual worker resource routing without requiring a physical audio device. */
public final class UiSoundWorkerCheck {
 public static void main(String[] args)throws Exception {
  ParallelAudioWorkerCheck.Fake audio=new ParallelAudioWorkerCheck.Fake();
  try{
   audio.effect(UiSound.PANEL);ParallelAudioWorkerCheck.waitFor(audio,1);
   if(!audio.starts.get(0).equals("/ui-sfx-003.dat"))throw new AssertionError(audio.starts);
   audio.sceneChanged();audio.effect(UiSound.HOUSE);ParallelAudioWorkerCheck.waitFor(audio,2);
   if(!audio.starts.get(1).equals("/ui-sfx-047.dat"))throw new AssertionError(audio.starts);
   audio.effect(UiSound.COUNTDOWN);ParallelAudioWorkerCheck.waitFor(audio,3);
   if(!audio.starts.get(2).equals("/ui-sfx-014.dat"))throw new AssertionError(audio.starts);
   if(WeaponSound.weapon(UiSound.PANEL)||WeaponSound.weapon(UiSound.HOUSE)||WeaponSound.weapon(UiSound.COUNTDOWN))throw new AssertionError("UI IDs collide with shots");
  }finally{audio.shutdown();}
  System.out.println("PASS UiSoundWorkerCheck: exact Sound003/047/014 resources; no weapon-ID collision");
 }
}

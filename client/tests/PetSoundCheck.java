import java.io.InputStream;
public final class PetSoundCheck {
 public static void main(String[] args)throws Exception{
  int checked=0;
  for(int species=0;species<27;species++)for(int level:new int[]{1,40,50,60})for(int skill:new int[]{1,181,1263}){
   int cue=PetFullSounds.event(species,level,skill);
   if(cue<=0||cue>=WeaponSound.EVENT_LIMIT)throw new AssertionError("Silent pet cue "+species);
   int source=PetFullSounds.source(cue);int id=WeaponSound.weapon(source)?WeaponSound.resource(source):source;
   String name=(WeaponSound.weapon(source)?"/wfx-":"/sfx-")+(id<10?"00":id<100?"0":"")+id+".dat";
   InputStream in=PetSoundCheck.class.getResourceAsStream(name);
   if(in==null)throw new AssertionError("Missing original sample "+name);
   if(in.read()!='R'||in.read()!='I'||in.read()!='F'||in.read()!='F')throw new AssertionError("Not WAV "+name);
   in.close();checked++;
  }
  java.util.HashSet<Integer> own=new java.util.HashSet<>(),samples=new java.util.HashSet<>();
  for(int species=4;species<27;species++){
   int cue=PetFullSounds.event(species,1);
   if(cue<=0||BattleAudioPolicy.priority(cue)!=BattleAudioPolicy.priority(170))throw new AssertionError("Pet cue dropped by priority "+species);
   if(species!=18&&species!=19&&species!=21&&species!=22){
    if(!own.add(cue)||!samples.add(PetFullSounds.source(cue)))throw new AssertionError("Shared generic attack cue "+species);
    for(int level:new int[]{40,50,60})if(PetFullSounds.event(species,level)!=cue)throw new AssertionError("Voice changed on evolution "+species);
   }
  }
  for(int i=0;i<4;i++)if(PetFullSounds.event(i,1)!=170+i)throw new AssertionError("Classic voice changed");
  if(own.size()!=19)throw new AssertionError("Missing assigned family");
  System.out.println("PASS PetSoundCheck: "+checked+" original WAV cues");
 }
}

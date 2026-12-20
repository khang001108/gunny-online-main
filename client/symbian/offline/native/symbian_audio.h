#ifndef GUNNY_SYMBIAN_AUDIO_H
#define GUNNY_SYMBIAN_AUDIO_H
// UTF-16 paths match the existing native bridge; no QString crosses this API.
int gunnyMusicOpen(const unsigned short* path,int length,int volume,bool loop);
void gunnyMusicVolume(int volume);void gunnyMusicClose();
bool gunnyMusicReady();bool gunnyMusicPlaying();int gunnyMusicError();
int gunnyEffectOpen(const unsigned short* path,int length,int volume);
void gunnyEffectsClose();void gunnyEffectsVolume(int volume);int gunnyEffectsError();
#endif

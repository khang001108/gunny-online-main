# Native SISX audio and E6 graphics

## Changes

- Pure SISX MapSound now sends original sfx/wfx PCM resources from Indexed PAK to two bounded native MMF sample players, alongside map music. Java JAR MapSound is unchanged.
- MMF paths normalize separators. Audio extraction now uses `profile/audio-cache/...` instead of a parent-directory path containing `..`, which is unsuitable for the Symbian file server.
- WAV effect and MP3 music caches are separate and bounded; file integrity still uses the PAK SHA1 index. Scene changes cancel pending/active effects. Volume controls apply independently.
- Audio diagnostics report MMF music/effect error codes instead of only the song name.
- E6 shaders explicitly match varying precision across stages. Physical GLES uses streamed VBO vertex storage; EKA2L1 retains its client-array bridge path. Geometry, textures and game rules are unchanged.

## Validation

The ARM service probe opens a generated PCM WAV through a forward-slash path, decodes an original map MP3, and opens the original sfx-016 PCM effect independently while music is active. The probe is muted intentionally. It also covers timers, keyboard constants, filesystem and TCP on a disposable emulator copy. Passing this test proves codec/path/callback operation, not audible output on a physical phone.

Build logs and test evidence are under `client/build/native-audio-*` and `client/build/native-e6-graphics-check.log`. Physical E6 broken-image and audible-output confirmation remain necessary; emulator FPS is not a phone performance measurement.

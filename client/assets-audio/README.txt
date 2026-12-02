Audio pack for both E6 and E72

Map assignments: client/config/Map-Audio.json (stable game map IDs).
Menu = original 062; lobby/rooms = original 065; win/lose = 063/064.
Ben Thanh deliberately uses 1061, like Vuon linh thu. Both U tich maps share 1030.

All 47 songs are MP3 CBR 24 kbps, mono, 22050 Hz, without metadata/artwork.
Full songs are retained. manifest.json records source and output hashes.
Normal Build.bat / client/build.py validates and packages these files directly;
it needs no original FLVs or ffmpeg and never recompresses an existing MP3.

To change audio, edit Map-Audio.json, then regenerate ONCE from original FLVs:
python -B client/tools/prepare_audio.py --source D:/gunny/Resource/sound --ffmpeg <ffmpeg.exe>
Optional --hall <065.flv> and --menu <062.flv> override those original sources.
Rebuild after regeneration; MapAudio.java and manifest.json must match the pack.

Runtime: one background worker reads only the current scene's compressed song,
closes the archive stream, realizes/prefetches the player during battle loading,
and keeps one decoder/buffer. Scene changes and mute close the old player.
No map music files are fetched from the network. Online readiness stays below
100% until local graphics and audio are ready. Audio failure/timeouts (4 seconds)
allow silent play and cancel late playback. Suspend cancels; exit stops the worker.

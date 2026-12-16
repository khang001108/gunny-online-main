# Gunny 7.9.23 - Parallel SFX + N8 visuals

Incremental overlay, after the previous full audio synchronization and SISX MapSound compatibility fixes. Extract at repository root; rebuild. No server changes in this patch. Keep the previous dead-shooter fix (Battle.java in client and backend).

- Java MMAPI: up to 3 independent effect voices plus music if supported by the device. Independent charge stop, scene cleanup, volume updates, decoder-budget fallback. A stale unstarted launch is discarded when its impact arrives; already playing voices can overlap. If all voices are busy, priority/age decides which effect can play. On a single decoder firmware, retain the existing single-channel behavior.
- Equipped wings remain visible with weapon VFX disabled, including the POW-cut-in edge case; preloaded static wing fallback if an animated atlas does not fit.
- 640x360: animated loading/matchmaking wing and VIP preview using existing room art, static component fallback; lower the online 1v1 waiting-room level badge by 8 logical pixels. Offline position aligned with the online badge.
- No changes to native audio implementation, previous SISX compatibility fix must remain installed.

Validation: desktop MMAPI mock ParallelAudioWorkerCheck, CombatAudioWorkerCheck, PresentationAudioWorkerCheck, BattleAudioPolicyCheck, MapSoundCheck, WeaponSoundCheck all pass. Four edited Java files parsed by javac parser. No actual JAR/SISX build or Nokia/KE emulator test in this environment.

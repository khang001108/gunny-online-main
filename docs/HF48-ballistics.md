# Gunny Java 7.9.22 HF48 – PC-inspired ballistics

Base: gunny-online-main-main(20261129-100018).zip + V1–V15 patches. Apply to the repository already updated to V15. Patch contains only ballistics, tutorial hint, build/epoch changes and tests/docs; no art, map, items, balance or SQL changes.

## Installation
1. Back up/commit the current repo. Extract the patch at the repo root.
2. Close KEmulator and run client/Build.bat. Build both 7922 installers; do not delete old JARs beforehand because the builder reuses assets. Check the generated SHA256 manifest.
3. Test Offline, then commit/push the entire update and deploy backend and new JAR/JAD together. Existing 7.9.22 HF47 Online clients must update: HF48 changes the prediction rules. Same display version and download filenames; use a fresh download and reinstall if cached.
4. No SQL migration. Do not revert only one side of Battle.java or GameRelease.java.

## Calibration
References (empirical community tables published by VNG, not the original physics source):
- https://gunnypc.vnggames.com/tin-tuc/cong-dong/cong-thuc-ban-goc-thap.html
- https://gunnypc.vnggames.com/tin-tuc/cong-dong/hoan-thanh-bai-tap-65-do-sieu-cao-va-cao-thap.html

1 distance unit = 32 logical pixels; 320 logical pixels = 1 screen on E72/E6 (E6 draws at 2x). Map width is 600 logic px, so 20 units (640 px) is a theoretical test, not an available distance on every map. Power is integer 0–100. Angle 30 no wind is fitted to VNG's published table; super-high uses 80/95 as the primary anchor and 81/100 as the secondary anchor. HF48-force-table.csv is calculated from the actual Java flight integration for Lu gach (weapon 3), launch and landing at the same height, no wind, no obstacles. Empty cells mean no power within 16 px of that range. In-game muzzle offsets, slope, terrain, hitbox and different elevations change the required aim. Super-high data is approximate, not a guarantee that every PC table works perfectly. Formula for low angles and wind is not forced: wind acts as horizontal acceleration; no artificial angle-dependent correction.

- Keeps existing per-weapon gravity, normalizes launch speed for ordinary player/bot weapons, replaces player projectile wind with deterministic fractional acceleration; leaves plane flight, freeze shots and NPC projectile launch physics as before.
- Widens Lu gach, VIP Thuong Co and Sam set max aim to 90 (Phi tieu already supported 90); preserves other weapon limits. Reduces normal triple spread from +/-7 to +/-2 degrees; no damage/radius changes. No changes to frame cadence or TCP payloads.
- AI coarse samples share the calibrated acceleration, search smaller powers and refine angle/power locally. Tutorial hints use actual flight steps. Bot may still miss in complex terrain.
- HF48 epoch is intentionally incompatible with HF47 for Online prediction.

## Verification
Backend compiled with javac --release 17. Both Battle.java variants tested against the same desktop Java harness (client core with shared dependencies, NOT a full MIDP build). 2,867 assertions per variant; same outputs: max error 9 logical px for rounded 30-degree reference powers, max 41 px for the 95-power super-high series (5–20 units), max 8 px for wind-corrected 80-degree benchmark (wind -3.0..3.0); 350/350 flat-ground AI trajectories within splash-distance criterion. 469,130 existing projectile visual regression checks and 41 TCP gate checks passed. Full Java ME build and physical phone FPS, real maps and complete dungeon/PvP sessions have not been tested. The expanded search and changed flight times can affect performance and match feel; validate on E72 before publishing widely.

Run backend tests from repo root (JDK17+):
  javac --release 17 -encoding UTF-8 -d build-test backend/src/*.java backend/tests/*.java
  java -cp build-test BallisticsHF48Check
  java -cp build-test ProjectileSpinHF46Check
  java -cp build-test HF43GateCheck

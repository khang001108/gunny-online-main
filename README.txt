Gunny Java 7.9.22 HF71 - Bag / friend profile layout
Extract these files into the repo root. Run Apply-Layout-Fix.bat, then client/Build.bat.
Only edits client/src/BagScreen.java and client/src/OnlineSocial.java. Backups are saved in backup-layout-*.
Bag and friend worn slots: y=43,70,97,124; wing y=151. Stats: 99x36, y=156; text y=158,169,180.
Shop unchanged. Friend profile retains its original seven equipment slots plus wing; no new face slot or protocol changes. Cache, PvP, dungeon, backend unchanged.
Requires the previously fixed BagScreen using box(41) and box(42). If source differs, script stops before writing files.

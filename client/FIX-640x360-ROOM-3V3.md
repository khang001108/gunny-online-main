Java 640x360 — Team room V6
Based on Room V3 + Popup V4 + RightPanel V5. Install after V5.
- Six same-sized original team cards, with red/blue team switching.
- Reuse V5 panel, map, popup and original toolbar; no bottom props tray.
- Team card input mapped to existing seat IDs; keyboard focus uses new coordinates.
- Cached art and portraits; no per-frame resize.
- Other profiles and 2-player renderer left in place.
Validation: javac against the available compatibility classes; geometry mapping checks. Not tested in KEmulator or on a physical phone.
Run client\Build-640x360.bat; public/downloads/640x360.zip.

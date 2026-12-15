# Java 640x360 — Shop exchange / NPC dialogue

Apply over Shop Layout V3 and the Public Release overlay. This patch replaces only ExchangePanel.java, GuideDialog.java and Native360Layout.java; the latter is based on Shop Layout V3, not the old repository copy. Other display profiles retain their legacy drawing and hitboxes.

- Exchange title and conversion rate use a common baseline in the brown header. Amount and exchange action are on one row; quick buttons are fully inside the panel. The displayed rectangles explicitly map to the original hitboxes.
- NPC guide: draw the portrait, title, body, tail and continue text in one direct coordinate space, with the NPC role inside the bubble. Preview controls and pointer coordinates use the matching 360 layout. The training bubble also uses consistent direct coordinates.
- Build with client\Build-640x360.bat. Output remains public/downloads/640x360.zip.

Validation: three changed Java classes compiled against existing project/MIDP compatibility classes. Geometry check passed. No KEmulator visual run or actual MIDP packaging was performed here.

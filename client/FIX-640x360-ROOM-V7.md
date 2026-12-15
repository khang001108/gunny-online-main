V7: Restore V6 room classes after the stale client-room-popup-grid-fix overlay.
Extract at repository root, overwrite client/src/ClassicRoom360.java, RoomLoadout.java, OnlineWaitingRoom.java.
Requires existing V3/V4/V5/V6 room patches (PhoneCanvas, ItemTooltip, TutorialTour already in user repo).
- Preserve V6 2/6-seat room, shared panel and original toolbar.
- 3v3: smaller bitmap text and cached level badges, lower slot contents.
- Popup: 6 columns x 2 rows, 12 per page; touch, swipe, keyboard and page indexing updated.
Validation: compiled 3 replacement classes plus V3 ItemTooltip/TutorialTour and V4 PhoneCanvas against existing Java compatibility classes. Team and popup grid geometry tests pass. Not tested on KEmulator or actual MIDP toolchain.
Build: client\Build-640x360.bat

# Room 640x360 V4
Base: Gunny-640x360-Room-Layout-V3-overlay.zip. Extract into the repository root; overwrite the three client/src files. If the earlier popup ZIP was extracted at the root, its stray RoomLoadout.java can be removed (not client/src/RoomLoadout.java).
- Remove bottom item tray in the 2-seat 640x360 room (Offline and Online).
- Restore original kit-toolbar image and original tool sprites; retain current seat layout and map.
- Tap equipped group to open an asset-backed popup. Choose a lower item then tap one of the three upper slots to replace/fill. With no pending item, tap an upper slot to remove it. X closes, discarding pending choice. Page arrows or horizontal swipe in lower row.
- Existing stock rules, duplicate rejection, offline storage and online loadout request remain unchanged. No server change.
- Other room types and resolutions retain their previous code paths.
Build: client\Build-640x360.bat. Official output public/downloads/640x360.zip.
Validation: three Java sources compiled against existing compatibility classes, 230404 coordinate checks passed. Not run in KEmulator; no actual Windows JAR build here.

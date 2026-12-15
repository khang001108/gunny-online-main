# Room V3 – Java 640×360

Only the classic two-seat Offline/Online room uses the new direct-coordinate layout. Other room variants retain the previous implementation. E72/E6 retain their previous layout. No backend/build script changes.

- Both occupied/waiting/closed seat arts are cached at 98×88 logical units, aligned at Y=30.
- One full-width six-item tray below the two seats, separate bottom toolbar. Swipe left/right to change pages; tap the small arrows as an alternative. Tap an item once to select, again to equip. Left/right keyboard selection and up/down paging are retained.
- Right column contains equipped items, map and invite/start/ready actions; obsolete repeated shelves are not rendered.
- Draw and touch mapping are synchronized; tutorial marker, speech text and room item tooltip use the real 180-unit display height. The tutorial continues to enforce its guided steps.
- Source PhoneCanvas preserves the previous explosion-settings patch. Merge rather than overwrite if it was separately customized after that patch.

Build: client\Build-640x360.bat (existing public/downloads output).

Validation: six changed Java files compiled against the local compatibility classes, 57,606 geometry/hit-test assertions passed. No actual KEmulator visual run, no device/JAR release build and no end-to-end gesture test on a real client.

# Lossless pet packing and battle skill controls

The normal JAR build now calls client/tools/pet_lossless_pack.py before compilation. It reads retained PetMovie indexes and both original atlas densities. Exact RGBA tiles are shared across all actions of each movie, including repeated stand fallback timelines. Frames with identical density-1 art but different density-2 pixels are NOT merged. For every reachable action, timeline entry counts, duration tables, dimensions and anchors stay unchanged. A later reachability pass omits unused action payloads (safe idle fallback) and four unused full exports whose classic base forms already use petani-*; original source files remain available. Shelves are packed by height. Output uses petpacked-petNNN pages plus a deduplicated binary frame index. The old source PNGs/indexes stay in the repository, but old petfull-petNNN action atlases are excluded from the new installers. Cached results are reused on later builds; the first build takes longer.

PetPackedData lazily reads frame indexes with a six-movie cache. PetFullAnimation shares atlas pages across actions, counts each warmed page once, respects its existing RAM budget, and prioritises attack/opening pages. The native crop registration uses every action sharing a packed page. SISX gets the same packed assets through its existing JAR-to-Indexed-PAK build path. No reachable animation frame dropping, palette reduction or resampling is introduced.

The old battle pet/paw button and its touch region are removed. Equipped ACTIVE skill icons use square source icons inside the original item slots, immediately left of the three equipped battle items. Disabled skills are grayscale; cooldown and MP are shown. Touch activates the actual equipped slot through existing authority (TCP command 9 Online); QWERTY uses K then 1–4. Passive skills are excluded from clickable slots. Passive attack handling remains once after the owner's shot, with animation completing before delayed damage and turn advance. Ice shots now participate in this same passive hook on both client and backend. Stat/defensive passives retain their source event conditions; they are not turned into arbitrary automatic active casts.

Pets are placed next to their owner during preparation, before the first tick. They follow independently and recover to the owner's vicinity after teleport/falls instead of remaining offscreen or on the wrong distant terrain layer. Free practice now binds the selected local pet after initializing the actor, once. Source hunger/summon/death/invisibility rules remain in effect.

Validation without building release installers:
- Lossless synthetic test checks both densities, repeated frames/offsets, timeline length, and the case where only density 2 differs.
- Actual source pet001: 829 entries -> 537 unique tiles, 51 -> 28 atlas pages. PNG+index size decreases 17.3% for density 1 and 19.2% for density 2. This is ONE movie, not a measured total for all 65 movies.
- PetPackedCheck: 3316 size/anchor comparisons and index release/reload passed.
- FullPetBattleCheck: 216 checks passed for client and backend classes.
- PetTurnSequenceCheck: ordinary/ice shot, animation hold, exactly-once automatic damage and no attack on pass passed for client/backend.
- PetBattleHudCheck: 409/1609/1609 checks for E72/E6/640x360, including active/passive separation, actual pointer/keyboard activation, grayscale icons, source pet visibility before first tick, packed rendering and preload budget.

No JAR/SISX release was built or deployed for this change. Build/retest on the phone is still required. Online needs the updated backend build too; there is no SQL schema or protocol change.

## Impact point and additional trimming

Source reference: `D:/gunny/Gunny-main-4.1/Gunny-main/Source Flash/src/game/actions/pet/PetBeatAction.as` sets the pet movie position to `_pt`, centres the camera there, and updates target HP after the animation callback. `game/view/GameView.as` obtains targetPoint from the bomb target.

PetCombat now records the owner's resolved projectile endpoint. Automatic pet attacks select a living enemy in that impact area; misses/out-of-world projectiles do not auto-hit an unrelated distant enemy. The automatic attack movie runs at that endpoint with phase-tick timing, returns to the owner's independent idle position afterward, and the automatic camera follows the endpoint unless the player is using manual camera. Targeted damaging skill FX use victim positions; support effects remain at the recipient/owner.

The authoritative endpoint is carried by a visual-only zero-radius blast marker using existing snapshot coordinates and petSkill fields. It causes no crater, hit serial or damage itself. New clients skip its ordinary explosion/sound rendering. The marker is refreshed during the pet phase and does not require adding fields to PetWire or changing SQL. Update client and backend together for Online. Old clients can still parse snapshots but do not implement the new presentation.

The packing whitelist checks both the retained source catalog and compiled skill action names, keeping all explicit skill actions plus stand/walk/attack. Four classic base-form full exports (pet001, pet007, pet013, pet019) are omitted only while PetAnimation retains its classic routing; if that routing changes, the filter conservatively keeps all movies. Global complete-page duplicate scan found no byte-identical pages in the already-packed E6/E72 archives. Source frames/assets are not deleted.

Tests: backend FullPetBattleCheck 216 passed; PetTurnSequenceCheck covers actual Battle.impact, nearest-to-owner decoy vs actual impact victim, miss/no remote damage, animation delay, and PetWire endpoint round-trip. Client PetBattleHudCheck 414/1614/1614 passed with source textures at E72/E6/640x360, including endpoint drawing, no duplicate at owner, camera and idle return. PetPackedCheck verifies retained frame sizes/anchors and omitted-action fallback; Python tests cover exact pixels at both densities, reachability of every source skill, and every extended pet form. No release installer was built and no real-phone test was performed.

Active Online beat anchors are excluded from ordinary 24-tick explosion ageing and are cleared on phase completion. Real pet projectile effects use their source lifetime online, matching Offline. Laboratory side-switch waits for the pet phase as well as the player projectile.

Map spawns (7.9.22, epoch 73)

All 45 maps keep their existing 600×330 logical world, artwork and destruction
rules. Image alpha and logical collision were checked at both handset scales
against server terrain; all agree. The old spawn picker only checked one head
pixel and discarded the selected floor by querying the topmost floor again.

`client/tools/map_spawn_assets.py` bakes `spawn0.dat` through `spawn44.dat` from
the current collision masks into both handset asset sets and backend assets.
Re-run it after changing map geometry. Each GSP1 file contains a count and packed
32-bit x/y/cavity records. All 45 tables total about 17 KB per handset; only the
current map table is kept in the client.

Each candidate has support under both boots and room for the body, head and hair
above it. Cavities are real lower floors under overhangs, not holes cut into the
image. Parties are planned together to retain separated positions on narrow
banks, with a one-in-three preference per actor for a cavity when available.
The selected y coordinate is preserved for solo, teams, room-side swaps and
god-mode respawns. Live terrain is checked again to exclude floors destroyed by
craters. Planning runs during loading, never in drawing.

Server containers explicitly include spawn tables. Epoch 73 rejects older
clients to keep offline rules, server positions and playback physics aligned.
No SQL changes are needed. Checks: `MapSpawnsCheck`, `SelectedPcMapsCheck`,
`BattlePropsCheck`, `UiBattlePropsCheck`, and the existing burst checks.

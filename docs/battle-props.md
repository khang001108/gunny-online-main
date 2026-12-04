Battle props and counted thrown angels (7.9.22, epoch 79)

Three Z/X/C loadout slots remain unchanged. Buy counted battle items in Shop ->
Dao cu; they appear with stack quantities in Bag -> Equipment and can then be
selected in the room. Empty stacks show zero and a missing-item popup. Buying
requires leaving the room; no purchase during combat.

| ID | Angel | Price | On projectile collision |
|---|---|---|---|
| 10 | Holy (Thanh) | 50 | Heal up to 3,000 now and another 3,000 on the recipient's next own turn. |
| 11 | Purity (Khiet) | 50 | Absorb 1,000 damage, persistent until depleted. |
| 12 | Slay (Sat) | 50 | +1,000 base damage during the recipient's next own turn; expires at that turn's end. |
| 14 | Resurrection | 100 | Revive a fallen teammate with 75% max HP at a safe position. |

Selection replaces the held item and allows aiming 0-90 degrees. It costs 150
energy and uses the slot once for that match, but does not instantly apply a
benefit or consume stock. Firing consumes one item even on a miss. Passing without
firing retains stock. Angels cannot combine with other buffs in that turn, in
either order; conflicting icons turn gray. Heal/armor/damage angels can hit any
living player; resurrection affects fallen teammates only. No terrain damage.

Active effects show an icon and remaining turns or shield amount in the player's
used-effects strip. Duration follows the recipient's turns. New matches clear
effects without changing equipment stats.

Online purchase/debit uses gunny_angels in supabase/GUNNY-ALL.sql. Wallet, stack
and receipt update atomically under a profile row lock. Retries never charge
twice, and only service_role can execute the RPC. Debit occurs at authoritative
fire, not selection. Offline uses a separate RMS record with wallet recovery
information; authenticated and offline inventories never mix.

Native PC bullet64/blastOutMovie64 and cure frames are packed for both scales by
client/tools/angel_assets.py and battle_prop_assets.py. Tint variants distinguish
the angels. UP Armor (723), UP Power (707), Aegis hit (791) and Guard use
original PC art; the former green/purple code-drawn auras have been removed. Assets prepare during loading, reuse in paint, release
on exit.

Epoch 79 carries inventory, held/projectile/impact types, heal turns, shield pool
and pending/active Slay state in the shared snapshot. Update server and clients
and rerun the single GUNNY-ALL.sql. Existing account data is retained.

Checks: AngelRulesCheck, AngelSqlCheck.mjs, AngelEconomyWireCheck,
UiAngelInventoryCheck, BattlePropsCheck, BattlePropsWireCheck, SingleSqlCheck.mjs,
CatalogSqlCheck.mjs and the burst/Tribal wire regressions.

Additional counted shop items: Pierce (7) 50; Wind reversal (8) 50; Nuclear (9) 100; Shield (13) 50. Shield grants +1,000 defense for the current and next own turn (2 -> 1 -> 0). Stock indices 0-3 retain the existing angel inventory; indices 4-7 append these items. Offline RMS v1 four-slot records and populated database arrays migrate without resetting wallet or stock.

All materials, charms and battle-item purchases accept typed quantities 1-1000 before review. The cart displays quantity and multiplied total. Server purchase receipts bind type and quantity; altered retries, insufficient funds and overflow reject atomically. The single SQL installer drops the old four-argument RPC signature and retains one five-argument definition with quantity defaulting to one.

Nuclear is exclusive in both directions with every other turn buff, including POW, triple rays, extra volleys and damage boosts. It spends stock at firing and emits one unboosted volley. Pierce, Wind and Shield spend one stock on successful activation. Replay carries the already-debited flag and never spends a second item. Resurrection uses the user-supplied pink icon stored in source-assets/battle-props/revive-icon-source.png.


Aegis (15), stock index 8, is never sold. Only opening a dungeon gift bag
rolls a fixed independent 20% chance to grant 5-10 shields per bag; bulk opens
roll every bag individually. Reward type 19 displays the original supplied
gold shield icon. Wallets, eight existing stock entries, old receipts and
VIP/level chests are preserved. SQL arrays migrate 4/8 -> 9; offline RMS v1/v2
migrates to v3. Offline gift grants include a write-ahead stock recovery record.

Using Aegis consumes one stock and grants three incoming-projectile blocks.
Each damaging projectile/explosion hit or frozen bullet consumes one charge;
misses, movement, player turns and angel healing/buff projectiles do not.
After three blocked rays, remaining rays in that same attack still deal damage.
Charges, hit animation and Guard flag are in snapshot trailer v5. Native
animations preload from actor kits during battle loading and release on exit.
Purity keeps its 1,000 absorption pool and Slay keeps its next-recipient-turn
boost; their original UP animations and per-recipient HUD counters are shown.


The protection shield now triggers native Guard whenever a damaging hit is
received while its armor bonus is active. guardTicks (0-30) is serialized in
trailer v5 and visual timing does not consume armor or Aegis charges.

Cheat menu entry 8 grants at least 999 of every counted combat prop, including
Aegis, while preserving larger existing stacks. Offline uses the normal counted
item record. Online action 11 goes through the existing test-account permission
check in both server and SQL, and returns updated stock in the same response.

Mia NPC -> Luyen tap tu do opens an isolated local practice room, available
from both offline and logged-in lobbies. All 45 maps, both weapons and three
initial prop slots are selectable. D opens all battle props; F changes weapon;
H swaps firing/defending roles (queued until an in-flight volley finishes).
Only the selected shooter receives input; no AI fires on either side. The
shooter repeats turns after each completed attack, all supplies/stamina/rage
refill, and dead actors respawn at a valid terrain position. Resurrection
selection temporarily prepares a fallen allied dummy to test its real 75% heal.
No saved loadout, wallet, inventory, XP, rewards or quest combat tracker changes
in practice. Leaving restores ordinary combat and returns to the training room.

Battle props and counted thrown angels (7.9.22, epoch 76)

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
the angels; armor/damage auras are additional drawing effects, not four separately
recovered PC animations. Assets prepare during loading, reuse in paint, release
on exit.

Epoch 76 carries inventory, held/projectile/impact types, heal turns, shield pool
and pending/active Slay state in the shared snapshot. Update server and clients
and rerun the single GUNNY-ALL.sql. Existing account data is retained.

Checks: AngelRulesCheck, AngelSqlCheck.mjs, AngelEconomyWireCheck,
UiAngelInventoryCheck, BattlePropsCheck, BattlePropsWireCheck, SingleSqlCheck.mjs,
CatalogSqlCheck.mjs and the burst/Tribal wire regressions.

Additional counted shop items: Pierce (7) 50; Wind reversal (8) 50; Nuclear (9) 100; Shield (13) 50. Stock indices 0-3 retain the existing angel inventory; indices 4-7 append these items. Offline RMS v1 four-slot records and populated database arrays migrate without resetting wallet or stock.

All materials, charms and battle-item purchases accept typed quantities 1-1000 before review. The cart displays quantity and multiplied total. Server purchase receipts bind type and quantity; altered retries, insufficient funds and overflow reject atomically. The single SQL installer drops the old four-argument RPC signature and retains one five-argument definition with quantity defaulting to one.

Nuclear is exclusive in both directions with every other turn buff, including POW, triple rays, extra volleys and damage boosts. It spends stock at firing and emits one unboosted volley. Pierce, Wind and Shield spend one stock on successful activation. Replay carries the already-debited flag and never spends a second item. Resurrection uses the user-supplied pink icon stored in source-assets/battle-props/revive-icon-source.png.

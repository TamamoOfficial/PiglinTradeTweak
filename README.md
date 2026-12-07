# Piglin Trade Tweak

**Author:** Tamamo_Official
**Minecraft:** 1.21.1 · **NeoForge:** 21.1.268

Reworks vanilla piglin bartering in three ways.

## What changes

### 1. Baby piglins stop hoarding gold
Babies no longer pick up gold ingots from the ground, so they can no longer stare at a dropped
ingot and let it vanish. The ingot simply stays where it is.

They can still be given gold by command — vanilla piglins never exposed their 8 slot inventory to
`/item`, so this mod adds it:

```
/item replace entity @e[type=piglin,limit=1] container.0 with gold_ingot 16
```

`container.0` … `container.7` map to the piglin inventory; the vanilla equipment slots
(`weapon`, `weapon.offhand`, `armor.*`) keep working as before.

### 2. Adults barter whole stacks
An adult piglin scoops up a whole stack of gold at once (up to 64, one item entity's worth) and holds
it in its off hand.

The payout is **one independent piglin bartering loot roll per ingot held**, drawn from the real
`minecraft:gameplay/piglin_bartering` loot table:

| Ingots picked up | Loot rolls |
| --- | --- |
| 1 | 1 |
| 20 | 20 |
| 64 | 64 |

The ingots are consumed and vanish — exactly like vanilla, they never enter the piglin inventory.

### 3. Piglins stand still while bartering
Vanilla piglins stroll around while admiring gold and immediately wander off again when the barter
ends. Here they stand perfectly still for the whole 6 second admire, then stay put for **2 more
seconds** before wandering attempts resume.

## Config

`config/piglintradetweak-common.toml`, applied on `/reload` or restart:

| Key | Default | Meaning |
| --- | --- | --- |
| `babies.ignoreGoldIngots` | `true` | Babies never pick up gold ingots |
| `adults.maxIngotsPerPickup` | `64` | Ingots taken from one item entity (1-64) |
| `adults.oneRollPerIngot` | `true` | One loot roll per ingot; `false` = vanilla single roll |
| `adults.admireTicks` | `119` | Admire duration in ticks (119 = 6 s) |
| `movement.standStillWhileBartering` | `true` | Freeze in place while bartering |
| `movement.wanderLockTicks` | `40` | Post-barter standstill in ticks (40 = 2 s) |


## In-game config & hot reload

Settings can be changed three ways, all of which apply **immediately** - no restart:

1. **Mod list screen** - the mod has a `Config` button (NeoForge's built-in spec UI, localized in English and
   简体中文).
2. **Command** - `/piglintweak` prints the current values, `/piglintweak adults maxIngotsPerPickup 16` changes
   and persists one, e.g. `/piglintweak babies ignoreGold false`.
3. **Editing the TOML directly** - `config/piglintradetweak-common.toml`. NeoForge's own file watcher picks the
   change up on the next save and the log prints the new values.

## Building

Requires JDK 21.

```
./gradlew build
```

The jar lands in `build/libs/piglintradetweak.jar`.

## Testing notes

Verified on a dedicated 1.21.1 / NeoForge 21.1.268 server via RCON:

- baby given 10 dropped ingots → inventory `[]`, ingots still on the ground
- `/item replace entity <baby> container.0 with gold_ingot 16` → inventory `[{count:16, id:"gold_ingot"}]`
- adult picks up 20 ingots in one go, holds `{count:20, id:"gold_ingot"}` in the off hand
- admire lasts **6.00 s**, during which position never changes
- 20 ingots → 20 loot rolls, 64 ingots → 64 rolls (verified with a single-item test loot table)
- position stays frozen **2.03 s** after the gold is consumed, then wandering resumes
- `maxIngotsPerPickup = 16` leaves the other 48 ingots on the ground
- `oneRollPerIngot = false` restores the vanilla single roll

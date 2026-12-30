# ScryHat Skill Gems

Minecraft Java 26.2 · JDK 25 · Fabric Loader 0.20.1 or NeoForge 26.2.0.95.
Install the matching loader jar on both sides, **Spell Engine 1.10.9**,
Spell Power 1.6.2 and their dependencies (Cloth Config and Player Animation Library).
Fabric also needs Fabric API. The loader ID is `scryhat_skill_gems`; item, component,
attribute, spell and packet IDs use `skill_gems`. No other ScryHat mod is required.

## Playing

Use `/skillgems` to manage three active slots, one Flex slot and sixteen gem-only
storage slots. Shift-click moves between storage and inventory. You can retrieve
items from a locked slot. The first compatible active gem wins; an active Flex
gem is used only if none match. A passive Flex gem grants its attribute instead.
Storage grants nothing. Use Spell Engine's displayed binding; there is no second
casting key or duplicate hotbar.

The mod does not inject loot. Example operator commands:

```mcfunction
give @s skill_gems:skill_gem[skill_gems:skill_id="skill_gems:fireball"]
give @s skill_gems:skill_gem[skill_gems:skill_id="skill_gems:cleave"]
give @s skill_gems:skill_gem[skill_gems:skill_id="skill_gems:power_shot"]
give @s skill_gems:skill_gem[skill_gems:skill_id="skill_gems:reservoir"]
```

| Gem | Equipment | Base Energy / cooldown | Behavior |
|---|---|---|---|
| Fireball | Blaze rod or a supported fire wand | 15 / 3 s | Single projectile, 80% Fire power, half impact damage to other eligible enemies within two blocks, three seconds of ignition on a successful direct hit. |
| Cleave | Sword or axe | 15 / 4 s | 160° sweep after five ticks. Commits the original weapon, damage, reach and yaw, even if you scroll away. |
| Power Shot | Bow with arrows or arrow-loaded crossbow | 20 / 6 s | Hold up to 1.5 s for 125–225% damage. Eligible headshots add 25%. Changing weapons cancels the draw. |
| Reservoir | Flex | Passive | +20 maximum Energy, without an instant refill. |

Spell Engine owns cooldowns. Selection, cooldown, item, ammo and Energy checks
are server-side. Only the matching native Fireball and Cleave routes on their
designated weapon tags are suppressed; unrelated spells are preserved.
Better Combat is optional for reach and friendly-target checks. With
`scryhat_entity_skills` installed, Cleave delegates to its public `sweep`
instead of scheduling a second local hit. Damage Types 0.3.0 is optional:
its `damagetypes:fire_attack` type is used when registered. Otherwise Fireball
retains the engine's damage source. Neither path applies another damage pass.

## Data packs

All sockets are available by default. To require advancements, supply
`data/skill_gems/skill_gems/gates.json`. Each key is independent; omitted
keys are open. Missing referenced advancements stay locked. Storage row 1
is always available.

```json
{
  "active_1": "example:first_skill",
  "active_2": "example:second_skill",
  "active_3": "example:third_skill",
  "flex": "example:flex",
  "storage_row_2": "example:bag_2",
  "storage_row_3": "example:bag_3",
  "storage_row_4": "example:bag_4"
}
```

Override an active definition in `data/skill_gems/skill_gems/skills/cleave.json`:

```json
{"enabled":true,"handler":"cleave","weapons":"skill_gems:cleave_weapons","base_energy":15}
```

The three built-in active IDs have matching handler names. `weapons` is an
item tag ID without `#`; Power Shot also requires vanilla bow/crossbow mechanics.
`enabled` defaults to true. Keep the matching Spell Engine resource in
`data/skill_gems/spell/` compatible with its handler. Fireball must be an
immediate projectile; Cleave and Power Shot use their own CUSTOM deliveries.
The bundled Cleave melee entry supplies the shared sweep parameters; the
standalone fallback uses the documented defaults. The headshot allowlist
is `data/skill_gems/tags/entity_type/power_shot_heads.json`.

Add a passive in `data/example/skill_gems/skills/sprinter.json`, then set the
item's `skill_gems:skill_id` to `example:sprinter`:

```json
{"handler":"passive","attribute":"minecraft:movement_speed","amount":0.05,"operation":"add_multiplied_base"}
```

Use a registered player attribute and `add_value` (default), `add_multiplied_base`
or `add_multiplied_total`. The server removes its transient modifier when
unequipped, locked or disabled. Invalid definitions are logged and disabled
on the next resource reload. An invalid gate file closes all gated slots.

## Integration

The server owns the current Energy balance, 40-tick recovery penalty and
20-slot inventory. Ten HUD diamonds display 40 increments after active slot 1
unlocks. Increasing capacity does not refill; decreasing it clamps the balance.
Spending reduces recovery to one quarter for two seconds. Hostile drains do not.

| Player attribute (`skill_gems:`) | Default | Unit |
|---|---:|---|
| `max_energy` | 100 | points |
| `energy_regen` | 5 | points/second |
| `energy_cost_reduction` | 0 | percentage points, capped at 50 |
| `energy_on_hit` | 0 | points per basic attack, capped at 8 |
| `energy_on_kill` | 0 | points per hostile kill |

Public static methods live in `dev.scryhat.skillgems.api`. Call on the logical
server thread, except for client menu construction and pure slot checks.

- `EnergyApi.unlocked/current/maximum/regeneration(ServerPlayer)` return the gate,
  balance, capacity or nominal rate. `trySpend(ServerPlayer, double)` discounts a
  base cost and returns success. `drain(ServerPlayer, double)` returns the actual
  amount removed. An external consumer must not also charge a native gem cast.
- `GemApi.of(ServerPlayer)` and `clientContainer()` provide server storage and
  client mirror. Slots 0–2 are active, 3 Flex, 4–19 row-major storage. Check
  `unlocked(mask(player), index)` and `canPlace(index, stack)` before placement.
  `isGem(stack)` and `skill(stack)` recognize component-backed and adapted gems.
- `registerAlly(BiPredicate<ServerPlayer, LivingEntity>)` adds a friendly-target
  veto. `registerLegacy(String slotsKey, String energyKey, Function<ItemStack, Identifier>)`
  installs one migration adapter before player load. Return null for unrelated
  items, a mapped ID, `skill_gems:inert_active`, `skill_gems:inert_passive` or
  `skill_gems:unknown` (storage only). Old slot data uses `ContainerHelper`;
  `balance` uses 800 units/point and `slow_ticks` is the remaining penalty.
  Old keys are read only if new data is absent. Only `skill_gems:loadout`
  and `skill_gems:energy` are written.

## Build and verify

```sh
./gradlew :fabric:build :neoforge:build
./gradlew :fabric:runGametest :neoforge:runGametest
```

Distributables are in `fabric/build/libs/` and `neoforge/build/libs/`. GameTests
run in isolated loader build folders. To test optional integrations, run one
loader's `runGametest` task with `-PentitySkills=/path/to/matching.jar` and/or
`-PdamageTypes=/path/to/matching.jar`. These jars are test-only, never bundled.

## Releases

Skill Gems is unpublished. Merge the shared catalog entry first. Only a new
release intent in root `release.json` requests publication. The file must
contain exactly `version`, `channel` and a plain-text `changelog`. Use `x.y.z`
with `stable` or `x.y.z-beta.N` with `beta`.

For an intentional release, update `subprojects.version` in the root
`build.gradle` alongside `release.json`. The publisher does not inject a
version: both built JARs must declare the exact manifest version in
`fabric.mod.json` and `META-INF/neoforge.mods.toml`, respectively.

Pushes and pull requests run the Fabric and NeoForge builds and unit tests on
Java 25. Pull requests, non-main branches and tags have read-only CI and cannot
publish. On a `main` push the same checks must pass before the pinned ScryHat
workflow handles release intent and catalog publication. Run the separate
GameTests above when validating gameplay changes.

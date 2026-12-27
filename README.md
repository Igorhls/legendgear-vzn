# LegendGear VZN

An unofficial port of NMcCoy's LegendGear 1 and 2 to **NeoForge 1.21.1** (Java 21), with new content.

Changes in each version are listed in [CHANGELOG.md](CHANGELOG.md).

![Falling star](docs/falling-star.png)

## What's in the mod

- **Stars** fall at night near players under the open sky. They give stardust, star pieces and starstone, all with infused versions.
- **Pickups:** emerald shards and recovery hearts drop from monsters and grass.
- **Bombs:** bomb bag, bomb flowers and bomb arrows (sneak while shooting).
- **Tools:** boomerangs, hookshot, quiver, magic mirror, titan band, Icarus wings, caltrops, magic powder and reed pipes.
- **Medallions and amulets** of earth, wind and fire. A charged medallion can also enchant a sword.
- **Blocks:** mystic shrub, clay jar, sword pedestal, starbeam torch (rails), skybeam, locks and keys, star altar and azurite.
- **LegendGear 2 magic:** orbs, staves, starglass, starsteel and the dimensional catalyst.
- **Sweets:** sugar cube, rock candy and milk chocolate.

In creative mode, use stardust on a block to call down a star.

## Art

![Blocks with the new art](docs/new-art.png)

Items, blocks and worn gear are painted in the style of current Minecraft. To go back to the original look, turn on
**LegendGear Legacy Art** in Options > Resource Packs. It comes with the mod.

## Sanctums

![Ruin above a sanctum](docs/sanctum-ruin.png)

Sanctums are underground dungeons. A ruin on the surface shines a beam of light you can see from far away, and its stairs lead down to the hall.

| Room | What to do | Reward |
| --- | --- | --- |
| Arena | Defeat the monsters from the spawner | Iron key |
| Armory (iron lock) | Open the chest | Hookshot and bombs |
| Chasm | Cross it with the hookshot | Diamond key |
| Secret room | Find the fragile wall and set off a bomb against it | Medallion or amulet |
| Vault | Defeat the Sanctum Guardian | Gold key |

The two cages in the vault are unbreakable: the gold one holds the treasure and the diamond one holds the Sanctum Blade.
Spawners give their key again after 30 minutes, so losing an iron or gold key does not lock you out of the dungeon.

To find one, use `/locate structure legendgear:sanctum`. Rarity is set in `data/legendgear/worldgen/structure_set/sanctums.json`
and treasure in `data/legendgear/loot_table/sanctum`. A datapack can replace both.

## Star Field

![Star Field](docs/star-field.png)

A biome of teal meadows with craters, starry sand and plenty of mystic shrubs. At night, stars fall about three times as often.
It replaces some of the plains and **needs TerraBlender** to generate.

To find one, use `/locate biome legendgear:star_field`. The `legendgear:frequent_starfall` tag gives other biomes more stars too.

## Hearts and stamina

Defeating a Sanctum Guardian gives each player a **Sanctum Light**. Choose what to craft with it:

| Item | Recipe, in any order | Permanent effect |
| --- | --- | --- |
| Heart Container | Sanctum Light, star piece, glistering melon slice | One more heart, up to 10 |
| Stamina Vessel | Sanctum Light, star piece, golden carrot | One more fifth of a stamina wheel, up to 10 |

Icarus wings use stamina: press jump in midair to flap and hold it to glide. Hot air above campfires, fire, lava and magma
lifts you.

![Gliding on Icarus wings](docs/glide.png)

With `sprintingUsesStamina` turned on, sprinting uses stamina too.

## Gear wheel

![Gear wheel](docs/gear-wheel.png)

| Key | What it does |
| --- | --- |
| R (hold and release) | Chooses an arrow from the quiver, or the quick item: a bomb or a charged medallion |
| B | Throws the quick item |

The quiver holds up to 8 kinds of arrow. You can change the keys in Options > Controls.

## Settings

Go to Mods > LegendGear VZN > Config, or edit `legendgear-server.toml` (per world) and `legendgear-client.toml`:

| Option | What it does |
| --- | --- |
| `heartDropRate`, `emeraldDropRate` | Multiply heart and emerald drops (0 turns them off, 2 doubles them) |
| `starChargeCost`, `starFieldChargeRate` | Time between stars, and how much faster they come in the Star Field |
| `enableQuiver` | In `legendgear-startup.toml`: turn it off if another mod already adds a quiver |
| `maxHeartContainers`, `maxStaminaVessels` | How many of each a player can use |
| `glideStaminaCost` | Stamina used per tick while gliding |
| `sprintingUsesStamina` | Turn it on to make sprinting use stamina |
| `prismaticXp` | Turn it off to go back to the normal experience orb texture |

## Compatibility

Curios, JEI, Jade and TerraBlender are optional: the mod works without them.

| Curios slot | Items |
| --- | --- |
| Necklace | Amulets |
| Back | Quiver, Icarus wings |
| Belt | Bomb bag |
| Bracelet | Titan band |
| Charm | Phoenix feather |

Items worn in these slots are visible on your character.

JEI shows recipes, infusion, magic powder conversions and item descriptions.

Jade shows the key each lock needs, the sword on a pedestal, the growth stage of shrubs and bomb flowers, and what you stored in
clay jars. Jars found in dungeons stay a surprise.

Other mods and datapacks can change the magic powder conversions (`data_maps/block/magic_powder.json`), what bombs break,
where the hookshot latches and where shrubs grow (tags in `data/legendgear/tags`).

## Development

| Command | What it does |
| --- | --- |
| `./gradlew runClient` | Opens the game with the mod, Curios, JEI, Jade and TerraBlender |
| `./gradlew runGameTestServer` | Runs the in-game tests |
| `./gradlew build` | Builds the jar in `build/libs` |

## Roadmap

1. ~~Port LegendGear 1 and 2 to 1.21.1~~
2. ~~Dungeons with locks and keys~~
3. ~~Star Field biome and visible gear~~
4. ~~Gear wheel and a quiver for several kinds of arrow~~
5. ~~Heart containers and stamina vessels~~
6. ~~Gliding and hot air currents~~
7. ~~New art, with the original kept as a resource pack~~
8. Move to 26.1.2
9. New features

## License

CC BY-NC-SA 4.0, the same as the original. See [CREDITS.md](CREDITS.md).

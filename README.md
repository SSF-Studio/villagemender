# Village Mender

A Minecraft mod that makes villages generate better. It improves street access, entrances and support beneath houses, with no extra ladders, bridges or stairs bolted on.

It works on the five vanilla village types (plains, desert, savanna, snowy and taiga) and on villages added by other mods and data packs, while new chunks are generated. Terrain that already exists is never changed.

## What changes

- The village is laid out on a gentler version of the land, so neighbouring streets and houses keep similar heights.
- The terrain is shaped to fit, with sloped banks that take the surface of the biome. Rivers and seas are left as they are.
- Streets and houses are not placed across cliffs, so a village on very steep land can have fewer houses.
- Lamps and decorations stand on the shaped ground and stay out of house entrances, and houses with a cellar keep it open instead of filled with dirt.
- The mod reduces ravines, caves and lava lakes beneath villages.
- The mod limits trees and cacti near houses, and trees, leaves and hay piles on streets.
- The mod reduces boulders, icebergs, ice spikes, fallen trees, giant mushrooms and badlands pinnacles inside villages.
- Street slopes are smoothed to improve access.

The mod adds no blocks or items and runs on the server.

## Settings

The first world you open creates `config/villagemender.properties`. Restart the game after changing it.

| Setting | Default | Effect |
|---|---|---|
| `gentle_layout` | `true` | Places streets and houses on a gentler version of the land and skips cliffs |
| `max_earthwork` | `10` | Blocks of height, from 3 to 24, that the ground may move before a street or house is skipped. Streets of a village that starts on a peak can move it more |
| `shape_ground` | `true` | Shapes the terrain around streets and houses, without badlands pinnacles |
| `block_caves_under_villages` | `true` | Keeps ravines, caves and lava lakes from opening under a village |
| `keep_trees_off_houses` | `true` | Keeps trees and cacti three blocks away from houses and out of streets, and boulders, icebergs, ice spikes, fallen trees and giant mushrooms out of villages |
| `modded_villages` | `true` | Includes villages from other mods and data packs |

## Villages from other mods

A village is included when its structure is in the `#minecraft:village` structure tag, is a jigsaw structure that starts on the surface and uses `beard_thin` terrain adaptation, like the vanilla ones. Floating, underground and underwater villages are left alone.

## Versions

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.3 | yes | yes |
| 26.1.2 | yes | yes |
| 1.21.11 | yes | yes |
| 1.21.1 | yes | yes |

Fabric API is not required.

## Building

Fabric for 26.3:

```bash
./gradlew build
```

Any other version or loader:

```bash
./gradlew -p versions/1.21.1 build
```

All jars at once, into `dist/`:

```bash
./gradlew dist
```

## License

MIT

# Village Mender

A Minecraft mod that makes villages generate better. Streets stay walkable, doors can be reached and houses sit on solid ground, with no extra ladders, bridges or stairs bolted on.

It works on the five vanilla village types (plains, desert, savanna, snowy and taiga) and on villages added by other mods and data packs, while new chunks are generated. Terrain that already exists is never changed.

## What changes

- The village is laid out on a gentler version of the land, so neighbouring streets and houses keep similar heights.
- The terrain is shaped to fit, with sloped banks that take the surface of the biome. Rivers and seas are left as they are.
- Streets and houses are not placed across cliffs.
- Ravines and caves no longer open up under a village.
- Trees do not grow right against houses.
- Streets climb one block at a time, with rare exceptions beside water.

The mod adds no blocks or items and runs on the server.

## Settings

The first world you open creates `config/villagemender.properties`. Restart the game after changing it.

| Setting | Default | Effect |
|---|---|---|
| `gentle_layout` | `true` | Places streets and houses on a gentler version of the land and skips cliffs |
| `max_earthwork` | `10` | Blocks of height, from 3 to 24, that the ground may move before a piece is skipped |
| `shape_ground` | `true` | Shapes the terrain around streets and houses |
| `block_caves_under_villages` | `true` | Keeps ravines and caves from opening under a village |
| `keep_trees_off_houses` | `true` | Keeps trees three blocks away from houses |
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

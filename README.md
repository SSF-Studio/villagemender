# Village Mender

A Minecraft mod that makes villages generate better. Streets stay walkable, doors can be reached and houses sit on solid ground, with no extra ladders, bridges or stairs bolted on.

It works on the five village types (plains, desert, savanna, snowy and taiga) while new chunks are generated. Terrain that already exists is never changed.

## What changes

- The village is laid out on a gentler version of the land, so neighbouring streets and houses keep similar heights.
- The terrain is shaped to fit, with sloped banks that take the surface of the biome. Rivers and seas are left as they are.
- Streets and houses are not placed across cliffs.
- Ravines and caves no longer open up under a village.
- Trees do not grow right against houses.

The mod adds no blocks or items and runs on the server.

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

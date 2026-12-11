# Village Mender

A Minecraft mod that repairs broken village generation: doors you cannot reach, streets cut by the terrain and houses left hanging over drops.

It works on the five village types (plains, desert, savanna, snowy and taiga) while new chunks are generated. Terrain that already exists is never changed.

## What it repairs

| Problem | Repair |
|---|---|
| A street drops two or more blocks | The lower side is filled into one-block steps, up to eight blocks |
| A street dips between two higher banks | A bridge deck is laid across it |
| A street still ends against a tall wall | A ladder, up to 48 blocks |
| A door is left above the ground | Stairs, up to eight steps |
| Leaves block a doorway | The leaves are trimmed, the tree stays |
| A house floor hangs over empty space | A foundation down to the ground, up to 24 blocks |

Materials follow the village type. The mod adds no blocks or items and runs on the server.

## Versions

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.3 | yes | yes |
| 26.1.2 | yes | yes |
| 1.21.11 | yes | yes |
| 1.21.1 | yes | yes |

The Fabric jars need Fabric API.

## Building

Fabric for 26.3:

```bash
./gradlew build
```

Any other version or loader:

```bash
./gradlew -p versions/1.21.1 build
```

## License

MIT

# Changelog

## 1.1.0

- Smoother transitions between streets and houses, computed for the whole village so the ground no longer breaks at chunk borders
- Neighbouring houses sit at matching heights
- Villages that start on a peak follow the land instead of losing their houses
- No house is placed where the ground would have to move more than `max_earthwork`
- Improved street heights in low, coastal villages
- Lamps and decorations stand on the finished ground, and none is placed right in front of a house entrance
- The half-buried taiga house keeps its cellar and sunken doorway instead of filling them with dirt
- Fewer trees, leaves, cacti and hay piles in doorways and streets, including trees that belong to the biome
- Fewer boulders, icebergs, ice spikes, fallen trees, giant mushrooms and badlands pinnacles inside villages
- Large caves and lava lakes no longer open under villages
- Villages from other mods and data packs are improved too
- New settings file, `config/villagemender.properties`

## 1.0.0

First version.

- Villages are laid out and the terrain shaped while the world generates
- Sloped banks instead of cliffs around villages
- No ravines under villages
- Plains, desert, savanna, snowy and taiga villages
- Fabric and NeoForge for 26.3, 26.1.2, 1.21.11 and 1.21.1

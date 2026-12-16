# Create: Astral Link

A NeoForge 1.21.1 mod (mod id `create_astral_link`) that links [Create](https://modrinth.com/mod/create) with [Ad Astra](https://modrinth.com/mod/ad-astra). Both are required.

## Oxygen machines

Three kinetic machines that attach to a Create **Fluid Tank** holding oxygen, the way a steam engine attaches to a boiler. Place one against a tank face; its shaft runs through it across that direction. Several machines can share one tank. Engineer's Goggles show what each one is doing, and each block has a Ponder scene.

| Block | Replaces (Ad Astra) | What it does | Stress impact |
| --- | --- | --- | --- |
| Oxygen Ventilator | Oxygen Distributor | Takes oxygen from the tank and fills the sealed space in front of it, and keeps it at 22 °C | 8 SU/RPM |
| Oxygen Charger | Oxygen Loader (filling) | Fills the oxygen container put into it, and the space suits and gas tanks that players and armor stands in the 3x3x3 blocks in front of it wear or hold | 4 SU/RPM |
| Water Separator | Oxygen Loader (making oxygen) | Takes water from pipes and puts oxygen into the tank | 4 SU/RPM |

Ad Astra's own machines are not changed or hidden.

### Oxygen Ventilator

- Uses Ad Astra's flood fill and oxygen data, so rooms behave exactly as with an Oxygen Distributor: full blocks seal, and `#ad_astra:passes_flood_fill` / `#ad_astra:blocks_flood_fill` apply.
- Blocks it can fill: 24 per RPM (768 at 32 RPM), never more than Ad Astra's `maxDistributionBlocks` (6000 by default, reached at 256 RPM). A space that is not sealed fills up to that number; the goggles then say so.
- Oxygen use: 1 mB a tick per 1500 filled blocks, at least 1 mB a tick (Ad Astra's formula), paid once a second.
- The space is searched again every `distributionRefreshRate` ticks of Ad Astra's config (100 by default). The oxygen is removed when the ventilator stops, runs out of oxygen or is broken.

### Oxygen Charger

- Right-click with an oxygen container (gas tank, space suit, ...) to put it in; right-click with an empty hand to take it back. Funnels, hoppers and the like can insert containers and take them out once they are full.
- Moves 0.125 mB of oxygen a tick per RPM (32 mB a tick at 256 RPM).
- Buckets are never filled.

### Water Separator

- Water goes in through any side but the tank's (4000 mB buffer); 25 mB of water make 1 mB of oxygen (Ad Astra's ratio).
- Makes 1 mB of oxygen a tick per 64 RPM: 4 mB a tick at 256 RPM, which is what one ventilator at full size uses.

### Recipes

All three are shaped recipes around a Copper Casing, with plates left and right:

| Block | Top | Plates | Bottom |
| --- | --- | --- | --- |
| Oxygen Ventilator | Propeller | Desh Plates | Oxygen Gear |
| Oxygen Charger | Gas Tank | Steel Plates | Fluid Pipe |
| Water Separator | Whisk | Steel Plates | Mechanical Pump |

## Config

`config/create_astral_link-common.toml`: `ventilator.blocksPerRpm`, `ventilator.blocksPerMb`, `charger.mbPerRpm`, `separator.rpmPerMb`, `separator.waterPerOxygen`.

## Building

Needs a Java 21 JDK.

```
./gradlew build
```

The jar is written to `build/libs/`. `./gradlew installToPack` copies it into a modpack checkout next to this repository (`../../modpack/mods/`, or `-PpackDir=<path>`).

For `runClient` / `runServer`, put Create, Ad Astra and Ad Astra's dependencies (Resourceful Lib, Resourceful Config, Common Storage Lib) into `run/mods/`.

Models, blockstates, loot tables, recipes, tags, Ponder schematics and textures are written by `python tools/gen_assets.py` (needs Pillow).

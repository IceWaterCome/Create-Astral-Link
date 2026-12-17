# Create: Astral Link

A NeoForge 1.21.1 mod (mod id `create_astral_link`) that links [Create](https://modrinth.com/mod/create) with [Ad Astra](https://modrinth.com/mod/ad-astra). Both are required; [JEI](https://modrinth.com/mod/jei) is optional.

Contents: kinetic [oxygen machines](#oxygen-machines), and a [coke oven and blast furnace](#coke-oven-and-blast-furnace) for steel.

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

## Coke oven and blast furnace

Two brick multiblocks that make the steel Ad Astra needs. Neither has a screen, and neither needs fuel. Engineer's Goggles on the controller show the contents and the progress; both have a Ponder scene and, with JEI installed, a recipe page.

| Structure | Shape | Controller | Makes |
| --- | --- | --- | --- |
| Coke Oven | solid 3x3 of Coke Oven Bricks, 3 to 6 layers tall, with a Create Fluid Tank straight behind the controller, in the middle of the opposite side | Coke Oven block in the middle of one side of the second layer | Coal Coke and Creosote Oil from coal; charcoal and a little creosote from logs |
| Brick Blast Furnace | solid 3x3 tower of Blast Bricks, 4 tall | Brick Blast Furnace block in the middle of one side of the bottom layer | Ad Astra steel from iron and Coal Coke |

- By hand: right-click the controller with an ingredient to put it in, with an empty hand to take the product (or, if there is none, the input back), with a bucket to take creosote.
- Automation: hoppers, funnels and pipes work on the controller and on **every brick** of a complete structure. Items go into the inputs, the product comes out, fluid can only be taken out.
- The controller checks the bricks once a second. A brick can belong to one structure only, so two structures cannot share a wall, and a coke oven must not stand directly on top of another.
- The structure holds one stack per input, one stack of product and 8000 mB of fluid, and stops while the product or the fluid has no room.
- The bricks, the controller and the blower of one structure have connected textures: a wall shows one frame around all of it.
- Ad Astra's own steel recipe (Etrionic Blast Furnace) is not changed.

### Faster: taller coke ovens

Every full 3x3 layer of Coke Oven Bricks above the third lets the oven work on one more item at the same time, up to six layers (four items). The time per batch stays the same. Goggles show the layers.

### The creosote tank

A Create **Fluid Tank** is part of the coke oven: it stands in the back wall, in the controller's layer, in the middle of the side opposite the controller. Without it the oven is incomplete. Once a second the oven moves its creosote into it, so the tank's window shows the oil and the tank is the place to pipe it from. The bricks straight above and below it may be Fluid Tanks too, which makes one taller tank. The brick texture joins the tank.

### Faster: heat under the coke oven

A Blaze Burner straight under any block of the coke oven's bottom layer heats it: twice as fast over a lit burner (`cokeOven.heatedSpeed`), four times over a superheated one (`cokeOven.superheatedSpeed`). The hottest burner counts; more of them add nothing. This multiplies with the taller oven's larger batches.

### Faster: Blast Furnace Blowers

A Blast Furnace Blower takes the place of any brick of the tower; its shaft side (the round intake) has to face out. While it turns the furnace works faster: +300 % at 256 RPM (`blastFurnace.blowerMaxBoost`) and in proportion below that.

A furnace uses up to three blowers and adds them up: four, seven and ten times as fast with one, two and three blowers at 256 RPM. Each one more is twice as hard to turn: the first takes 8 SU/RPM, the second 16, the third 32. A fourth does nothing.

### Oven recipes

| Structure | Input | Output | Time |
| --- | --- | --- | --- |
| Coke Oven | Coal | Coal Coke + 250 mB Creosote Oil | 20 s |
| Coke Oven | Block of Coal | Block of Coal Coke + 2250 mB Creosote Oil | 160 s |
| Coke Oven | `#minecraft:logs_that_burn` | Charcoal + 125 mB Creosote Oil | 10 s |
| Brick Blast Furnace | iron ingot, raw iron or Create's crushed raw iron + Coal Coke | Steel Ingot (`ad_astra:steel_ingot`) | 15 s |
| Brick Blast Furnace | Block of Iron + Block of Coal Coke | Block of Steel | 120 s |

They are data-driven (recipe types `create_astral_link:coke_oven` and `create_astral_link:blast_furnace`):

```json
{
  "type": "create_astral_link:coke_oven",
  "ingredients": [{"item": "minecraft:coal"}],
  "result": {"id": "create_astral_link:coal_coke", "count": 1},
  "fluid": {"id": "create_astral_link:creosote", "amount": 250},
  "time": 400
}
```

`fluid` is optional, `time` is in ticks. The coke oven takes one ingredient, the blast furnace up to two. The place of an ingredient in the list decides its input slot, so blast furnace recipes name the metal first and the coke second.

### Items and tags

- Coal Coke (`#c:coal_coke`) burns for 3200 ticks, twice as long as coal; Block of Coal Coke (`#c:storage_blocks/coal_coke`) for 32000.
- Creosote Oil (`#c:creosote`) is a fluid with a bucket. Nothing in this mod uses it yet.

### Crafting

| Result | Recipe |
| --- | --- |
| 4 Coke Oven Bricks | sandstone in the middle, bricks (the item) on the sides, clay balls in the corners |
| 4 Blast Bricks | Refractory Mortar in the middle, bricks on the sides, deepslate bricks in the corners |
| Coal Coke Dust (`#c:dusts/coal_coke`) | Coal Coke in crushing wheels (25 % chance of a second one) or a millstone |
| 2 Refractory Mortar | Create mixing, no heat: 2 Coal Coke Dust + 2 clay balls + 250 mB water |
| Blast Furnace Blower | propeller on top, andesite casing between two Blast Bricks, shaft below |
| Coke Oven | 8 Coke Oven Bricks around a furnace |
| Brick Blast Furnace | 8 Blast Bricks around a vanilla blast furnace |

None of this needs the Nether.

## Config

`config/create_astral_link-common.toml`: `ventilator.blocksPerRpm`, `ventilator.blocksPerMb`, `charger.mbPerRpm`, `separator.rpmPerMb`, `separator.waterPerOxygen`, `blastFurnace.blowerMaxBoost`, `cokeOven.heatedSpeed`, `cokeOven.superheatedSpeed`.

## Building

Needs a Java 21 JDK.

```
./gradlew build
```

The jar is written to `build/libs/`. `./gradlew installToPack` copies it into a modpack checkout next to this repository (`../../modpack/mods/`, or `-PpackDir=<path>`).

For `runClient` / `runServer`, put Create, Ad Astra and Ad Astra's dependencies (Resourceful Lib, Resourceful Config, Common Storage Lib) into `run/mods/`; JEI (with Mezz Config) is optional there.

Models, blockstates, loot tables, recipes, tags, Ponder schematics and textures are written by `python tools/gen_assets.py` (needs Pillow).

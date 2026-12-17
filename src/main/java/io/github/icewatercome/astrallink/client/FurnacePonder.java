package io.github.icewatercome.astrallink.client;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import io.github.icewatercome.astrallink.ModContent;
import io.github.icewatercome.astrallink.furnace.OvenBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Ponder scenes of the coke oven and the blast furnace. The schematics come from
 * {@code tools/gen_assets.py}: the structure stands on a 7x7 plate at x and z 2 to 4, with its
 * controller on the north side. The coke oven has a fourth layer and a fluid tank at (3, 2, 4);
 * the blast furnace has a blower at (2, 2, 3) with a shaft and a motor to the west of it. The
 * English texts here are the en_us lang entries.
 */
public final class FurnacePonder {
    private FurnacePonder() {}

    /** Called by the mod's Ponder plugin, {@link OxygenPonder}. */
    static void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(ModContent.COKE_OVEN.getId(), ModContent.COKE_OVEN_BRICKS.getId())
                .addStoryBoard("coke_oven", FurnacePonder::cokeOven);
        helper.forComponents(ModContent.BLAST_FURNACE.getId(), ModContent.BLAST_BRICKS.getId(),
                        ModContent.BLOWER.getId())
                .addStoryBoard("blast_furnace", FurnacePonder::blastFurnace);
    }

    /** Builds the structure layer by layer and points out the controller. */
    private static CreateSceneBuilder build(SceneBuilder builder, SceneBuildingUtil util, String id, String title,
            int height, BlockPos controller, String shapeText, String controllerText) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(10);
        for (int y = 1; y <= height; y++) {
            scene.world().showSection(util.select().fromTo(2, y, 2, 4, y, 4), Direction.DOWN);
            scene.idle(8);
        }
        scene.idle(10);
        scene.overlay().showText(70).placeNearTarget().attachKeyFrame()
                .text(shapeText)
                .pointAt(util.vector().blockSurface(new BlockPos(2, height, 3), Direction.WEST));
        scene.idle(80);
        scene.overlay().showText(70).placeNearTarget().attachKeyFrame()
                .text(controllerText)
                .pointAt(front(util, controller));
        scene.idle(80);
        return scene;
    }

    private static Vec3 front(SceneBuildingUtil util, BlockPos controller) {
        return util.vector().blockSurface(controller, Direction.NORTH);
    }

    private static void click(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos controller, ItemStack item) {
        scene.overlay().showControls(front(util, controller), Pointing.RIGHT, 30).rightClick().withItem(item);
        scene.idle(35);
    }

    private static void light(CreateSceneBuilder scene, BlockPos controller) {
        scene.world().modifyBlock(controller, state -> state.setValue(OvenBlock.LIT, true), false);
    }

    private static void cokeOven(SceneBuilder builder, SceneBuildingUtil util) {
        BlockPos controller = new BlockPos(3, 2, 2);
        BlockPos tank = new BlockPos(3, 2, 4);
        CreateSceneBuilder scene = build(builder, util, "coke_oven", "Making Coal Coke in the Coke Oven", 3,
                controller, "The Coke Oven is a solid 3x3x3 cube of Coke Oven Bricks...",
                "...with the Coke Oven block in the middle of one side");
        scene.rotateCameraY(180);
        scene.idle(30);
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("Straight behind it, in the middle of the opposite side, a Fluid Tank takes the place of a brick")
                .pointAt(util.vector().blockSurface(tank, Direction.SOUTH));
        scene.idle(90);
        scene.rotateCameraY(-180);
        scene.idle(30);
        click(scene, util, controller, new ItemStack(Items.COAL));
        light(scene, controller);
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("Right-click it with coal to put that in. It needs no fuel and no rotation")
                .pointAt(front(util, controller));
        scene.idle(90);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("Every piece of coal becomes Coal Coke and 250 mB of Creosote Oil. An empty hand takes the coke, a bucket the oil")
                .pointAt(front(util, controller));
        scene.idle(110);
        scene.world().showSection(util.select().fromTo(2, 4, 2, 4, 4, 4), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("Every full layer of bricks on top lets it coke one more piece at the same time. It can be six layers tall")
                .pointAt(util.vector().blockSurface(new BlockPos(2, 4, 3), Direction.WEST));
        scene.idle(110);
        scene.rotateCameraY(180);
        scene.idle(30);
        for (int i = 0; i < 4; i++) {
            scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class, be -> be.getTankInventory()
                    .fill(new FluidStack(ModContent.CREOSOTE.get(), 1000), FluidAction.EXECUTE));
            scene.idle(5);
        }
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("The Creosote Oil flows into the tank by itself. Pipe it out from there")
                .pointAt(util.vector().blockSurface(tank, Direction.SOUTH));
        scene.idle(90);
        scene.rotateCameraY(-180);
        scene.idle(30);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("Hoppers, funnels and pipes work on every brick of the finished oven: coal goes in, coke and creosote come out")
                .pointAt(util.vector().topOf(3, 4, 3));
        scene.idle(110);
        scene.overlay().showText(90).placeNearTarget().attachKeyFrame()
                .text("A lit Blaze Burner under the bottom layer makes it twice as fast, a superheated one four times")
                .pointAt(util.vector().blockSurface(new BlockPos(3, 1, 2), Direction.NORTH));
        scene.idle(100);
        scene.overlay().showText(70).placeNearTarget()
                .text("Engineer's Goggles show what is inside and how far it is")
                .pointAt(front(util, controller));
        scene.idle(80);
        scene.markAsFinished();
    }

    private static void blastFurnace(SceneBuilder builder, SceneBuildingUtil util) {
        BlockPos controller = new BlockPos(3, 1, 2);
        BlockPos blower = new BlockPos(2, 2, 3);
        CreateSceneBuilder scene = build(builder, util, "blast_furnace", "Making steel in the Brick Blast Furnace", 4,
                controller, "The Brick Blast Furnace is a solid 3x3 tower of Blast Bricks, four blocks tall...",
                "...with the Brick Blast Furnace block in the middle of one side of the bottom layer");
        click(scene, util, controller, new ItemStack(Items.IRON_INGOT));
        click(scene, util, controller, new ItemStack(ModContent.COAL_COKE.get()));
        light(scene, controller);
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("Right-click it with iron and with Coal Coke to put them in. It needs no other fuel")
                .pointAt(front(util, controller));
        scene.idle(90);
        scene.overlay().showText(90).placeNearTarget().attachKeyFrame()
                .text("One iron ingot, raw iron or crushed raw iron and one Coal Coke become one steel ingot")
                .pointAt(front(util, controller));
        scene.idle(100);
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("A Blast Furnace Blower can take the place of any brick, with its shaft pointing out")
                .pointAt(util.vector().blockSurface(blower, Direction.WEST));
        scene.idle(90);
        Selection drive = util.select().fromTo(0, 2, 3, 1, 2, 3);
        scene.world().showSection(drive, Direction.EAST);
        scene.idle(15);
        scene.world().setKineticSpeed(drive.add(util.select().position(blower)), 64);
        scene.effects().indicateSuccess(blower);
        scene.overlay().showText(90).placeNearTarget().attachKeyFrame()
                .text("While it turns, the furnace works faster: four times as fast at 256 RPM, less in proportion below that")
                .pointAt(util.vector().centerOf(1, 2, 3));
        scene.idle(100);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("Up to three blowers add up: seven and ten times as fast. But each one more is twice as hard to turn")
                .pointAt(util.vector().blockSurface(blower, Direction.WEST));
        scene.idle(110);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("Hoppers and funnels work on every brick of the finished furnace: they put iron and coke in and take steel out")
                .pointAt(util.vector().topOf(3, 4, 3));
        scene.idle(110);
        scene.markAsFinished();
    }
}

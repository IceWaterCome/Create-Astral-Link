package io.github.icewatercome.astrallink.client;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import io.github.icewatercome.astrallink.CreateAstralLink;
import io.github.icewatercome.astrallink.ModContent;
import io.github.icewatercome.astrallink.oxygen.ChargerBlockEntity;
import io.github.icewatercome.astrallink.oxygen.OxygenFluids;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * The mod's Ponder plugin, with the scenes of the three oxygen machines (those of the brick
 * structures are in {@link FurnacePonder}). The schematics
 * ({@code assets/create_astral_link/ponder/<block>.nbt}) come from {@code tools/gen_assets.py} and
 * share one layout: a fluid tank at (3, 1, 2), the machine on its west face at (2, 1, 2), and a
 * shaft and a motor to the north of the machine. The English texts here are the en_us lang
 * entries; zh_cn.json translates them by scene id and text number.
 */
public final class OxygenPonder implements PonderPlugin {
    private static final BlockPos TANK = new BlockPos(3, 1, 2);
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @Override
    public String getModId() {
        return CreateAstralLink.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(ModContent.VENTILATOR.getId())
                .addStoryBoard("oxygen_ventilator", OxygenPonder::ventilator);
        helper.forComponents(ModContent.CHARGER.getId())
                .addStoryBoard("oxygen_charger", OxygenPonder::charger);
        helper.forComponents(ModContent.SEPARATOR.getId())
                .addStoryBoard("water_separator", OxygenPonder::separator);
        FurnacePonder.registerScenes(helper);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
                .add(ModContent.VENTILATOR.getId())
                .add(ModContent.CHARGER.getId())
                .add(ModContent.SEPARATOR.getId());
    }

    /** Shows the base plate and the tank, optionally already holding oxygen. */
    private static CreateSceneBuilder start(SceneBuilder builder, SceneBuildingUtil util, String id, String title,
            boolean oxygen) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        if (oxygen) {
            fillTank(scene, 6000);
        }
        scene.world().showSection(util.select().position(TANK), Direction.DOWN);
        scene.idle(15);
        return scene;
    }

    private static void fillTank(CreateSceneBuilder scene, int amount) {
        scene.world().modifyBlockEntity(TANK, FluidTankBlockEntity.class, tank ->
                tank.getTankInventory().fill(new FluidStack(OxygenFluids.oxygen(), amount), FluidAction.EXECUTE));
    }

    /** Drops the machine onto the tank's side, then brings in the shaft and motor and starts them. */
    private static void attachAndDrive(CreateSceneBuilder scene, SceneBuildingUtil util, String attachText) {
        scene.world().showSection(util.select().position(MACHINE), Direction.EAST);
        scene.idle(10);
        scene.overlay().showText(70).placeNearTarget().attachKeyFrame()
                .text(attachText)
                .pointAt(util.vector().blockSurface(MACHINE, Direction.UP));
        scene.idle(80);
        Selection drive = util.select().fromTo(2, 1, 0, 2, 1, 1);
        scene.world().showSection(drive, Direction.SOUTH);
        scene.idle(15);
        scene.world().setKineticSpeed(drive.add(util.select().position(MACHINE)), 64);
        scene.effects().indicateSuccess(MACHINE);
        scene.overlay().showText(60).placeNearTarget()
                .text("Its shaft runs through it, across the direction it faces")
                .pointAt(util.vector().centerOf(2, 1, 1));
        scene.idle(70);
    }

    private static void ventilator(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = start(builder, util, "oxygen_ventilator",
                "Filling rooms with oxygen using the Oxygen Ventilator", true);
        scene.overlay().showText(60).placeNearTarget().attachKeyFrame()
                .text("The Oxygen Ventilator works from a Fluid Tank holding oxygen")
                .pointAt(util.vector().topOf(TANK));
        scene.idle(70);
        attachAndDrive(scene, util, "Place it against a side of the tank. Its front faces away from the tank");
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE, "room", new AABB(0, 1, 0, 2, 3, 5), 90);
        scene.overlay().showText(90).placeNearTarget().attachKeyFrame()
                .text("While it turns, it fills the sealed space in front of it with oxygen, like Ad Astra's Oxygen Distributor")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.WEST));
        scene.idle(100);
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("The faster it turns, the more blocks it can fill: 24 for every RPM")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.WEST));
        scene.idle(90);
        scene.overlay().showText(90).placeNearTarget()
                .text("A space that is not sealed fills up to that number and wastes oxygen. Engineer's Goggles show it")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.WEST));
        scene.idle(100);
        scene.markAsFinished();
    }

    private static void charger(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = start(builder, util, "oxygen_charger",
                "Filling space suits and gas tanks using the Oxygen Charger", true);
        attachAndDrive(scene, util, "Place the Oxygen Charger against a Fluid Tank holding oxygen");
        ItemStack gasTank = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("ad_astra", "gas_tank")));
        scene.overlay().showControls(util.vector().blockSurface(MACHINE, Direction.WEST), Pointing.LEFT, 40)
                .rightClick().withItem(gasTank);
        scene.idle(10);
        scene.world().modifyBlockEntityNBT(util.select().position(MACHINE), ChargerBlockEntity.class,
                tag -> tag.put("Held", gasTank.save(scene.world().getHolderLookupProvider())));
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("Right-click it with a gas tank or a space suit to fill that item. An empty hand takes it back")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.WEST));
        scene.idle(90);
        scene.overlay().showText(70).placeNearTarget()
                .text("Funnels and hoppers can insert items, and take them out once they are full")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.UP));
        scene.idle(80);
        ItemStack suit = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("ad_astra", "space_suit")));
        scene.world().createEntity(level -> {
            ArmorStand stand = new ArmorStand(level, 0.5, 1, 2.5);
            stand.setYRot(-90);
            stand.yRotO = -90;
            stand.yBodyRot = -90;
            stand.setItemSlot(EquipmentSlot.CHEST, suit);
            return stand;
        });
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE, "zone", new AABB(0, 1, 1, 2, 4, 4), 100);
        scene.overlay().showText(100).placeNearTarget().attachKeyFrame()
                .text("It also fills what players and armor stands in the 3x3x3 blocks in front of it wear and hold")
                .pointAt(util.vector().centerOf(0, 2, 2));
        scene.idle(110);
        scene.overlay().showText(60).placeNearTarget()
                .text("It fills faster the faster it turns")
                .pointAt(util.vector().centerOf(2, 1, 1));
        scene.idle(70);
        scene.markAsFinished();
    }

    private static void separator(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = start(builder, util, "water_separator",
                "Making oxygen from water using the Water Separator", false);
        attachAndDrive(scene, util, "Place the Water Separator against an empty Fluid Tank");
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("Pipe water into any of its sides. 25 mB of water make 1 mB of oxygen")
                .pointAt(util.vector().blockSurface(MACHINE, Direction.WEST));
        scene.idle(60);
        for (int i = 0; i < 6; i++) {
            fillTank(scene, 1000);
            scene.idle(5);
        }
        scene.overlay().showText(80).placeNearTarget().attachKeyFrame()
                .text("The oxygen goes straight into the tank, ready for ventilators and chargers on the same tank")
                .pointAt(util.vector().topOf(TANK));
        scene.idle(90);
        scene.overlay().showText(90).placeNearTarget()
                .text("It makes 1 mB a tick for every 64 RPM. At 256 RPM that feeds one Oxygen Ventilator at full size")
                .pointAt(util.vector().centerOf(2, 1, 1));
        scene.idle(100);
        scene.markAsFinished();
    }
}

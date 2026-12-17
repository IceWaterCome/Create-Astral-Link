package io.github.icewatercome.astrallink;

import com.simibubi.create.api.stress.BlockStressValues;
import io.github.icewatercome.astrallink.furnace.BlowerBlock;
import io.github.icewatercome.astrallink.furnace.BlowerBlockEntity;
import io.github.icewatercome.astrallink.furnace.OvenBlock;
import io.github.icewatercome.astrallink.furnace.OvenBlockEntity;
import io.github.icewatercome.astrallink.furnace.OvenBrickBlock;
import io.github.icewatercome.astrallink.furnace.OvenKind;
import io.github.icewatercome.astrallink.furnace.OvenRecipe;
import io.github.icewatercome.astrallink.furnace.OvenStructures;
import io.github.icewatercome.astrallink.oxygen.ChargerBlock;
import io.github.icewatercome.astrallink.oxygen.ChargerBlockEntity;
import io.github.icewatercome.astrallink.oxygen.SeparatorBlockEntity;
import io.github.icewatercome.astrallink.oxygen.TankAttachmentBlock;
import io.github.icewatercome.astrallink.oxygen.VentilatorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Blocks, items, fluids, block entities and recipe types of the mod. */
public final class ModContent {
    private static final String ID = CreateAstralLink.MOD_ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    /** What the creative tab shows, in order. */
    private static final List<ItemLike> TAB_ITEMS = new ArrayList<>();

    /** Stress impact in SU per RPM. */
    public static final double VENTILATOR_IMPACT = 8;
    public static final double CHARGER_IMPACT = 4;
    public static final double SEPARATOR_IMPACT = 4;
    /** Of the first blower of a furnace; the second takes twice, the third four times as much. */
    public static final double BLOWER_IMPACT = 8;

    public static final DeferredBlock<TankAttachmentBlock<VentilatorBlockEntity>> VENTILATOR =
            block("oxygen_ventilator", () -> new TankAttachmentBlock<>(properties(),
                    VentilatorBlockEntity.class, () -> ModContent.VENTILATOR_BE.get()));
    public static final DeferredBlock<ChargerBlock> CHARGER =
            block("oxygen_charger", () -> new ChargerBlock(properties()));
    public static final DeferredBlock<TankAttachmentBlock<SeparatorBlockEntity>> SEPARATOR =
            block("water_separator", () -> new TankAttachmentBlock<>(properties(),
                    SeparatorBlockEntity.class, () -> ModContent.SEPARATOR_BE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VentilatorBlockEntity>> VENTILATOR_BE =
            BLOCK_ENTITIES.register("oxygen_ventilator", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new VentilatorBlockEntity(ModContent.VENTILATOR_BE.get(), pos, state),
                    VENTILATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargerBlockEntity>> CHARGER_BE =
            BLOCK_ENTITIES.register("oxygen_charger", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ChargerBlockEntity(ModContent.CHARGER_BE.get(), pos, state),
                    CHARGER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeparatorBlockEntity>> SEPARATOR_BE =
            BLOCK_ENTITIES.register("water_separator", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new SeparatorBlockEntity(ModContent.SEPARATOR_BE.get(), pos, state),
                    SEPARATOR.get()).build(null));

    // ---- coke oven and blast furnace

    public static final DeferredBlock<OvenBrickBlock> COKE_OVEN_BRICKS =
            block("coke_oven_bricks", () -> new OvenBrickBlock(brickProperties(MapColor.SAND)));
    public static final DeferredBlock<OvenBlock> COKE_OVEN =
            block("coke_oven", () -> new OvenBlock(controllerProperties(MapColor.SAND), OvenKind.COKE_OVEN));
    public static final DeferredBlock<OvenBrickBlock> BLAST_BRICKS =
            block("blast_bricks", () -> new OvenBrickBlock(brickProperties(MapColor.NETHER)));
    public static final DeferredBlock<OvenBlock> BLAST_FURNACE =
            block("blast_furnace", () -> new OvenBlock(controllerProperties(MapColor.NETHER), OvenKind.BLAST_FURNACE));
    public static final DeferredBlock<BlowerBlock> BLOWER =
            block("blast_furnace_blower", () -> new BlowerBlock(brickProperties(MapColor.NETHER)));
    public static final DeferredBlock<Block> COAL_COKE_BLOCK =
            block("coal_coke_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops().strength(5.0f, 6.0f)));
    public static final DeferredItem<Item> COAL_COKE = item("coal_coke", () -> new Item(new Item.Properties()));
    /** Crushed coal coke; mixed with clay and water it becomes the mortar of blast bricks. */
    public static final DeferredItem<Item> COAL_COKE_DUST =
            item("coal_coke_dust", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> REFRACTORY_MORTAR =
            item("refractory_mortar", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OvenBlockEntity>> OVEN_BE =
            BLOCK_ENTITIES.register("oven", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new OvenBlockEntity(ModContent.OVEN_BE.get(), pos, state),
                    COKE_OVEN.get(), BLAST_FURNACE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlowerBlockEntity>> BLOWER_BE =
            BLOCK_ENTITIES.register("blast_furnace_blower", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new BlowerBlockEntity(ModContent.BLOWER_BE.get(), pos, state),
                    BLOWER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlockEntity>> OVEN_BRICK_BE =
            BLOCK_ENTITIES.register("oven_brick", () -> BlockEntityType.Builder.of(
                    (pos, state) -> ((OvenBrickBlock) state.getBlock()).newBlockEntity(pos, state),
                    COKE_OVEN_BRICKS.get(), BLAST_BRICKS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<OvenRecipe>> COKE_OVEN_RECIPE =
            recipeType(OvenKind.COKE_OVEN);
    public static final DeferredHolder<RecipeType<?>, RecipeType<OvenRecipe>> BLAST_FURNACE_RECIPE =
            recipeType(OvenKind.BLAST_FURNACE);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OvenRecipe>> COKE_OVEN_SERIALIZER =
            RECIPE_SERIALIZERS.register(OvenKind.COKE_OVEN.id(), () -> new OvenRecipe.Serializer(OvenKind.COKE_OVEN));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OvenRecipe>> BLAST_FURNACE_SERIALIZER =
            RECIPE_SERIALIZERS.register(OvenKind.BLAST_FURNACE.id(),
                    () -> new OvenRecipe.Serializer(OvenKind.BLAST_FURNACE));

    // ---- creosote, the coke oven's by-product

    public static final DeferredHolder<FluidType, FluidType> CREOSOTE_TYPE = FLUID_TYPES.register("creosote",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid." + ID + ".creosote").density(1100).viscosity(2000)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CREOSOTE =
            FLUIDS.register("creosote", () -> new BaseFlowingFluid.Source(creosoteProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CREOSOTE =
            FLUIDS.register("flowing_creosote", () -> new BaseFlowingFluid.Flowing(creosoteProperties()));
    public static final DeferredBlock<LiquidBlock> CREOSOTE_BLOCK = BLOCKS.register("creosote",
            () -> new LiquidBlock(CREOSOTE.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .replaceable().noCollission().strength(100.0f).pushReaction(PushReaction.DESTROY)
                    .noLootTable().liquid()));
    public static final DeferredItem<BucketItem> CREOSOTE_BUCKET = item("creosote_bucket",
            () -> new BucketItem(CREOSOTE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + ID))
                .icon(() -> VENTILATOR.asItem().getDefaultInstance())
                .displayItems((parameters, output) -> TAB_ITEMS.forEach(output::accept))
                .build());
    }

    private ModContent() {}

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                .strength(3.0f, 6.0f).sound(SoundType.COPPER).noOcclusion();
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Supplier<T> supplier) {
        DeferredBlock<T> block = BLOCKS.register(name, supplier);
        ITEMS.registerSimpleBlockItem(block);
        TAB_ITEMS.add(block);
        return block;
    }

    private static <T extends Item> DeferredItem<T> item(String name, Supplier<T> supplier) {
        DeferredItem<T> item = ITEMS.register(name, supplier);
        TAB_ITEMS.add(item);
        return item;
    }

    private static BlockBehaviour.Properties brickProperties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).requiresCorrectToolForDrops()
                .strength(2.0f, 6.0f).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties controllerProperties(MapColor color) {
        return brickProperties(color).lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0);
    }

    private static DeferredHolder<RecipeType<?>, RecipeType<OvenRecipe>> recipeType(OvenKind kind) {
        return RECIPE_TYPES.register(kind.id(), () -> RecipeType.simple(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID, kind.id())));
    }

    private static BaseFlowingFluid.Properties creosoteProperties() {
        return new BaseFlowingFluid.Properties(CREOSOTE_TYPE, CREOSOTE, FLOWING_CREOSOTE)
                .bucket(CREOSOTE_BUCKET).block(CREOSOTE_BLOCK).tickRate(15).slopeFindDistance(3)
                .levelDecreasePerBlock(2);
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(ModContent::registerCapabilities);
        modBus.addListener(ModContent::commonSetup);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHARGER_BE.get(),
                (be, side) -> be.itemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SEPARATOR_BE.get(),
                (be, side) -> be.waterHandler(side));
        // The controller and, through it, every brick of a complete structure
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, OVEN_BE.get(),
                (be, side) -> be.isFormed() ? be.itemHandler() : null);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, OVEN_BE.get(),
                (be, side) -> be.isFormed() ? be.fluidHandler() : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, OVEN_BRICK_BE.get(), (be, side) -> {
            OvenBlockEntity oven = OvenStructures.controllerOf(be.getLevel(), be.getBlockPos());
            return oven == null ? null : oven.itemHandler();
        });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, OVEN_BRICK_BE.get(), (be, side) -> {
            OvenBlockEntity oven = OvenStructures.controllerOf(be.getLevel(), be.getBlockPos());
            return oven == null ? null : oven.fluidHandler();
        });
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(VENTILATOR.get(), () -> VENTILATOR_IMPACT);
            BlockStressValues.IMPACTS.register(CHARGER.get(), () -> CHARGER_IMPACT);
            BlockStressValues.IMPACTS.register(SEPARATOR.get(), () -> SEPARATOR_IMPACT);
            BlockStressValues.IMPACTS.register(BLOWER.get(), () -> BLOWER_IMPACT);
        });
    }
}

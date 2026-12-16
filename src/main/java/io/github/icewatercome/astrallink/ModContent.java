package io.github.icewatercome.astrallink;

import com.simibubi.create.api.stress.BlockStressValues;
import io.github.icewatercome.astrallink.oxygen.ChargerBlock;
import io.github.icewatercome.astrallink.oxygen.ChargerBlockEntity;
import io.github.icewatercome.astrallink.oxygen.SeparatorBlockEntity;
import io.github.icewatercome.astrallink.oxygen.TankAttachmentBlock;
import io.github.icewatercome.astrallink.oxygen.VentilatorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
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

/** Blocks, items and block entities of the oxygen machines. */
public final class ModContent {
    private static final String ID = CreateAstralLink.MOD_ID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final List<DeferredBlock<?>> ALL_BLOCKS = new ArrayList<>();

    /** Stress impact in SU per RPM. */
    public static final double VENTILATOR_IMPACT = 8;
    public static final double CHARGER_IMPACT = 4;
    public static final double SEPARATOR_IMPACT = 4;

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

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + ID))
                .icon(() -> VENTILATOR.asItem().getDefaultInstance())
                .displayItems((parameters, output) -> ALL_BLOCKS.forEach(b -> output.accept(b.asItem())))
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
        ALL_BLOCKS.add(block);
        return block;
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        modBus.addListener(ModContent::registerCapabilities);
        modBus.addListener(ModContent::commonSetup);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHARGER_BE.get(),
                (be, side) -> be.itemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SEPARATOR_BE.get(),
                (be, side) -> be.waterHandler(side));
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(VENTILATOR.get(), () -> VENTILATOR_IMPACT);
            BlockStressValues.IMPACTS.register(CHARGER.get(), () -> CHARGER_IMPACT);
            BlockStressValues.IMPACTS.register(SEPARATOR.get(), () -> SEPARATOR_IMPACT);
        });
    }
}

package io.github.icewatercome.astrallink.oxygen;

import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.icewatercome.astrallink.CreateAstralLink;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Base of the machines that sit on a Create fluid tank and work with the fluid in it. */
public abstract class TankAttachmentBlockEntity extends KineticBlockEntity {
    protected static final String LANG = CreateAstralLink.MOD_ID + ".goggles.";

    protected TankAttachmentBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The direction away from the tank. */
    public Direction facing() {
        return getBlockState().getValue(DirectionalKineticBlock.FACING);
    }

    /** The fluid tank this machine sits on, or null if there is none. */
    @Nullable
    protected IFluidHandler tank() {
        if (level == null) {
            return null;
        }
        BlockPos tankPos = worldPosition.relative(facing().getOpposite());
        if (!level.isLoaded(tankPos) || !FluidTankBlock.isTank(level.getBlockState(tankPos))) {
            return null;
        }
        return level.getCapability(Capabilities.FluidHandler.BLOCK, tankPos, facing());
    }

    /** Spreads periodic work of machines at different positions over different ticks. */
    protected long staggeredTime() {
        return level.getGameTime() + (worldPosition.asLong() & 0xFFFF);
    }

    protected static void addHeader(List<Component> tooltip, String key) {
        if (!tooltip.isEmpty()) {
            tooltip.add(Component.empty());
        }
        tooltip.add(Component.literal("    ").append(Component.translatable(LANG + key)));
    }

    protected static void addLine(List<Component> tooltip, ChatFormatting color, String key, Object... args) {
        MutableComponent line = Component.translatable(LANG + key, args).withStyle(color);
        tooltip.add(Component.literal("     ").append(line));
    }
}

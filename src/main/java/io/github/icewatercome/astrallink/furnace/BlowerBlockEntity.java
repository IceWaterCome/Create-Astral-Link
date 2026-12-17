package io.github.icewatercome.astrallink.furnace;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block entity of a blast furnace blower. Its furnace gives it a rank: the first blower of a
 * furnace has rank 0, the second 1, the third 2, and every rank doubles the stress the blower
 * puts on its network. A blower outside a working furnace has rank 0.
 */
public class BlowerBlockEntity extends KineticBlockEntity {
    private int rank;

    public BlowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Set by the furnace's controller. */
    void setRank(int rank) {
        if (this.rank == rank) {
            return;
        }
        this.rank = rank;
        if (hasNetwork()) {
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
        }
        notifyUpdate();
    }

    @Override
    public float calculateStressApplied() {
        float impact = super.calculateStressApplied() * (1 << rank);
        lastStressApplied = impact;
        return impact;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Rank", rank);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        rank = Math.clamp(tag.getInt("Rank"), 0, OvenBlockEntity.MAX_BLOWERS - 1);
        super.read(tag, registries, clientPacket);
    }
}

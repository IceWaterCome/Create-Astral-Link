package io.github.icewatercome.astrallink.client;

import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import io.github.icewatercome.astrallink.furnace.OvenKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Connected textures of the brick structures: the bricks, the controller and the blower of one
 * kind join into one wall with a single frame around it. A coke oven's wall also joins Create
 * fluid tanks, as one of them is part of the structure: the frame is left open towards them.
 */
public class OvenCTBehaviour extends SimpleCTBehaviour {
    private final OvenKind kind;

    public OvenCTBehaviour(CTSpriteShiftEntry shift, OvenKind kind) {
        super(shift);
        this.kind = kind;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
            BlockPos otherPos, Direction face) {
        if (isBeingBlocked(state, reader, pos, otherPos, face)) {
            return false;
        }
        return kind.isFamily(other) || kind == OvenKind.COKE_OVEN && FluidTankBlock.isTank(other);
    }
}

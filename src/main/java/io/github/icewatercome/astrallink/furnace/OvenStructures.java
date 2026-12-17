package io.github.icewatercome.astrallink.furnace;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Remembers, on the server, which controller every brick of a complete structure belongs to, so
 * that funnels, hoppers and pipes on any brick reach the controller's inventory without a search.
 */
public final class OvenStructures {
    private static final Map<Level, Long2ObjectMap<BlockPos>> CLAIMS = new WeakHashMap<>();

    private OvenStructures() {}

    /** The working controller that owns the brick at this place, or null. */
    @Nullable
    public static OvenBlockEntity controllerOf(Level level, BlockPos brick) {
        Long2ObjectMap<BlockPos> claims = CLAIMS.get(level);
        BlockPos controller = claims == null ? null : claims.get(brick.asLong());
        if (controller == null || !level.isLoaded(controller)) {
            return null;
        }
        return level.getBlockEntity(controller) instanceof OvenBlockEntity oven && oven.isFormed() ? oven : null;
    }

    /** Whether no other working controller owns the brick. */
    static boolean isFree(Level level, BlockPos controller, BlockPos brick) {
        OvenBlockEntity owner = controllerOf(level, brick);
        return owner == null || owner.getBlockPos().equals(controller);
    }

    /** Claims the bricks for a controller; fails if another working controller owns one of them. */
    static boolean claim(Level level, BlockPos controller, List<BlockPos> bricks) {
        Long2ObjectMap<BlockPos> claims = CLAIMS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
        for (BlockPos brick : bricks) {
            BlockPos owner = claims.get(brick.asLong());
            if (owner != null && !owner.equals(controller) && controllerOf(level, brick) != null) {
                return false;
            }
        }
        for (BlockPos brick : bricks) {
            claims.put(brick.asLong(), controller);
        }
        return true;
    }

    static void release(Level level, BlockPos controller, List<BlockPos> bricks) {
        Long2ObjectMap<BlockPos> claims = CLAIMS.get(level);
        if (claims == null) {
            return;
        }
        for (BlockPos brick : bricks) {
            if (controller.equals(claims.get(brick.asLong()))) {
                claims.remove(brick.asLong());
            }
        }
    }
}

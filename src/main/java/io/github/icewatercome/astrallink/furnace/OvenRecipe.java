package io.github.icewatercome.astrallink.furnace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A recipe of the coke oven or the blast furnace: one item of each ingredient becomes the result
 * and, optionally, some fluid after {@code time} ticks. The order of the ingredients decides which
 * input slot an item goes into, so recipes of one kind should name the same sort of thing first
 * (the blast furnace: the metal first, the coke second).
 *
 * <pre>{@code
 * {"type": "create_astral_link:coke_oven", "ingredients": [{"item": "minecraft:coal"}],
 *  "result": {"id": "create_astral_link:coal_coke"},
 *  "fluid": {"id": "create_astral_link:creosote", "amount": 250}, "time": 400}
 * }</pre>
 */
public class OvenRecipe implements Recipe<OvenRecipe.Input> {
    /** The stacks in the input slots of an oven. */
    public record Input(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }
    }

    private final OvenKind kind;
    private final List<Ingredient> ingredients;
    private final ItemStack result;
    private final FluidStack fluid;
    private final int time;

    public OvenRecipe(OvenKind kind, List<Ingredient> ingredients, ItemStack result, FluidStack fluid, int time) {
        this.kind = kind;
        this.ingredients = List.copyOf(ingredients);
        this.result = result;
        this.fluid = fluid;
        this.time = Math.max(1, time);
    }

    public List<Ingredient> ingredients() {
        return ingredients;
    }

    public ItemStack result() {
        return result;
    }

    /** The fluid made along with the result; may be empty. */
    public FluidStack fluid() {
        return fluid;
    }

    public int time() {
        return time;
    }

    /**
     * Finds a different input slot for every ingredient.
     *
     * @return the slot of each ingredient, or null if the input does not match
     */
    @Nullable
    public int[] assign(Input input) {
        int[] slots = new int[ingredients.size()];
        return assign(input, 0, slots, 0) ? slots : null;
    }

    private boolean assign(Input input, int index, int[] slots, int usedMask) {
        if (index == ingredients.size()) {
            return true;
        }
        for (int slot = 0; slot < input.size(); slot++) {
            if ((usedMask & 1 << slot) == 0 && ingredients.get(index).test(input.getItem(slot))) {
                slots[index] = slot;
                if (assign(input, index + 1, slots, usedMask | 1 << slot)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean matches(Input input, Level level) {
        return assign(input) != null;
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.copyOf(ingredients);
    }

    /** Keeps the recipe out of the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return kind.serializer();
    }

    @Override
    public RecipeType<?> getType() {
        return kind.recipeType();
    }

    /** The serializer of one kind of oven; the JSON and network forms are the same for both kinds. */
    public static final class Serializer implements RecipeSerializer<OvenRecipe> {
        private final MapCodec<OvenRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, OvenRecipe> streamCodec;

        public Serializer(OvenKind kind) {
            codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Ingredient.CODEC_NONEMPTY.listOf(1, kind.inputSlots()).fieldOf("ingredients")
                            .forGetter(OvenRecipe::ingredients),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(OvenRecipe::result),
                    FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid", FluidStack.EMPTY).forGetter(OvenRecipe::fluid),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("time", 400).forGetter(OvenRecipe::time)
            ).apply(instance, (ingredients, result, fluid, time) ->
                    new OvenRecipe(kind, ingredients, result, fluid, time)));
            streamCodec = StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), OvenRecipe::ingredients,
                    ItemStack.STREAM_CODEC, OvenRecipe::result,
                    FluidStack.OPTIONAL_STREAM_CODEC, OvenRecipe::fluid,
                    ByteBufCodecs.VAR_INT, OvenRecipe::time,
                    (ingredients, result, fluid, time) -> new OvenRecipe(kind, ingredients, result, fluid, time));
        }

        @Override
        public MapCodec<OvenRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, OvenRecipe> streamCodec() {
            return streamCodec;
        }
    }
}

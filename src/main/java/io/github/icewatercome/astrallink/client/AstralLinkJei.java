package io.github.icewatercome.astrallink.client;

import io.github.icewatercome.astrallink.CreateAstralLink;
import io.github.icewatercome.astrallink.ModContent;
import io.github.icewatercome.astrallink.furnace.OvenKind;
import io.github.icewatercome.astrallink.furnace.OvenRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

/** Shows the coke oven and blast furnace recipes in JEI. Only loaded when JEI is installed. */
@JeiPlugin
public final class AstralLinkJei implements IModPlugin {
    private static final RecipeType<OvenRecipe> COKE_OVEN =
            RecipeType.create(CreateAstralLink.MOD_ID, OvenKind.COKE_OVEN.id(), OvenRecipe.class);
    private static final RecipeType<OvenRecipe> BLAST_FURNACE =
            RecipeType.create(CreateAstralLink.MOD_ID, OvenKind.BLAST_FURNACE.id(), OvenRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CreateAstralLink.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new Category(gui, COKE_OVEN, OvenKind.COKE_OVEN, ModContent.COKE_OVEN.get()),
                new Category(gui, BLAST_FURNACE, OvenKind.BLAST_FURNACE, ModContent.BLAST_FURNACE.get()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        addRecipes(registration, COKE_OVEN, OvenKind.COKE_OVEN);
        addRecipes(registration, BLAST_FURNACE, OvenKind.BLAST_FURNACE);
    }

    private static void addRecipes(IRecipeRegistration registration, RecipeType<OvenRecipe> type, OvenKind kind) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        registration.addRecipes(type, Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(kind.recipeType()).stream().map(RecipeHolder::value).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModContent.COKE_OVEN.get()), COKE_OVEN);
        registration.addRecipeCatalyst(new ItemStack(ModContent.BLAST_FURNACE.get()), BLAST_FURNACE);
    }

    /** Inputs, an arrow with the time under it, the product and, if there is one, the fluid. */
    private static final class Category implements IRecipeCategory<OvenRecipe> {
        private final RecipeType<OvenRecipe> type;
        private final OvenKind kind;
        private final IDrawable icon;
        private final IDrawable arrow;

        Category(IGuiHelper gui, RecipeType<OvenRecipe> type, OvenKind kind, Block controller) {
            this.type = type;
            this.kind = kind;
            icon = gui.createDrawableItemStack(new ItemStack(controller));
            arrow = gui.createAnimatedRecipeArrow(100);
        }

        @Override
        public RecipeType<OvenRecipe> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable(CreateAstralLink.MOD_ID + ".jei." + kind.id());
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return 126;
        }

        @Override
        public int getHeight() {
            return 36;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, OvenRecipe recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.ingredients().size(); i++) {
                builder.addInputSlot(1 + i * 18, 5).setStandardSlotBackground()
                        .addIngredients(recipe.ingredients().get(i));
            }
            builder.addOutputSlot(77, 5).setOutputSlotBackground().addItemStack(recipe.result());
            if (!recipe.fluid().isEmpty()) {
                builder.addOutputSlot(105, 5).setStandardSlotBackground()
                        .addFluidStack(recipe.fluid().getFluid(), recipe.fluid().getAmount());
            }
        }

        @Override
        public void draw(OvenRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                double mouseY) {
            arrow.draw(graphics, 44, 5);
            Component time = Component.translatable(CreateAstralLink.MOD_ID + ".jei.seconds", recipe.time() / 20);
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, time, 56 - font.width(time) / 2, 26, 0xFF808080, false);
        }
    }
}

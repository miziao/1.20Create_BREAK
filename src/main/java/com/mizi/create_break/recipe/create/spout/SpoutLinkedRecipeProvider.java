package com.mizi.create_break.recipe.create.spout;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidHandlers;
import com.simibubi.create.content.fluids.spout.FillingBySpout;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:spout",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:spout_filling"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "create:spout_filling",
                recipeClass = "com.simibubi.create.content.fluids.transfer.FillingRecipe"
        )
)
public class SpoutLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation SPOUT_ID = Objects.requireNonNull(ResourceLocation.tryBuild("create", "spout"));

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return SPOUT_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (BreakTableItemSource itemSource : collectInputSources(context, linkedStorage)) {
            ItemStack input = getStack(context, linkedStorage, itemSource);

            for (SpoutFillMatch match : findFillMatches(context, itemSource, input)) {
                if (!match.result().isItemEnabled(context.level().enabledFeatures())) {
                    continue;
                }

                Recipe<?> recipe = new SyntheticSpoutFillingRecipe(
                        syntheticRecipeId(input, match.fluidSource(), match.result()),
                        input,
                        match.result()
                );

                recipes.add(new SpoutFillingBreakTableRecipeOption(
                        recipe,
                        match.result(),
                        List.of(itemSource),
                        linkedStorage,
                        match.fluidSource()
                ));
            }
        }
    }

    private List<SpoutFillMatch> findFillMatches(
            BreakTableRecipeContext context,
            BreakTableItemSource itemSource,
            ItemStack input
    ) {
        List<SpoutFillMatch> matches = new ArrayList<>();
        int excludedSlot = itemSource.isCraftSlot() ? itemSource.slot() : -1;

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            if (slot == excludedSlot) {
                continue;
            }

            ItemStack fluidContainer = context.inputs().getItem(slot);
            if (fluidContainer.isEmpty()) {
                continue;
            }

            IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(fluidContainer)
                    .orElse(null);

            if (fluidHandler == null) {
                continue;
            }

            for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
                FluidStack stored = fluidHandler.getFluidInTank(tank).copy();

                if (stored.isEmpty()) {
                    continue;
                }

                int requiredAmount = FillingBySpout.getRequiredAmountForItem(
                        context.level(),
                        singleInputItem(input),
                        stored.copy()
                );

                if (requiredAmount <= 0 || stored.getAmount() < requiredAmount) {
                    continue;
                }

                FluidStack requested = stored.copy();
                requested.setAmount(requiredAmount);

                ItemStack result = simulateSpoutFill(context.level(), input, requested);
                if (result.isEmpty()) {
                    continue;
                }

                matches.add(new SpoutFillMatch(
                        new BreakTableFluidSource(slot, requested),
                        result
                ));
            }
        }

        return matches;
    }

    private List<BreakTableItemSource> collectInputSources(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        List<BreakTableItemSource> sources = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (!stack.isEmpty() && FillingBySpout.canItemBeFilled(context.level(), singleInputItem(stack))) {
                sources.add(BreakTableItemSource.craft(slot));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);
                if (!stack.isEmpty() && FillingBySpout.canItemBeFilled(context.level(), singleInputItem(stack))) {
                    sources.add(BreakTableItemSource.storage(slot));
                }
            }
        }

        return sources;
    }

    private ItemStack getStack(
            BreakTableRecipeContext context,
            Container linkedStorage,
            BreakTableItemSource source
    ) {
        if (source.isCraftSlot()) {
            return context.inputs().getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private ItemStack simulateSpoutFill(Level level, ItemStack input, FluidStack fluid) {
        int amount = fluid.getAmount();
        return FillingBySpout.fillItem(level, amount, singleInputItem(input), fluid.copy());
    }

    private ItemStack singleInputItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack input = stack.copy();
        input.setCount(1);
        return input;
    }

    private ResourceLocation syntheticRecipeId(
            ItemStack input,
            BreakTableFluidSource fluidSource,
            ItemStack result
    ) {
        FluidStack fluid = fluidSource.fluid();
        String signature = ForgeRegistries.ITEMS.getKey(input.getItem())
                + "|" + ForgeRegistries.FLUIDS.getKey(fluid.getFluid())
                + "|" + fluid.getTag()
                + "|" + ForgeRegistries.ITEMS.getKey(result.getItem())
                + "|" + result.getTag();

        return Objects.requireNonNull(ResourceLocation.tryBuild(
                "create_break",
                "spout_filling/" + Integer.toUnsignedString(signature.hashCode(), 16)
        ));
    }

    private record SpoutFillMatch(BreakTableFluidSource fluidSource, ItemStack result) {
        private SpoutFillMatch {
            result = result.copy();
        }
    }

    private static class SyntheticSpoutFillingRecipe implements Recipe<CraftingContainer> {
        private final ResourceLocation id;
        private final Ingredient input;
        private final ItemStack result;

        private SyntheticSpoutFillingRecipe(ResourceLocation id, ItemStack input, ItemStack result) {
            this.id = id;
            this.input = Ingredient.of(input);
            this.result = result.copy();
        }

        @Override
        public boolean matches(CraftingContainer container, Level level) {
            return false;
        }

        @Override
        public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
            return this.result.copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(RegistryAccess registryAccess) {
            return this.result.copy();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            return NonNullList.of(Ingredient.EMPTY, this.input);
        }

        @Override
        public ResourceLocation getId() {
            return this.id;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return RecipeSerializer.SHAPELESS_RECIPE;
        }

        @Override
        public RecipeType<?> getType() {
            return RecipeType.CRAFTING;
        }

        @Override
        public boolean isSpecial() {
            return true;
        }
    }
}

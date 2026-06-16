package com.mizi.create_break.menu;

import com.illusivesoulworks.polymorph.api.PolymorphApi;
import com.illusivesoulworks.polymorph.api.common.base.IRecipePair;
import com.illusivesoulworks.polymorph.api.common.capability.IPlayerRecipeData;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.network.FluidResultPreviewPayload;
import com.mizi.create_break.network.LinkedRecipeUpdatePayload;
import com.mizi.create_break.network.PacketHandler;
import com.mizi.create_break.recipe.*;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

public class BreakTableMenu extends RecipeBookMenu<CraftingContainer> {
    public static final int RESULT_SLOT = 0;
    public static final int FLUID_OUTPUT_SLOT = 1;

    public static final int CRAFT_SLOT_START = 2;
    public static final int CRAFT_SLOT_COUNT = 9;
    public static final int CRAFT_SLOT_END = CRAFT_SLOT_START + CRAFT_SLOT_COUNT;

    public static final int INV_SLOT_START = CRAFT_SLOT_END;
    public static final int INV_SLOT_END = INV_SLOT_START + 27;
    public static final int HOTBAR_SLOT_START = INV_SLOT_END;
    public static final int HOTBAR_SLOT_END = HOTBAR_SLOT_START + 9;

    private static final int MAX_BULK_CRAFTS = 64;
    private static final int MAX_FAST_BULK_CRAFTS = 4096;
    private static final int PENDING_JEI_TRANSFER_RECIPE_REFRESH_LIMIT = 80;
    private static final int MAX_EXHAUSTIVE_CRAFTING_INPUT_SEARCH_STACKS = 5;
    private static final String POLYMORPH_RECIPE_TAG = "CreateBreakPolymorphRecipe";
    private static final AbstractContainerMenu DUMMY_CRAFTING_MENU = new AbstractContainerMenu(null, -1) {
        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }
    };

    private int fluidResultPreviewId = -1;
    private int fluidResultPreviewAmount = 0;
    private FluidStack fluidResultPreview = FluidStack.EMPTY;
    private String lastRecipeInputSignature = "";
    private ResourceLocation pendingJeiTransferRecipeId;
    private int pendingJeiTransferRecipeRefreshes;

    private final CraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer resultSlots = new ResultContainer();
    private final SimpleContainer fluidOutputSlots = new SimpleContainer(1);
    private Container fluidOutputTargets;
    @Getter
    private int fluidOutputSlotErrorPulse = 0;

    private final ContainerLevelAccess access;
    private final Player player;
    private final List<BreakTableRecipeOption> matchingOptions = new ArrayList<>();
    private List<BreakTableLinkedRecipeDisplay> linkedRecipeDisplays = List.of();

    public BreakTableMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, ContainerLevelAccess.create(playerInventory.player.level(), extraData.readBlockPos()));
    }

    public BreakTableMenu(int containerId, Inventory playerInventory, BlockEntity blockEntity) {
        this(containerId, playerInventory, createAccess(blockEntity));
    }

    public BreakTableMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(MenuRegistry.BREAK_TABLE_MENU.get(), containerId);
        this.access = access;
        this.player = playerInventory.player;
        this.fluidOutputTargets = this.fluidOutputSlots;

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return BreakTableMenu.this.fluidResultPreviewId;
            }

            @Override
            public void set(int value) {
                BreakTableMenu.this.fluidResultPreviewId = value;
            }
        });

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return BreakTableMenu.this.fluidResultPreviewAmount;
            }

            @Override
            public void set(int value) {
                BreakTableMenu.this.fluidResultPreviewAmount = value;
            }
        });

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return BreakTableMenu.this.fluidOutputSlotErrorPulse;
            }

            @Override
            public void set(int value) {
                BreakTableMenu.this.fluidOutputSlotErrorPulse = value;
            }
        });

        this.addSlot(new BreakTableResultSlot(this.resultSlots, 0, 124, 35));
        this.addSlot(new BreakTableFluidOutputSlot(this.fluidOutputSlots, 0, 124, 57));

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 3; ++col) {
                this.addSlot(new Slot(this.craftSlots, col + row * 3, 30 + col * 18, 17 + row * 18));
            }
        }

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        this.access.execute(this::refreshRecipeOptions);
    }

    private static ContainerLevelAccess createAccess(BlockEntity blockEntity) {
        if (blockEntity == null) {
            return ContainerLevelAccess.NULL;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return ContainerLevelAccess.NULL;
        }
        return ContainerLevelAccess.create(level, blockEntity.getBlockPos());
    }

    private String buildRecipeInputSignature(Level level, BlockPos tablePos) {
        return buildRecipeInputSignature(
                BreakTableLinkedStorages.findFirst(level, tablePos).orElse(null)
        );
    }

    private String buildRecipeInputSignature(Container linkedStorage) {
        StringBuilder builder = new StringBuilder();

        appendContainerSignature(builder, "craft", this.craftSlots);
        appendContainerSignature(builder, "fluid_output", this.fluidOutputSlots);

        if (linkedStorage != null) {
            appendContainerSignature(builder, "storage", linkedStorage);
        }

        return builder.toString();
    }

    private void appendContainerSignature(StringBuilder builder, String name, Container container) {
        builder.append(name).append('[');

        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);

            if (stack.isEmpty()) {
                continue;
            }

            builder.append(slot)
                    .append('=')
                    .append(ForgeRegistries.ITEMS.getKey(stack.getItem()))
                    .append('x')
                    .append(stack.getCount());

            if (stack.hasTag()) {
                builder.append(stack.getTag());
            }

            builder.append(';');
        }

        builder.append(']');
    }

    private Optional<List<BreakTableItemSource>> findIngredientSources(CraftingRecipe recipe, Container linkedStorage) {
        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted(Comparator.comparingInt(ingredient -> countCandidateSources(ingredient, linkedStorage)))
                .toList();

        if (ingredients.isEmpty()) {
            return Optional.empty();
        }

        AvailableIngredientPool pool = createAvailableIngredientPool(linkedStorage);

        List<BreakTableItemSource> ingredientSources = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            ingredientSources.add(null);
        }

        return assignIngredientSource(ingredients, pool, ingredientSources, 0)
                ? Optional.of(ingredientSources)
                : Optional.empty();
    }

    private int countCandidateSources(Ingredient ingredient, Container linkedStorage) {
        int candidates = 0;

        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = this.craftSlots.getItem(slot);

            if (!stack.isEmpty() && ingredient.test(stack)) {
                candidates++;
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!stack.isEmpty() && ingredient.test(stack)) {
                    candidates++;
                }
            }
        }

        return candidates;
    }

    private AvailableIngredientPool createAvailableIngredientPool(Container linkedStorage) {
        List<BreakTableItemSource> sources = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = this.craftSlots.getItem(slot);

            if (stack.isEmpty()) {
                continue;
            }

            sources.add(BreakTableItemSource.craft(slot));
            counts.add(stack.getCount());
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (stack.isEmpty()) {
                    continue;
                }

                sources.add(BreakTableItemSource.storage(slot));
                counts.add(stack.getCount());
            }
        }

        return new AvailableIngredientPool(sources, counts, linkedStorage);
    }

    private boolean assignIngredientSource(
            List<Ingredient> ingredients,
            AvailableIngredientPool pool,
            List<BreakTableItemSource> ingredientSources,
            int index
    ) {
        if (index >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(index);

        for (int i = 0; i < pool.sources.size(); i++) {
            if (pool.counts.get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources.get(i);
            ItemStack stack = getStackForSource(source, pool.linkedStorage);

            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            pool.counts.set(i, pool.counts.get(i) - 1);
            ingredientSources.set(index, source);

            if (assignIngredientSource(ingredients, pool, ingredientSources, index + 1)) {
                return true;
            }

            pool.counts.set(i, pool.counts.get(i) + 1);
            ingredientSources.set(index, null);
        }

        return false;
    }

    private ItemStack getStackForSource(BreakTableItemSource source, Container linkedStorage) {
        if (source.isCraftSlot()) {
            return this.craftSlots.getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private ItemStack getStackForSource(BreakTableItemSource source) {
        if (source.isCraftSlot()) {
            return this.craftSlots.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private static class AvailableIngredientPool {
        private final List<BreakTableItemSource> sources;
        private final List<Integer> counts;
        private final Container linkedStorage;

        private AvailableIngredientPool(List<BreakTableItemSource> sources, List<Integer> counts, Container linkedStorage) {
            this.sources = sources;
            this.counts = counts;
            this.linkedStorage = linkedStorage;
        }
    }


    @Override
    public void slotsChanged(Container container) {
        this.access.execute(this::refreshRecipeOptions);
    }

    @Override
    public void broadcastChanges() {
        if (!this.player.level().isClientSide) {
            this.access.execute((level, tablePos) -> {
                String currentSignature = buildRecipeInputSignature(level, tablePos);
                if (!currentSignature.equals(this.lastRecipeInputSignature)) {
                    refreshRecipeOptions(level, tablePos);
                }
            });
        }

        super.broadcastChanges();
    }

    private void refreshRecipeOptions(Level level, BlockPos tablePos) {
        if (level.isClientSide) {
            return;
        }

        Optional<Container> linkedStorage = BreakTableLinkedStorages.findFirst(level, tablePos);

        this.lastRecipeInputSignature = buildRecipeInputSignature(linkedStorage.orElse(null));
        ResourceLocation selectedRecipeId = getSelectedRecipeId();

        this.matchingOptions.clear();

        this.fluidOutputTargets = createFluidOutputTargets(linkedStorage.orElse(null));

        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            Optional<List<BreakTableItemSource>> ingredientSources = findIngredientSources(recipe, linkedStorage.orElse(null));

            if (ingredientSources.isEmpty()) {
                continue;
            }

            ItemStack result = assembleCraftingResult(level, recipe, ingredientSources.get(), linkedStorage.orElse(null));

            addRecipeOption(level, new BreakTableRecipeOption(
                    recipe,
                    result,
                    ingredientSources.get(),
                    linkedStorage.orElse(null)
            ));
        }

        List<BreakTableRecipeOption> linkedOptions = new ArrayList<>();
        BreakTableLinkedRecipeProviders.collect(
                level,
                tablePos,
                this.craftSlots,
                linkedStorage.orElse(null),
                linkedOptions
        );
        linkedOptions.forEach(option -> addRecipeOption(level, option));

        this.matchingOptions.sort(Comparator
                .comparing((BreakTableRecipeOption option) -> !option.isFluidOnlyResult())
                .thenComparing(this::recipeSortKey)
                .thenComparingInt(this::getRecipeMaterialCost)
                .thenComparing(this::isVanillaCraftingRecipe)
                .thenComparing(option -> option.recipe().getId().toString()));

        if (!restorePendingJeiTransferRecipeIfAvailable(true)) {
            restoreSelectedRecipeIfStillAvailable(selectedRecipeId);
        }

        syncPolymorphRecipes();
        syncLinkedRecipeDisplays(level, tablePos);
        updateResultSlot(level);
    }

    private ItemStack assembleCraftingResult(
            Level level,
            CraftingRecipe recipe,
            List<BreakTableItemSource> ingredientSources,
            Container linkedStorage
    ) {
        Optional<ItemStack> simulatedResult = assembleFromSimulatedInputs(level, recipe, ingredientSources, linkedStorage);
        if (simulatedResult.isPresent()) {
            return simulatedResult.get();
        }

        ItemStack result = recipe.assemble(this.craftSlots, level.registryAccess());
        if (!result.isEmpty()) {
            return result;
        }

        return recipe.getResultItem(level.registryAccess()).copy();
    }

    private Optional<ItemStack> assembleFromSimulatedInputs(
            Level level,
            CraftingRecipe recipe,
            List<BreakTableItemSource> ingredientSources,
            Container linkedStorage
    ) {
        List<ItemStack> sourceStacks = getSourceStacks(ingredientSources, linkedStorage);

        if (sourceStacks.isEmpty()) {
            return Optional.empty();
        }

        if (recipe instanceof ShapedRecipe shapedRecipe) {
            Optional<CraftingContainer> shapedInputs = createShapedCraftingInputs(shapedRecipe, sourceStacks);
            if (shapedInputs.isPresent()) {
                Optional<ItemStack> result = assembleIfMatches(level, recipe, shapedInputs.get());
                if (result.isPresent()) {
                    return result;
                }
            }

            return Optional.empty();
        }

        CraftingContainer compactInputs = createCompactCraftingInputs(sourceStacks);
        Optional<ItemStack> result = assembleIfMatches(level, recipe, compactInputs);
        if (result.isPresent()) {
            return result;
        }

        if (sourceStacks.size() > MAX_EXHAUSTIVE_CRAFTING_INPUT_SEARCH_STACKS) {
            return Optional.empty();
        }

        return findMatchingCraftingInputs(level, recipe, sourceStacks)
                .flatMap(inputs -> assembleIfMatches(level, recipe, inputs));
    }

    private List<ItemStack> getSourceStacks(List<BreakTableItemSource> sources, Container linkedStorage) {
        List<ItemStack> stacks = new ArrayList<>();

        for (BreakTableItemSource source : sources) {
            ItemStack stack = getStackForSource(source, linkedStorage);
            if (stack.isEmpty()) {
                return List.of();
            }

            ItemStack copy = stack.copy();
            copy.setCount(1);
            stacks.add(copy);
        }

        return stacks;
    }

    private Optional<CraftingContainer> createShapedCraftingInputs(ShapedRecipe recipe, List<ItemStack> sourceStacks) {
        int width = recipe.getWidth();
        int height = recipe.getHeight();

        if (width <= 0 || height <= 0 || width > getGridWidth() || height > getGridHeight()) {
            return Optional.empty();
        }

        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .toList();

        if (ingredients.size() != sourceStacks.size()) {
            return Optional.empty();
        }

        List<ItemStack> assignedStacks = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            assignedStacks.add(ItemStack.EMPTY);
        }

        boolean[] usedStacks = new boolean[sourceStacks.size()];
        if (!assignStacksToIngredients(ingredients, sourceStacks, usedStacks, assignedStacks, 0)) {
            return Optional.empty();
        }

        CraftingContainer inputs = createEmptyCraftingInputs();
        int assignedIndex = 0;
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                Ingredient ingredient = recipe.getIngredients().get(col + row * width);
                if (ingredient.isEmpty()) {
                    continue;
                }

                inputs.setItem(col + row * getGridWidth(), assignedStacks.get(assignedIndex++).copy());
            }
        }

        return Optional.of(inputs);
    }

    private boolean assignStacksToIngredients(
            List<Ingredient> ingredients,
            List<ItemStack> sourceStacks,
            boolean[] usedStacks,
            List<ItemStack> assignedStacks,
            int ingredientIndex
    ) {
        if (ingredientIndex >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(ingredientIndex);
        for (int stackIndex = 0; stackIndex < sourceStacks.size(); stackIndex++) {
            if (usedStacks[stackIndex]) {
                continue;
            }

            ItemStack stack = sourceStacks.get(stackIndex);
            if (!ingredient.test(stack)) {
                continue;
            }

            usedStacks[stackIndex] = true;
            assignedStacks.set(ingredientIndex, stack);

            if (assignStacksToIngredients(ingredients, sourceStacks, usedStacks, assignedStacks, ingredientIndex + 1)) {
                return true;
            }

            usedStacks[stackIndex] = false;
            assignedStacks.set(ingredientIndex, ItemStack.EMPTY);
        }

        return false;
    }

    private CraftingContainer createCompactCraftingInputs(List<ItemStack> sourceStacks) {
        CraftingContainer inputs = createEmptyCraftingInputs();

        for (int slot = 0; slot < sourceStacks.size() && slot < inputs.getContainerSize(); slot++) {
            inputs.setItem(slot, sourceStacks.get(slot).copy());
        }

        return inputs;
    }

    private Optional<CraftingContainer> findMatchingCraftingInputs(
            Level level,
            CraftingRecipe recipe,
            List<ItemStack> sourceStacks
    ) {
        if (sourceStacks.size() > CRAFT_SLOT_COUNT) {
            return Optional.empty();
        }

        CraftingContainer inputs = createEmptyCraftingInputs();
        boolean[] usedSlots = new boolean[CRAFT_SLOT_COUNT];

        return placeSourceStacks(level, recipe, sourceStacks, inputs, usedSlots, 0);
    }

    private Optional<CraftingContainer> placeSourceStacks(
            Level level,
            CraftingRecipe recipe,
            List<ItemStack> sourceStacks,
            CraftingContainer inputs,
            boolean[] usedSlots,
            int stackIndex
    ) {
        if (stackIndex >= sourceStacks.size()) {
            if (recipe.matches(inputs, level)) {
                return Optional.of(copyCraftingInputs(inputs));
            }

            return Optional.empty();
        }

        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            if (usedSlots[slot]) {
                continue;
            }

            usedSlots[slot] = true;
            inputs.setItem(slot, sourceStacks.get(stackIndex).copy());

            Optional<CraftingContainer> result = placeSourceStacks(
                    level,
                    recipe,
                    sourceStacks,
                    inputs,
                    usedSlots,
                    stackIndex + 1
            );

            if (result.isPresent()) {
                return result;
            }

            inputs.setItem(slot, ItemStack.EMPTY);
            usedSlots[slot] = false;
        }

        return Optional.empty();
    }

    private Optional<ItemStack> assembleIfMatches(Level level, CraftingRecipe recipe, CraftingContainer inputs) {
        if (!recipe.matches(inputs, level)) {
            return Optional.empty();
        }

        ItemStack result = recipe.assemble(inputs, level.registryAccess());
        return result.isEmpty() ? Optional.empty() : Optional.of(result);
    }

    private CraftingContainer createEmptyCraftingInputs() {
        return new TransientCraftingContainer(DUMMY_CRAFTING_MENU, getGridWidth(), getGridHeight());
    }

    private CraftingContainer copyCraftingInputs(CraftingContainer inputs) {
        CraftingContainer copy = createEmptyCraftingInputs();

        for (int slot = 0; slot < inputs.getContainerSize(); slot++) {
            copy.setItem(slot, inputs.getItem(slot).copy());
        }

        return copy;
    }

    private void refreshRecipeOptionsLightly(Level level, BlockPos tablePos, BreakTableRecipeOption craftedOption) {
        Container linkedStorage = craftedOption.linkedStorage();

        this.lastRecipeInputSignature = buildRecipeInputSignature(linkedStorage);
        this.fluidOutputTargets = createFluidOutputTargets(linkedStorage);

        this.matchingOptions.removeIf(option ->
                option.canCraftInputsOnly(this.craftSlots) != BreakTableCraftCheckResult.READY
        );

        syncPolymorphRecipes();
        syncLinkedRecipeDisplays(level, tablePos);
        updateResultSlot(level);
    }

    private Container createFluidOutputTargets(Container linkedStorage) {
        if (linkedStorage == null) {
            return this.fluidOutputSlots;
        }

        return new CompoundContainer(this.fluidOutputSlots, linkedStorage);
    }

    private ResourceLocation getSelectedRecipeId() {
        Optional<? extends IPlayerRecipeData> recipeData = PolymorphApi.common().getRecipeData(this.player);

        if (recipeData.isEmpty()) {
            return null;
        }

        Optional<? extends Recipe<?>> selectedRecipe = recipeData.get().getSelectedRecipe();

        return selectedRecipe
                .map(Recipe::getId)
                .orElse(null);
    }

    private void restoreSelectedRecipeIfStillAvailable(ResourceLocation selectedRecipeId) {
        if (selectedRecipeId == null) {
            return;
        }

        Optional<? extends IPlayerRecipeData> recipeData = PolymorphApi.common().getRecipeData(this.player);

        if (recipeData.isEmpty()) {
            return;
        }

        Optional<BreakTableRecipeOption> option = this.matchingOptions.stream()
                .filter(matchingOption -> matchingOption.recipe().getId().equals(selectedRecipeId))
                .findFirst();

        option.ifPresent(breakTableRecipeOption ->
                recipeData.get().setSelectedRecipe(breakTableRecipeOption.recipe())
        );
    }

    private boolean restorePendingJeiTransferRecipeIfAvailable(boolean consumeAttempt) {
        if (this.pendingJeiTransferRecipeId == null) {
            return false;
        }

        Optional<BreakTableRecipeOption> option = this.matchingOptions.stream()
                .filter(matchingOption -> matchingOption.recipe().getId().equals(this.pendingJeiTransferRecipeId))
                .findFirst();

        if (option.isPresent() && setSelectedRecipe(option.get().recipe())) {
            clearPendingJeiTransferRecipe();
            return true;
        }

        if (consumeAttempt) {
            this.pendingJeiTransferRecipeRefreshes--;
            if (this.pendingJeiTransferRecipeRefreshes <= 0) {
                clearPendingJeiTransferRecipe();
            }
        }

        return false;
    }

    private void clearPendingJeiTransferRecipe() {
        this.pendingJeiTransferRecipeId = null;
        this.pendingJeiTransferRecipeRefreshes = 0;
    }

    public void rememberJeiTransferRecipe(ResourceLocation recipeId) {
        this.pendingJeiTransferRecipeId = recipeId;
        this.pendingJeiTransferRecipeRefreshes = PENDING_JEI_TRANSFER_RECIPE_REFRESH_LIMIT;

        if (restorePendingJeiTransferRecipeIfAvailable(false) && !this.player.level().isClientSide) {
            updateResultSlot(this.player.level());
            syncPolymorphRecipes();
            this.access.execute(this::syncLinkedRecipeDisplays);
            this.broadcastChanges();
        }
    }

    private boolean setSelectedRecipe(Recipe<?> recipe) {
        Optional<? extends IPlayerRecipeData> recipeData = PolymorphApi.common().getRecipeData(this.player);

        if (recipeData.isEmpty()) {
            return false;
        }

        recipeData.get().setSelectedRecipe(recipe);
        return true;
    }

    public boolean selectPolymorphRecipe(ResourceLocation recipeId) {
        clearPendingJeiTransferRecipe();

        Optional<BreakTableRecipeOption> selectedOption = this.matchingOptions.stream()
                .filter(option -> option.recipe().getId().equals(recipeId))
                .findFirst();

        if (selectedOption.isEmpty()) {
            return false;
        }

        if (!setSelectedRecipe(selectedOption.get().recipe())) {
            return false;
        }

        if (!this.player.level().isClientSide) {
            updateResultSlot(this.player.level());
            syncPolymorphRecipes();
            this.access.execute(this::syncLinkedRecipeDisplays);
            this.broadcastChanges();
        }

        return true;
    }

    private String recipeSortKey(BreakTableRecipeOption option) {
        if (option.isFluidOnlyResult()) {
            return option.fluidOutputs().stream()
                    .filter(fluid -> !fluid.isEmpty())
                    .findFirst()
                    .map(fluid -> fluid.getDisplayName().getString())
                    .orElse("");
        }

        return option.result().getDescriptionId();
    }

    private void addRecipeOption(Level level, BreakTableRecipeOption option) {
        ItemStack result = option.result();
        int existingIndex = findRecipeOptionIndex(option.recipe().getId());

        if (!result.isEmpty() && !result.isItemEnabled(level.enabledFeatures())) {
            return;
        }

        if (result.isEmpty() && !option.hasFluidOutput()) {
            return;
        }

        if (existingIndex < 0) {
            this.matchingOptions.add(option);
            return;
        }

        BreakTableRecipeOption existing = this.matchingOptions.get(existingIndex);

        if (isBetterRecipeOption(option, existing)) {
            this.matchingOptions.set(existingIndex, option);
        }
    }

    private int findRecipeOptionIndex(ResourceLocation recipeId) {
        for (int i = 0; i < this.matchingOptions.size(); i++) {
            if (this.matchingOptions.get(i).recipe().getId().equals(recipeId)) {
                return i;
            }
        }

        return -1;
    }

    private boolean isBetterRecipeOption(BreakTableRecipeOption candidate, BreakTableRecipeOption existing) {
        int candidateCost = getRecipeMaterialCost(candidate);
        int existingCost = getRecipeMaterialCost(existing);

        if (candidateCost != existingCost) {
            return candidateCost < existingCost;
        }

        boolean candidateIsVanillaCrafting = isVanillaCraftingRecipe(candidate);
        boolean existingIsVanillaCrafting = isVanillaCraftingRecipe(existing);

        if (candidateIsVanillaCrafting != existingIsVanillaCrafting) {
            return !candidateIsVanillaCrafting;
        }

        return candidate.recipe().getId().toString().compareTo(existing.recipe().getId().toString()) < 0;
    }

    private int getRecipeMaterialCost(BreakTableRecipeOption option) {
        return option.consumedSources().size();
    }

    private boolean isVanillaCraftingRecipe(BreakTableRecipeOption option) {
        return option.recipe() instanceof CraftingRecipe;
    }

    private boolean hasEquivalentResult(ItemStack result) {
        for (BreakTableRecipeOption option : this.matchingOptions) {
            ItemStack existing = option.result();
            if (existing.getCount() == result.getCount() && ItemStack.isSameItemSameTags(existing, result)) {
                return true;
            }
        }
        return false;
    }

    private void updateResultSlot(Level level) {
        Optional<BreakTableRecipeOption> activeOption = getActiveOption();

        ItemStack result = activeOption
                .map(BreakTableRecipeOption::result)
                .orElse(ItemStack.EMPTY);

        syncFluidResultPreview(activeOption);

        this.resultSlots.setRecipeUsed(activeOption.map(BreakTableRecipeOption::recipe).orElse(null));
        this.resultSlots.setItem(RESULT_SLOT, result);
        this.setRemoteSlot(RESULT_SLOT, result);

        if (this.player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                    this.containerId,
                    this.incrementStateId(),
                    RESULT_SLOT,
                    result
            ));
        }
    }

    private void syncFluidResultPreview(Optional<BreakTableRecipeOption> activeOption) {
        FluidStack preview = activeOption
                .filter(BreakTableRecipeOption::isFluidOnlyResult)
                .flatMap(option -> option.fluidOutputs().stream()
                        .filter(fluid -> !fluid.isEmpty())
                        .findFirst())
                .map(FluidStack::copy)
                .orElse(FluidStack.EMPTY);

        if (preview.isEmpty()) {
            updateFluidResultPreview(FluidStack.EMPTY);
            sendFluidResultPreview(FluidStack.EMPTY);
            return;
        }

        updateFluidResultPreview(preview);
        sendFluidResultPreview(preview);
    }

    public FluidStack getFluidResultPreview() {
        if (!this.fluidResultPreview.isEmpty()
                && BuiltInRegistries.FLUID.getId(this.fluidResultPreview.getFluid()) == this.fluidResultPreviewId
                && this.fluidResultPreview.getAmount() == this.fluidResultPreviewAmount) {
            return this.fluidResultPreview.copy();
        }

        if (this.fluidResultPreviewId < 0 || this.fluidResultPreviewAmount <= 0) {
            return FluidStack.EMPTY;
        }

        Fluid fluid = BuiltInRegistries.FLUID.byId(this.fluidResultPreviewId);
        if (fluid == Fluids.EMPTY) {
            return FluidStack.EMPTY;
        }

        return new FluidStack(fluid, this.fluidResultPreviewAmount);
    }

    public void updateFluidResultPreview(FluidStack preview) {
        this.fluidResultPreview = preview.copy();

        if (preview.isEmpty()) {
            this.fluidResultPreviewId = -1;
            this.fluidResultPreviewAmount = 0;
            return;
        }

        this.fluidResultPreviewId = BuiltInRegistries.FLUID.getId(preview.getFluid());
        this.fluidResultPreviewAmount = preview.getAmount();
    }

    private void sendFluidResultPreview(FluidStack preview) {
        if (!(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        PacketHandler.INSTANCE.send(
                PacketDistributor.PLAYER.with(() -> serverPlayer),
                new FluidResultPreviewPayload(this.containerId, preview)
        );
    }

    private boolean isActiveFluidOnlyResult() {
        Optional<BreakTableRecipeOption> optionOptional = getActiveOption();
        return optionOptional.isPresent() && optionOptional.get().isFluidOnlyResult();
    }

    private void syncPolymorphRecipes() {
        if (!(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        Optional<? extends IPlayerRecipeData> recipeDataOptional = PolymorphApi.common().getRecipeData(this.player);
        if (recipeDataOptional.isEmpty()) {
            return;
        }

        IPlayerRecipeData playerRecipeData = recipeDataOptional.get();

        SortedSet<IRecipePair> recipes = new TreeSet<>();
        List<ItemStack> rawOutputs = this.matchingOptions.stream()
                .map(BreakTableRecipeOption::polymorphOutput)
                .toList();

        for (int index = 0; index < this.matchingOptions.size(); index++) {
            BreakTableRecipeOption option = this.matchingOptions.get(index);
            ItemStack polymorphOutput = recipeDisplayOutput(rawOutputs, index);

            if (polymorphOutput.isEmpty()) {
                continue;
            }

            recipes.add(new BreakTablePolymorphRecipePair(option.recipe().getId(), polymorphOutput));
        }

        Optional<BreakTableRecipeOption> selectedOption = Optional.empty();

        Optional<? extends Recipe<?>> selectedRecipe = playerRecipeData.getSelectedRecipe();
        if (selectedRecipe.isPresent()) {
            selectedOption = findMatchingOption(selectedRecipe.get());
        }

        if (selectedOption.isEmpty()) {
            selectedOption = getFirstOption();
        }

        Recipe<?> recipe = selectedOption
                .map(BreakTableRecipeOption::recipe)
                .orElse(null);

        playerRecipeData.setRecipesList(recipes);
        playerRecipeData.setSelectedRecipe(recipe);

        ResourceLocation selectedRecipeId = recipe == null ? null : recipe.getId();
        PolymorphApi.common().getPacketDistributor().sendRecipesListS2C(serverPlayer, recipes, selectedRecipeId);
    }

    public List<BreakTableLinkedRecipeDisplay> getLinkedRecipeDisplays() {
        return this.linkedRecipeDisplays;
    }

    public void updateLinkedRecipes(List<BreakTableLinkedRecipeDisplay> recipes) {
        this.linkedRecipeDisplays = List.copyOf(recipes);
    }

    public void requestLinkedRecipeDisplaySync() {
        if (this.player.level().isClientSide) {
            return;
        }

        this.access.execute(this::syncLinkedRecipeDisplays);
    }

    private void syncLinkedRecipeDisplays(Level level, BlockPos tablePos) {
        if (!(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        List<BreakTableLinkedRecipeDisplay> displays = BreakTableLinkedRecipeDisplays.create(level, tablePos);
        updateLinkedRecipes(displays);

        PacketHandler.INSTANCE.send(
                PacketDistributor.PLAYER.with(() -> serverPlayer),
                new LinkedRecipeUpdatePayload(this.containerId, displays)
        );
    }

    private ItemStack recipeDisplayOutput(List<ItemStack> rawOutputs, int index) {
        ItemStack output = rawOutputs.get(index);

        if (output.isEmpty()) {
            return ItemStack.EMPTY;
        }

        if (hasEquivalentPolymorphOutput(rawOutputs, output, index)) {
            return disambiguatePolymorphOutput(this.matchingOptions.get(index), output);
        }

        return output.copy();
    }

    private boolean hasEquivalentPolymorphOutput(List<ItemStack> outputs, ItemStack output, int currentIndex) {
        for (int index = 0; index < outputs.size(); index++) {
            if (index == currentIndex) {
                continue;
            }

            if (isEquivalentPolymorphOutput(outputs.get(index), output)) {
                return true;
            }
        }

        return false;
    }

    private boolean isEquivalentPolymorphOutput(ItemStack left, ItemStack right) {
        return !left.isEmpty()
                && !right.isEmpty()
                && left.getCount() == right.getCount()
                && ItemStack.isSameItemSameTags(left, right);
    }

    private ItemStack disambiguatePolymorphOutput(BreakTableRecipeOption option, ItemStack output) {
        ItemStack displayOutput = output.copy();
        ResourceLocation recipeId = option.recipe().getId();

        CompoundTag tag = displayOutput.getOrCreateTag();
        tag.putString(POLYMORPH_RECIPE_TAG, recipeId.toString());

        displayOutput.setHoverName(Component.translatable(
                "create_break.polymorph.output",
                output.getHoverName(),
                option.categoryName()
        ));

        return displayOutput;
    }

    private Optional<BreakTableRecipeOption> getFirstNonFluidOnlyOption() {
        return this.matchingOptions.stream()
                .filter(option -> !option.isFluidOnlyResult())
                .findFirst();
    }

    private Optional<BreakTableRecipeOption> getActiveOption() {
        Optional<? extends IPlayerRecipeData> recipeData = PolymorphApi.common().getRecipeData(this.player);

        if (recipeData.isPresent()) {
            Optional<? extends Recipe<?>> selectedRecipe = recipeData.get().getSelectedRecipe();

            if (selectedRecipe.isPresent()) {
                Optional<BreakTableRecipeOption> selectedOption = findMatchingOption(selectedRecipe.get());

                if (selectedOption.isPresent()) {
                    return selectedOption;
                }
            }
        }

        return getFirstOption();
    }

    private Optional<BreakTableRecipeOption> getFirstOption() {
        return this.matchingOptions.isEmpty() ? Optional.empty() : Optional.of(this.matchingOptions.get(0));
    }

    private Optional<BreakTableRecipeOption> findMatchingOption(Recipe<?> selectedRecipe) {
        ResourceLocation selectedId = selectedRecipe.getId();
        return this.matchingOptions.stream()
                .filter(option -> option.recipe().getId().equals(selectedId))
                .findFirst();
    }

    private Optional<List<Integer>> findIngredientSlots(CraftingRecipe recipe) {
        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted(Comparator.comparingInt(this::countCandidateSlots))
                .toList();

        if (ingredients.isEmpty()) {
            return Optional.empty();
        }

        int[] remainingCounts = new int[CRAFT_SLOT_COUNT];
        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = this.craftSlots.getItem(slot);
            remainingCounts[slot] = stack.getCount();
        }

        List<Integer> ingredientSlots = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            ingredientSlots.add(-1);
        }

        return assignIngredient(ingredients, remainingCounts, ingredientSlots, 0)
                ? Optional.of(ingredientSlots)
                : Optional.empty();
    }

    private int countCandidateSlots(Ingredient ingredient) {
        int candidates = 0;

        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = this.craftSlots.getItem(slot);

            if (!stack.isEmpty() && ingredient.test(stack)) {
                candidates++;
            }
        }

        return candidates;
    }

    private boolean assignIngredient(List<Ingredient> ingredients, int[] remainingCounts, List<Integer> ingredientSlots, int index) {
        if (index >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(index);

        for (int slot = 0; slot < CRAFT_SLOT_COUNT; slot++) {
            ItemStack stack = this.craftSlots.getItem(slot);

            if (remainingCounts[slot] <= 0 || !ingredient.test(stack)) {
                continue;
            }

            remainingCounts[slot]--;
            ingredientSlots.set(index, slot);

            if (assignIngredient(ingredients, remainingCounts, ingredientSlots, index + 1)) {
                return true;
            }

            remainingCounts[slot]++;
            ingredientSlots.set(index, -1);
        }

        return false;
    }

    private void restoreSelectedRecipe(ResourceLocation recipeId) {
        Optional<? extends IPlayerRecipeData> recipeData = PolymorphApi.common().getRecipeData(this.player);
        if (recipeData.isEmpty()) {
            return;
        }

        Optional<BreakTableRecipeOption> option = this.matchingOptions.stream()
                .filter(matchingOption -> matchingOption.recipe().getId().equals(recipeId))
                .findFirst();

        option.ifPresent(breakTableRecipeOption ->
                recipeData.get().setSelectedRecipe(breakTableRecipeOption.recipe())
        );
    }

    private void craftActiveRecipe(Player player, ItemStack craftedStack) {
        if (player.level().isClientSide) {
            return;
        }

        this.access.execute((level, tablePos) -> {
            Optional<BreakTableRecipeOption> optionOptional = getActiveOption();
            if (optionOptional.isEmpty()) {
                return;
            }

            BreakTableRecipeOption option = optionOptional.get();
            BreakTableCraftCheckResult checkResult = option.canCraft(player, this.craftSlots, this.fluidOutputTargets);

            if (!checkResult.canCraft()) {
                if (checkResult.shouldFlashFluidOutputSlot()) {
                    pulseFluidOutputSlotError();
                }
                return;
            }

            boolean crafted = option.craft(player, this.craftSlots, this.fluidOutputTargets, craftedStack);
            if (crafted) {
                refreshRecipeOptions(level, tablePos);
                this.broadcastChanges();
            }
        });
    }

    private ItemStack quickCraftActiveRecipe(Player player) {
        if (player.level().isClientSide) {
            return ItemStack.EMPTY;
        }

        final ItemStack[] movedStack = new ItemStack[]{ItemStack.EMPTY};

        this.access.execute((level, tablePos) -> {
            Optional<BreakTableRecipeOption> optionOptional = getActiveOption();
            if (optionOptional.isEmpty()) {
                return;
            }

            BreakTableRecipeOption option = optionOptional.get();

            if (tryFastBulkQuickCraft(player, level, tablePos, option, movedStack)) {
                return;
            }

            BreakTableFluidSources.Simulation fluidInputSimulation = option.fluidInputSources().isEmpty()
                    ? null
                    : BreakTableFluidSources.simulate(this.craftSlots);
            BreakTableFluidOutputs.Simulation fluidOutputSimulation = option.hasFluidOutput()
                    ? BreakTableFluidOutputs.simulate(this.fluidOutputTargets)
                    : null;
            List<com.mizi.create_break.recipe.fluid.BreakTableFluidSource> pendingFluidDrains = new ArrayList<>();
            int craftedCount = 0;

            while (craftedCount < MAX_BULK_CRAFTS) {
                BreakTableCraftCheckResult checkResult = getQuickCraftCheckResult(
                        option,
                        fluidInputSimulation,
                        fluidOutputSimulation
                );

                if (!checkResult.canCraft()) {
                    if (checkResult.shouldFlashFluidOutputSlot()) {
                        pulseFluidOutputSlotError();
                    }
                    break;
                }

                ItemStack result = option.result();

                if (result.isEmpty()) {
                    if (!option.isFluidOnlyResult()) {
                        break;
                    }

                    if (!option.craftQuickStep(player, this.craftSlots, ItemStack.EMPTY)) {
                        break;
                    }

                    if (fluidInputSimulation != null) {
                        fluidInputSimulation.drainAll(option.fluidInputSources());
                        appendFluidSources(pendingFluidDrains, option.fluidInputSources());
                    }

                    if (fluidOutputSimulation != null) {
                        fluidOutputSimulation.planFill(option.fluidOutputs())
                                .ifPresent(fluidOutputSimulation::apply);
                    }

                    craftedCount++;
                    continue;
                }

                ItemStack craftedStack = result.copy();

                if (!canFullyMoveToPlayerInventory(craftedStack)) {
                    break;
                }

                if (!option.craftQuickStep(player, this.craftSlots, craftedStack)) {
                    break;
                }

                if (fluidInputSimulation != null) {
                    fluidInputSimulation.drainAll(option.fluidInputSources());
                    appendFluidSources(pendingFluidDrains, option.fluidInputSources());
                }

                if (fluidOutputSimulation != null) {
                    fluidOutputSimulation.planFill(option.fluidOutputs())
                            .ifPresent(fluidOutputSimulation::apply);
                }

                ItemStack resultToMove = craftedStack.copy();
                if (!this.moveItemStackTo(resultToMove, INV_SLOT_START, HOTBAR_SLOT_END, true)) {
                    giveOrDrop(player, resultToMove);
                } else if (!resultToMove.isEmpty()) {
                    giveOrDrop(player, resultToMove);
                }

                if (movedStack[0].isEmpty()) {
                    movedStack[0] = craftedStack.copy();
                } else if (ItemStack.isSameItemSameTags(movedStack[0], craftedStack)) {
                    movedStack[0].grow(craftedStack.getCount());
                }

                craftedCount++;
            }

            if (craftedCount > 0) {
                if (!pendingFluidDrains.isEmpty()
                        && !BreakTableFluidSources.drainAll(this.craftSlots, pendingFluidDrains)) {
                    return;
                }

                if (fluidOutputSimulation != null) {
                    fluidOutputSimulation.commitTo(this.fluidOutputTargets);
                }

                option.onCrafted(player, craftedCount);

                refreshRecipeOptions(level, tablePos);
                this.broadcastChanges();
            }
        });

        return movedStack[0];
    }

    private boolean tryFastBulkQuickCraft(
            Player player,
            Level level,
            BlockPos tablePos,
            BreakTableRecipeOption option,
            ItemStack[] movedStack
    ) {
        if (!option.supportsBulkQuickCraft(this.craftSlots)) {
            return false;
        }

        ItemStack result = option.result();
        if (result.isEmpty()) {
            return false;
        }

        int inputLimit = option.getMaxBulkCrafts(this.craftSlots, MAX_FAST_BULK_CRAFTS);
        int inventoryLimit = getMaxCraftsMovableToPlayerInventory(result, inputLimit);
        int craftedCount = Math.min(inputLimit, inventoryLimit);

        if (craftedCount <= 0) {
            return true;
        }

        long totalResultCount = (long) result.getCount() * craftedCount;
        if (totalResultCount > Integer.MAX_VALUE) {
            craftedCount = Integer.MAX_VALUE / result.getCount();
            totalResultCount = (long) result.getCount() * craftedCount;
        }

        if (craftedCount <= 0) {
            return true;
        }

        ItemStack craftedStack = result.copy();
        craftedStack.setCount((int) totalResultCount);

        if (!option.craftBulk(player, this.craftSlots, craftedStack, craftedCount)) {
            return true;
        }

        ItemStack resultToMove = craftedStack.copy();
        if (!this.moveItemStackTo(resultToMove, INV_SLOT_START, HOTBAR_SLOT_END, true)) {
            giveOrDrop(player, resultToMove);
        } else if (!resultToMove.isEmpty()) {
            giveOrDrop(player, resultToMove);
        }

        movedStack[0] = craftedStack.copy();
        option.onCrafted(player, craftedCount);

        if (option.shouldRefreshRecipeOptionsAfterBulkCraft()) {
            refreshRecipeOptions(level, tablePos);
        } else {
            refreshRecipeOptionsLightly(level, tablePos, option);
        }

        this.broadcastChanges();
        return true;
    }

    private void appendFluidSources(
            List<com.mizi.create_break.recipe.fluid.BreakTableFluidSource> target,
            List<com.mizi.create_break.recipe.fluid.BreakTableFluidSource> sources
    ) {
        for (com.mizi.create_break.recipe.fluid.BreakTableFluidSource source : sources) {
            target.add(new com.mizi.create_break.recipe.fluid.BreakTableFluidSource(
                    source.slot(),
                    source.fluid().copy()
            ));
        }
    }

    private BreakTableCraftCheckResult getQuickCraftCheckResult(
            BreakTableRecipeOption option,
            BreakTableFluidSources.Simulation fluidInputSimulation,
            BreakTableFluidOutputs.Simulation fluidOutputSimulation
    ) {
        BreakTableCraftCheckResult itemCheck = option.canCraftInputsOnly(this.craftSlots);
        if (!itemCheck.canCraft()) {
            return itemCheck;
        }

        if (fluidInputSimulation != null
                && !fluidInputSimulation.canDrainAll(option.fluidInputSources())) {
            return BreakTableCraftCheckResult.BLOCKED;
        }

        if (fluidOutputSimulation != null
                && fluidOutputSimulation.planFill(option.fluidOutputs()).isEmpty()) {
            return BreakTableCraftCheckResult.BLOCKED_BY_FLUID_OUTPUT;
        }

        return BreakTableCraftCheckResult.READY;
    }

    private int getMaxCraftsMovableToPlayerInventory(ItemStack result, int maxCrafts) {
        if (result.isEmpty() || maxCrafts <= 0) {
            return 0;
        }

        long requiredItems = (long) result.getCount() * maxCrafts;
        long capacity = 0;

        for (int slotIndex = INV_SLOT_START; slotIndex < HOTBAR_SLOT_END && capacity < requiredItems; slotIndex++) {
            Slot slot = this.slots.get(slotIndex);
            ItemStack existing = slot.getItem();

            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, result)) {
                continue;
            }

            int maxStackSize = Math.min(slot.getMaxStackSize(result), result.getMaxStackSize());
            capacity += Math.max(0, maxStackSize - existing.getCount());
        }

        for (int slotIndex = INV_SLOT_START; slotIndex < HOTBAR_SLOT_END && capacity < requiredItems; slotIndex++) {
            Slot slot = this.slots.get(slotIndex);

            if (!slot.getItem().isEmpty() || !slot.mayPlace(result)) {
                continue;
            }

            capacity += Math.min(slot.getMaxStackSize(result), result.getMaxStackSize());
        }

        return (int) Math.min(maxCrafts, capacity / result.getCount());
    }

    private boolean canFullyMoveToPlayerInventory(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }

        int remaining = stack.getCount();

        for (int slotIndex = INV_SLOT_START; slotIndex < HOTBAR_SLOT_END && remaining > 0; slotIndex++) {
            Slot slot = this.slots.get(slotIndex);
            ItemStack existing = slot.getItem();

            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) {
                continue;
            }

            int maxStackSize = Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize());
            int freeSpace = Math.max(0, maxStackSize - existing.getCount());
            remaining -= freeSpace;
        }

        for (int slotIndex = INV_SLOT_START; slotIndex < HOTBAR_SLOT_END && remaining > 0; slotIndex++) {
            Slot slot = this.slots.get(slotIndex);

            if (!slot.getItem().isEmpty() || !slot.mayPlace(stack)) {
                continue;
            }

            int maxStackSize = Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize());
            remaining -= maxStackSize;
        }

        return remaining <= 0;
    }

    private void giveOrDrop(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        ItemStack remaining = stack.copy();
        if (!player.getInventory().add(remaining) && !remaining.isEmpty()) {
            player.drop(remaining, false);
        }
    }

    @Override
    public void fillCraftSlotsStackedContents(StackedContents contents) {
        this.craftSlots.fillStackedContents(contents);
    }

    @Override
    public void clearCraftingContent() {
        this.craftSlots.clearContent();
        this.resultSlots.clearContent();
        this.matchingOptions.clear();
        this.fluidOutputTargets = this.fluidOutputSlots;
    }

    @Override
    public boolean recipeMatches(Recipe<? super CraftingContainer> recipe) {
        return recipe instanceof CraftingRecipe craftingRecipe && findIngredientSlots(craftingRecipe).isPresent();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> {
            this.clearContainer(player, this.craftSlots);
            this.clearContainer(player, this.fluidOutputSlots);
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, BlockRegistry.BREAK_TABLE.get());
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex == RESULT_SLOT) {
            return quickCraftActiveRecipe(player);
        }

        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();

            if (slotIndex == FLUID_OUTPUT_SLOT) {
                if (!this.moveItemStackTo(stack, INV_SLOT_START, HOTBAR_SLOT_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (slotIndex >= INV_SLOT_START && slotIndex < HOTBAR_SLOT_END) {
                Slot fluidSlot = this.slots.get(FLUID_OUTPUT_SLOT);

                if (!this.moveItemStackTo(stack, CRAFT_SLOT_START, CRAFT_SLOT_END, false)) {
                    if (fluidSlot.mayPlace(stack) && !fluidSlot.hasItem()) {
                        if (!this.moveItemStackTo(stack, FLUID_OUTPUT_SLOT, FLUID_OUTPUT_SLOT + 1, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (slotIndex < HOTBAR_SLOT_START) {
                        if (!this.moveItemStackTo(stack, HOTBAR_SLOT_START, HOTBAR_SLOT_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, INV_SLOT_START, INV_SLOT_END, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(stack, INV_SLOT_START, HOTBAR_SLOT_END, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == moved.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stack);
        }

        return moved;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public int getResultSlotIndex() {
        return RESULT_SLOT;
    }

    @Override
    public int getGridWidth() {
        return 3;
    }

    @Override
    public int getGridHeight() {
        return 3;
    }

    @Override
    public int getSize() {
        return CRAFT_SLOT_COUNT + 2;
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    public boolean shouldMoveToInventory(int slotIndex) {
        return slotIndex != RESULT_SLOT && slotIndex != FLUID_OUTPUT_SLOT;
    }

    public int getTotalCraftingSlots() {
        return CRAFT_SLOT_COUNT;
    }

    public void handleStoredItemClick(int index) {
        if (index < 0 || index >= this.matchingOptions.size()) {
            return;
        }

        selectPolymorphRecipe(this.matchingOptions.get(index).recipe().getId());
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == RESULT_SLOT && isActiveFluidOnlyResult()) {
            if (clickType == ClickType.QUICK_MOVE) {
                quickCraftActiveRecipe(player);
                return;
            }

            if (clickType == ClickType.PICKUP) {
                craftActiveRecipe(player, ItemStack.EMPTY);
                return;
            }
        }

        super.clicked(slotId, button, clickType, player);
    }

    private class BreakTableResultSlot extends Slot {
        public BreakTableResultSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            BreakTableCraftCheckResult checkResult = BreakTableMenu.this.getActiveCraftCheck(player);

            if (!checkResult.canCraft()) {
                if (checkResult.shouldFlashFluidOutputSlot()) {
                    BreakTableMenu.this.pulseFluidOutputSlotError();
                }
                return false;
            }

            return super.mayPickup(player);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            BreakTableMenu.this.craftActiveRecipe(player, stack);
            super.onTake(player, stack);
        }
    }

    private static class BreakTableFluidOutputSlot extends Slot {
        public BreakTableFluidOutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return BreakTableFluidOutputs.isFluidContainer(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    }

    private void pulseFluidOutputSlotError() {
        this.fluidOutputSlotErrorPulse = (this.fluidOutputSlotErrorPulse + 1) & 0x7FFF;
        this.broadcastChanges();
    }

    private BreakTableCraftCheckResult getActiveCraftCheck(Player player) {
        Optional<BreakTableRecipeOption> optionOptional = getActiveOption();
        if (optionOptional.isEmpty()) {
            return BreakTableCraftCheckResult.BLOCKED;
        }

        return optionOptional.get().canCraft(player, this.craftSlots, this.fluidOutputTargets);
    }
}

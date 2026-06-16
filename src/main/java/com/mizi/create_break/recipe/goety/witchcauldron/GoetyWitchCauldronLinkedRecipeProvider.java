package com.mizi.create_break.recipe.goety.witchcauldron;

import com.Polarice3.Goety.common.crafting.BrewingRecipe;
import com.Polarice3.Goety.common.effects.brew.BrewEffect;
import com.Polarice3.Goety.common.effects.brew.BrewEffectInstance;
import com.Polarice3.Goety.common.effects.brew.BrewEffects;
import com.Polarice3.Goety.common.effects.brew.PotionBrewEffect;
import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.utils.BrewUtils;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@BreakTableLinkedProviderEntry(
        modId = "goety",
        blocks = "goety:witch_cauldron",
        displays = @BreakTableLinkedProviderEntry.Display(category = "goety:brewing"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:brewing",
                recipeClass = "com.Polarice3.Goety.compat.jei.WitchBrewJeiRecipe"
        )
)
public class GoetyWitchCauldronLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation GOETY_WITCH_CAULDRON_BLOCK = id("goety", "witch_cauldron");
    private static final ResourceLocation GOETY_BREWING_RECIPE_TYPE = id("goety", "brewing");
    private static final Ingredient GLASS_BOTTLE = Ingredient.of(Items.GLASS_BOTTLE);
    private static final Ingredient NETHER_WART = Ingredient.of(Items.NETHER_WART);

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return GOETY_WITCH_CAULDRON_BLOCK.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (BasicBrewRecipe brewRecipe : collectBasicBrewRecipes(context, linkedStorage)) {
            List<Ingredient> ingredients = List.of(GLASS_BOTTLE, NETHER_WART, brewRecipe.catalyst());
            Optional<List<BreakTableItemSource>> sources = findIngredientSources(context, linkedStorage, ingredients);
            if (sources.isEmpty()) {
                continue;
            }

            ItemStack result = brewRecipe.result();
            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            Recipe<?> syntheticRecipe = new SyntheticWitchBrewRecipe(brewRecipe.id(), ingredients, result);
            recipes.add(new GoetyWitchCauldronBreakTableRecipeOption(
                    syntheticRecipe,
                    result,
                    sources.get(),
                    linkedStorage
            ));
        }
    }

    private List<BasicBrewRecipe> collectBasicBrewRecipes(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        Map<String, BasicBrewRecipe> brewRecipes = new LinkedHashMap<>();

        for (Recipe<?> recipe : context.level().getRecipeManager().getRecipes()) {
            if (!(recipe instanceof BrewingRecipe brewingRecipe)
                    || !isGoetyBrewingRecipe(brewingRecipe)
                    || requiresSacrifice(brewingRecipe)
                    || brewingRecipe.getOutput() == null) {
                continue;
            }

            Ingredient catalyst = brewingRecipe.getInput();
            if (catalyst.isEmpty() || !hasIngredient(context, linkedStorage, catalyst)) {
                continue;
            }

            ItemStack result = createMobEffectBrewResult(brewingRecipe.getOutput(), brewingRecipe.getDuration());
            addBasicRecipe(
                    brewRecipes,
                    brewingRecipe.getId(),
                    catalyst,
                    result
            );
        }

        BrewEffects brewEffects = new BrewEffects();
        for (ItemStack stack : collectAvailableStacks(context, linkedStorage)) {
            BrewEffect effect = brewEffects.getEffectFromCatalyst(stack.getItem());
            if (effect == null) {
                continue;
            }

            Ingredient catalyst = Ingredient.of(stack.getItem());
            ItemStack result = createBrewEffectResult(effect);
            addBasicRecipe(
                    brewRecipes,
                    syntheticEffectRecipeId(effect, stack.getItem()),
                    catalyst,
                    result
            );
        }

        return List.copyOf(brewRecipes.values());
    }

    private void addBasicRecipe(
            Map<String, BasicBrewRecipe> recipes,
            ResourceLocation id,
            Ingredient catalyst,
            ItemStack result
    ) {
        String key = ingredientSignature(catalyst) + "|" + String.valueOf(result.getTag());
        recipes.putIfAbsent(key, new BasicBrewRecipe(id, catalyst, result));
    }

    private boolean isGoetyBrewingRecipe(BrewingRecipe recipe) {
        ResourceLocation recipeTypeId = ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType());
        return GOETY_BREWING_RECIPE_TYPE.equals(recipeTypeId)
                || recipe.getClass().getName().equals("com.Polarice3.Goety.common.crafting.BrewingRecipe");
    }

    private boolean requiresSacrifice(BrewingRecipe recipe) {
        return recipe.getEntityType() != null || recipe.getEntityTypeTag() != null;
    }

    private ItemStack createMobEffectBrewResult(MobEffect effect, int duration) {
        return createBrewResult(
                List.of(new MobEffectInstance(effect, duration)),
                List.of()
        );
    }

    private ItemStack createBrewEffectResult(BrewEffect effect) {
        List<MobEffectInstance> mobEffects = new ArrayList<>();
        List<BrewEffectInstance> brewEffects = new ArrayList<>();

        if (effect instanceof PotionBrewEffect potionBrewEffect) {
            mobEffects.add(new MobEffectInstance(potionBrewEffect.mobEffect, effect.getDuration()));
        } else {
            brewEffects.add(new BrewEffectInstance(effect, effect.getDuration()));
        }

        return createBrewResult(mobEffects, brewEffects);
    }

    private ItemStack createBrewResult(
            List<MobEffectInstance> mobEffects,
            List<BrewEffectInstance> brewEffects
    ) {
        ItemStack stack = new ItemStack(ModItems.BREW.get());
        BrewUtils.setCustomEffects(stack, mobEffects, brewEffects);
        stack.getOrCreateTag().putInt("CustomPotionColor", BrewUtils.getColor(mobEffects, brewEffects));
        stack.getOrCreateTag().putBoolean("CustomBrew", true);
        return stack;
    }

    private Optional<List<BreakTableItemSource>> findIngredientSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            List<Ingredient> ingredients
    ) {
        List<Ingredient> sortedIngredients = ingredients.stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted(Comparator.comparingInt(ingredient -> countCandidateSources(context, linkedStorage, ingredient)))
                .toList();

        if (sortedIngredients.isEmpty()) {
            return Optional.empty();
        }

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);
        List<BreakTableItemSource> ingredientSources = new ArrayList<>();

        for (int i = 0; i < sortedIngredients.size(); i++) {
            ingredientSources.add(null);
        }

        return assignIngredientSource(context, linkedStorage, sortedIngredients, pool, ingredientSources, 0)
                ? Optional.of(ingredientSources)
                : Optional.empty();
    }

    private boolean hasIngredient(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient ingredient
    ) {
        return countCandidateSources(context, linkedStorage, ingredient) > 0;
    }

    private int countCandidateSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient ingredient
    ) {
        int candidates = 0;

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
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

    private List<ItemStack> collectAvailableStacks(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        Map<Item, ItemStack> stacks = new LinkedHashMap<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (!stack.isEmpty()) {
                stacks.putIfAbsent(stack.getItem(), singleItem(stack));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);
                if (!stack.isEmpty()) {
                    stacks.putIfAbsent(stack.getItem(), singleItem(stack));
                }
            }
        }

        return List.copyOf(stacks.values());
    }

    private AvailableIngredientPool createAvailableIngredientPool(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        List<BreakTableItemSource> sources = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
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

        return new AvailableIngredientPool(sources, counts);
    }

    private boolean assignIngredientSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            List<Ingredient> ingredients,
            AvailableIngredientPool pool,
            List<BreakTableItemSource> ingredientSources,
            int index
    ) {
        if (index >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(index);

        for (int i = 0; i < pool.sources().size(); i++) {
            if (pool.counts().get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources().get(i);
            ItemStack stack = getStack(context.inputs(), linkedStorage, source);
            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);
            ingredientSources.set(index, source);

            if (assignIngredientSource(context, linkedStorage, ingredients, pool, ingredientSources, index + 1)) {
                return true;
            }

            pool.counts().set(i, pool.counts().get(i) + 1);
            ingredientSources.set(index, null);
        }

        return false;
    }

    private ItemStack getStack(
            CraftingContainer inputs,
            Container linkedStorage,
            BreakTableItemSource source
    ) {
        if (source.isCraftSlot()) {
            return inputs.getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private ItemStack singleItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    private ResourceLocation syntheticEffectRecipeId(BrewEffect effect, Item catalyst) {
        String effectId = effect.getEffectID().replace(':', '/');
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(catalyst);
        String itemPath = itemId == null ? "unknown" : itemId.getNamespace() + "/" + itemId.getPath();

        return Objects.requireNonNull(ResourceLocation.tryBuild(
                "create_break",
                "goety/witch_cauldron/" + effectId + "/" + itemPath
        ));
    }

    private String ingredientSignature(Ingredient ingredient) {
        ItemStack[] stacks = ingredient.getItems();
        if (stacks.length == 0) {
            return "empty";
        }

        return Arrays.stream(stacks)
                .map(stack -> String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem())) + stack.getTag())
                .sorted()
                .collect(Collectors.joining("|"));
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }

    private record BasicBrewRecipe(
            ResourceLocation id,
            Ingredient catalyst,
            ItemStack result
    ) {
        private BasicBrewRecipe {
            result = result.copy();
        }
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts
    ) {
    }

    private static class SyntheticWitchBrewRecipe implements Recipe<CraftingContainer> {
        private final ResourceLocation id;
        private final NonNullList<Ingredient> ingredients;
        private final ItemStack result;

        private SyntheticWitchBrewRecipe(
                ResourceLocation id,
                List<Ingredient> ingredients,
                ItemStack result
        ) {
            this.id = id;
            this.ingredients = NonNullList.of(Ingredient.EMPTY, ingredients.toArray(Ingredient[]::new));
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
            return this.ingredients;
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

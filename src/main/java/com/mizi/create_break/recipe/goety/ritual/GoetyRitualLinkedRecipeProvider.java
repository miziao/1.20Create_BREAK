package com.mizi.create_break.recipe.goety.ritual;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableJeiRecipeBinding;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeDisplayCollector;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@BreakTableLinkedProviderEntry(
        modId = "goety",
        blocks = "goety:dark_altar",
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:ritual",
                recipeClass = "com.Polarice3.Goety.common.crafting.RitualRecipe"
        )
)
public class GoetyRitualLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation GOETY_RITUAL_RECIPE_TYPE = id("goety", "ritual");
    private static final ResourceLocation GOETY_NO_ITEM_OUTPUT = id("goety", "jei_dummy/none");

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return GoetyRitualLinks.isDarkAltar(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Set<String> supportedTypes = GoetyRitualLinks.scanSupportedTypes(context.level(), context.sourcePos());
        if (supportedTypes.isEmpty()) {
            return;
        }

        Container linkedStorage = context.linkedStorage();

        for (Recipe<?> recipe : context.level().getRecipeManager().getRecipes()) {
            if (!isGoetyRitualRecipe(recipe)) {
                continue;
            }

            String craftType = getCraftType(recipe);
            if (craftType.isEmpty() || !supportedTypes.contains(craftType)) {
                continue;
            }

            Optional<List<BreakTableItemSource>> sources = findIngredientSources(context, linkedStorage, recipe);
            if (sources.isEmpty()) {
                continue;
            }

            ItemStack result = getDisplayResult(context, recipe);
            if (result.isEmpty()) {
                continue;
            }

            BreakTableRecipeOption option = createRecipeOption(
                    recipe,
                    result,
                    sources.get(),
                    linkedStorage,
                    craftType
            );

            if (option != null) {
                recipes.add(option);
            }
        }
    }

    @Override
    public List<BreakTableJeiRecipeBinding> jeiRecipeBindings() {
        List<BreakTableJeiRecipeBinding> bindings = new ArrayList<>(BreakTableLinkedRecipeProvider.super.jeiRecipeBindings());

        for (String craftType : GoetyRitualLinks.KNOWN_CRAFT_TYPES) {
            bindings.add(new BreakTableJeiRecipeBinding(
                    GoetyRitualLinks.categoryId(craftType),
                    "com.Polarice3.Goety.common.crafting.RitualRecipe"
            ));
        }

        return bindings;
    }

    @Override
    public void collectLinkedRecipeDisplays(
            BreakTableRecipeContext context,
            BreakTableLinkedRecipeDisplayCollector displays
    ) {
        ItemStack altarStack = new ItemStack(context.sourceState().getBlock().asItem());

        for (GoetyRitualLinks.LinkedRitualUnlock unlock : GoetyRitualLinks.scanSupportedUnlocks(
                context.level(),
                context.sourcePos()
        )) {
            displays.add(
                    GoetyRitualLinks.categoryId(unlock.craftType()),
                    altarStack,
                    new ItemStack(unlock.blockState().getBlock().asItem())
            );
        }
    }

    private BreakTableRecipeOption createRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage,
            String craftType
    ) {
        if (GoetyMagicRitualBreakTableRecipeOption.usesMagicCraftingLogic(craftType)) {
            return new GoetyMagicRitualBreakTableRecipeOption(
                    recipe,
                    result,
                    sources,
                    linkedStorage,
                    getXPLevelCost(recipe),
                    getEnchantment(recipe)
            );
        }

        if (GoetyRitualBreakTableRecipeOption.usesCommonCraftingLogic(craftType)) {
            return new GoetyRitualBreakTableRecipeOption(
                    recipe,
                    result,
                    sources,
                    linkedStorage,
                    craftType
            );
        }

        return null;
    }

    private boolean isGoetyRitualRecipe(Recipe<?> recipe) {
        ResourceLocation recipeTypeId = ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType());
        if (GOETY_RITUAL_RECIPE_TYPE.equals(recipeTypeId)) {
            return true;
        }

        return recipe.getClass().getName().equals("com.Polarice3.Goety.common.crafting.RitualRecipe");
    }

    private Optional<List<BreakTableItemSource>> findIngredientSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Recipe<?> recipe
    ) {
        List<Ingredient> ingredients = getRitualIngredients(recipe).stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted(Comparator.comparingInt(ingredient -> countCandidateSources(context, linkedStorage, ingredient)))
                .toList();

        if (ingredients.isEmpty()) {
            return Optional.empty();
        }

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);
        List<BreakTableItemSource> ingredientSources = new ArrayList<>();

        for (int i = 0; i < ingredients.size(); i++) {
            ingredientSources.add(null);
        }

        return assignIngredientSource(context, linkedStorage, ingredients, pool, ingredientSources, 0)
                ? Optional.of(ingredientSources)
                : Optional.empty();
    }

    private List<Ingredient> getRitualIngredients(Recipe<?> recipe) {
        List<Ingredient> ingredients = new ArrayList<>();
        Ingredient activationItem = getActivationItem(recipe);

        if (!activationItem.isEmpty()) {
            ingredients.add(activationItem);
        }

        for (Ingredient ingredient : recipe.getIngredients()) {
            if (!ingredient.isEmpty()) {
                ingredients.add(ingredient);
            }
        }

        return ingredients;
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

    private ItemStack getStack(CraftingContainer inputs, Container linkedStorage, BreakTableItemSource source) {
        if (source.isCraftSlot()) {
            return inputs.getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private ItemStack getDisplayResult(BreakTableRecipeContext context, Recipe<?> recipe) {
        ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

        if (isNoItemOutput(result)) {
            return getEntityOutput(recipe);
        }

        if (!result.isEmpty()) {
            return result;
        }

        return getEntityOutput(recipe);
    }

    private ItemStack getEntityOutput(Recipe<?> recipe) {
        EntityType<?> entityType = getEntityType(recipe, "getEntityToSummon");

        if (entityType == null) {
            entityType = getEntityType(recipe, "getEntityToConvertInto");
        }

        if (entityType == null) {
            return ItemStack.EMPTY;
        }

        ItemStack namedSpawnEgg = getNamedSpawnEgg(entityType);
        if (!namedSpawnEgg.isEmpty()) {
            return namedSpawnEgg;
        }

        SpawnEggItem spawnEgg = ForgeSpawnEggItem.fromEntityType(entityType);
        if (spawnEgg == null) {
            spawnEgg = SpawnEggItem.byId(entityType);
        }

        return spawnEgg == null ? ItemStack.EMPTY : new ItemStack(spawnEgg);
    }

    private ItemStack getNamedSpawnEgg(EntityType<?> entityType) {
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        if (entityId == null) {
            return ItemStack.EMPTY;
        }

        ItemStack exactEgg = spawnEggStack(id(entityId.getNamespace(), entityId.getPath() + "_spawn_egg"));
        if (!exactEgg.isEmpty()) {
            return exactEgg;
        }

        if (entityId.getPath().startsWith("summon_")) {
            return spawnEggStack(id(
                    entityId.getNamespace(),
                    entityId.getPath().substring("summon_".length()) + "_spawn_egg"
            ));
        }

        return ItemStack.EMPTY;
    }

    private ItemStack spawnEggStack(ResourceLocation itemId) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        return item instanceof SpawnEggItem ? new ItemStack(item) : ItemStack.EMPTY;
    }

    private boolean isNoItemOutput(ItemStack stack) {
        return !stack.isEmpty() && GOETY_NO_ITEM_OUTPUT.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    private String getCraftType(Recipe<?> recipe) {
        Object value = invoke(recipe, "getCraftType");
        return value instanceof String craftType ? GoetyRitualLinks.normalizeCraftType(craftType) : "";
    }

    private Ingredient getActivationItem(Recipe<?> recipe) {
        Object value = invoke(recipe, "getActivationItem");
        return value instanceof Ingredient ingredient ? ingredient : Ingredient.EMPTY;
    }

    private int getXPLevelCost(Recipe<?> recipe) {
        Object value = invoke(recipe, "getXPLevelCost");
        return value instanceof Number number ? Math.max(0, number.intValue()) : 0;
    }

    private Enchantment getEnchantment(Recipe<?> recipe) {
        Object value = invoke(recipe, "getEnchantment");
        return value instanceof Enchantment enchantment ? enchantment : null;
    }

    private EntityType<?> getEntityType(Recipe<?> recipe, String methodName) {
        Object value = invoke(recipe, methodName);
        return value instanceof EntityType<?> entityType ? entityType : null;
    }

    private Object invoke(Recipe<?> recipe, String methodName) {
        try {
            return recipe.getClass().getMethod(methodName).invoke(recipe);
        } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException | LinkageError ignored) {
            return null;
        }
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts
    ) {
    }
}

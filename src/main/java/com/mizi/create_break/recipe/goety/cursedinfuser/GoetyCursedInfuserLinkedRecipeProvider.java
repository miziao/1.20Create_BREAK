package com.mizi.create_break.recipe.goety.cursedinfuser;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@BreakTableLinkedProviderEntry(
        modId = "goety",
        blocks = { "goety:cursed_infuser", "goety:grim_infuser" },
        displays = @BreakTableLinkedProviderEntry.Display(category = "goety:cursed_infuser"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:cursed_infuser",
                recipeClass = "com.Polarice3.Goety.common.crafting.CursedInfuserRecipes"
        ),
        transfers = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:cursed_infuser",
                recipeClass = "com.Polarice3.Goety.common.crafting.CursedInfuserRecipes"
        )
)
public class GoetyCursedInfuserLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation GOETY_CURSED_INFUSER_BLOCK = id("goety", "cursed_infuser");
    private static final ResourceLocation GOETY_GRIM_INFUSER_BLOCK = id("goety", "grim_infuser");
    private static final ResourceLocation GOETY_CURSED_INFUSER_SERIALIZER = id("goety", "cursed_infuser_recipes");
    private static final Set<ResourceLocation> GOETY_CURSED_INFUSER_RECIPE_TYPES = Set.of(
            id("goety", "cursed_infuser"),
            GOETY_CURSED_INFUSER_SERIALIZER
    );

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock());
        return GOETY_CURSED_INFUSER_BLOCK.equals(blockId) || GOETY_GRIM_INFUSER_BLOCK.equals(blockId);
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();
        boolean grimInfuser = isGrimInfuser(context);

        for (Recipe<?> recipe : context.level().getRecipeManager().getRecipes()) {
            if (!isGoetyCursedInfuserRecipe(recipe)) {
                continue;
            }

            if (isGrimRecipe(recipe) && !grimInfuser) {
                continue;
            }

            Optional<BreakTableItemSource> source = findInputSource(context, linkedStorage, recipe);
            if (source.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();
            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new GoetyCursedInfuserBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(source.get()),
                    linkedStorage
            ));
        }
    }

    private boolean isGrimInfuser(BreakTableRecipeContext context) {
        return GOETY_GRIM_INFUSER_BLOCK.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    private boolean isGoetyCursedInfuserRecipe(Recipe<?> recipe) {
        ResourceLocation recipeTypeId = ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType());
        if (recipeTypeId != null && GOETY_CURSED_INFUSER_RECIPE_TYPES.contains(recipeTypeId)) {
            return true;
        }

        ResourceLocation serializerId = ForgeRegistries.RECIPE_SERIALIZERS.getKey(recipe.getSerializer());
        if (GOETY_CURSED_INFUSER_SERIALIZER.equals(serializerId)) {
            return true;
        }

        return recipe.getClass().getName().contains("CursedInfuser");
    }

    private Optional<BreakTableItemSource> findInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Recipe<?> recipe
    ) {
        Ingredient ingredient = recipe.getIngredients().stream()
                .filter(value -> !value.isEmpty())
                .findFirst()
                .orElse(Ingredient.EMPTY);

        if (ingredient.isEmpty()) {
            return Optional.empty();
        }

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                return Optional.of(BreakTableItemSource.craft(slot));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);
                if (!stack.isEmpty() && ingredient.test(stack)) {
                    return Optional.of(BreakTableItemSource.storage(slot));
                }
            }
        }

        return Optional.empty();
    }

    private boolean isGrimRecipe(Recipe<?> recipe) {
        Object value = invoke(recipe, "isGrim");
        return value instanceof Boolean grim && grim;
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
}

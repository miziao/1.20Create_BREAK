package com.mizi.create_break.recipe;

import com.mizi.create_break.recipe.goety.ritual.GoetyRitualBreakTableRecipeOption;
import com.mizi.create_break.recipe.goety.ritual.GoetyRitualLinks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BreakTableRecipeCategories {
    public static final ResourceLocation CRAFTING = id("minecraft", "crafting");
    public static final ResourceLocation FURNACE = id("minecraft", "furnace");
    public static final ResourceLocation SMOKING = id("minecraft", "smoking");
    public static final ResourceLocation BLASTING = id("minecraft", "blasting");
    public static final ResourceLocation BREWING = id("minecraft", "brewing");
    public static final ResourceLocation FAN_BLASTING = id("create", "fan_blasting");
    public static final ResourceLocation FAN_SMOKING = id("create", "fan_smoking");
    public static final ResourceLocation FAN_WASHING = id("create", "fan_washing");
    public static final ResourceLocation FAN_HAUNTING = id("create", "fan_haunting");
    public static final ResourceLocation MIXING = id("create", "mixing");
    public static final ResourceLocation AUTOMATIC_SHAPELESS = id("create", "automatic_shapeless");
    public static final ResourceLocation AUTOMATIC_BREWING = id("create", "automatic_brewing");
    public static final ResourceLocation PACKING = id("create", "packing");
    public static final ResourceLocation AUTOMATIC_PACKING = id("create", "automatic_packing");
    public static final ResourceLocation COMPACTING = id("create", "compacting");
    public static final ResourceLocation SPOUT_FILLING = id("create", "spout_filling");
    public static final ResourceLocation PRESSING = id("create", "pressing");
    public static final ResourceLocation SAWING = id("create", "sawing");
    public static final ResourceLocation BLOCK_CUTTING = id("create", "block_cutting");
    public static final ResourceLocation MILLING = id("create", "milling");
    public static final ResourceLocation CRUSHING = id("create", "crushing");
    public static final ResourceLocation DEPLOYING = id("create", "deploying");
    public static final ResourceLocation ITEM_APPLICATION = id("create", "item_application");
    public static final ResourceLocation SANDPAPER_POLISHING = id("create", "sandpaper_polishing");
    public static final ResourceLocation AUTOMATIC_SHAPED = id("create", "automatic_shaped");
    public static final ResourceLocation MECHANICAL_CRAFTING = id("create", "mechanical_crafting");
    public static final ResourceLocation SEQUENCED_ASSEMBLY = id("create", "sequenced_assembly");
    public static final ResourceLocation ROLLING = id("createaddition", "rolling");
    public static final ResourceLocation COOKING_POT = id("farmersdelight", "cooking");
    public static final ResourceLocation CUTTING_BOARD = id("farmersdelight", "cutting");
    public static final ResourceLocation GOETY_BRAZIER = id("goety", "brazier");
    public static final ResourceLocation GOETY_CURSED_INFUSER = id("goety", "cursed_infuser");
    public static final ResourceLocation GOETY_BREWING = id("goety", "brewing");
    public static final ResourceLocation GOETY_RITUAL = id("goety", "ritual");

    private static final Map<ResourceLocation, String> CATEGORY_TRANSLATION_KEYS = Map.ofEntries(
            Map.entry(CRAFTING, "create_break.recipe.crafting"),
            Map.entry(FURNACE, "gui.jei.category.smelting"),
            Map.entry(SMOKING, "gui.jei.category.smoking"),
            Map.entry(BLASTING, "gui.jei.category.blasting"),
            Map.entry(BREWING, "gui.jei.category.brewing"),
            Map.entry(FAN_BLASTING, "create.recipe.fan_blasting"),
            Map.entry(FAN_SMOKING, "create.recipe.fan_smoking"),
            Map.entry(FAN_WASHING, "create.recipe.fan_washing"),
            Map.entry(FAN_HAUNTING, "create.recipe.fan_haunting"),
            Map.entry(MIXING, "create.recipe.mixing"),
            Map.entry(AUTOMATIC_SHAPELESS, "create.recipe.automatic_shapeless"),
            Map.entry(AUTOMATIC_BREWING, "create.recipe.automatic_brewing"),
            Map.entry(PACKING, "create.recipe.packing"),
            Map.entry(AUTOMATIC_PACKING, "create.recipe.automatic_packing"),
            Map.entry(COMPACTING, "create.recipe.compacting"),
            Map.entry(SPOUT_FILLING, "create.recipe.spout_filling"),
            Map.entry(PRESSING, "create.recipe.pressing"),
            Map.entry(SAWING, "create.recipe.wood_cutting"),
            Map.entry(BLOCK_CUTTING, "create.recipe.wood_cutting"),
            Map.entry(MILLING, "create.recipe.milling"),
            Map.entry(CRUSHING, "create.recipe.crushing"),
            Map.entry(DEPLOYING, "create.recipe.deploying"),
            Map.entry(ITEM_APPLICATION, "create.recipe.item_application"),
            Map.entry(SANDPAPER_POLISHING, "create.recipe.sandpaper_polishing"),
            Map.entry(AUTOMATIC_SHAPED, "create.recipe.automatic_shaped"),
            Map.entry(MECHANICAL_CRAFTING, "create.recipe.mechanical_crafting"),
            Map.entry(SEQUENCED_ASSEMBLY, "create.recipe.sequenced_assembly"),
            Map.entry(ROLLING, "createaddition.recipe.rolling"),
            Map.entry(COOKING_POT, "jei.farmersdelight.cooking"),
            Map.entry(CUTTING_BOARD, "jei.farmersdelight.cutting"),
            Map.entry(GOETY_BRAZIER, "goety.jei.brazier"),
            Map.entry(GOETY_CURSED_INFUSER, "gui.jei.category.cursed_infuser"),
            Map.entry(GOETY_BREWING, "block.goety.witch_cauldron"),
            Map.entry(GOETY_RITUAL, "goety.jei.ritual")
    );
    private static final List<CategoryMatcher> CATEGORY_MATCHERS = List.of(
            matcher(MIXING, ".create.mixer.", "MixingRecipe"),
            matcher(COMPACTING, ".create.basin.", "CompactingRecipe"),
            matcher(COOKING_POT, ".farmersdelight.cooking.", "CookingPotRecipe"),
            matcher(CUTTING_BOARD, ".farmersdelight.cutting.", "CuttingBoardRecipe"),
            matcher(ROLLING, ".createaddition.rolling.", "RollingRecipe"),
            matcher(SPOUT_FILLING, ".create.spout.", "FillingRecipe"),
            matcher(PRESSING, ".create.press.", "PressingRecipe"),
            matcher(SAWING, ".create.saw.", "CuttingRecipe"),
            matcher(MILLING, ".create.millstone.", "MillingRecipe"),
            matcher(CRUSHING, ".create.crushing.", "CrushingRecipe"),
            matcher(DEPLOYING, null, "DeployerApplicationRecipe"),
            matcher(ITEM_APPLICATION, null, "ItemApplicationRecipe"),
            matcher(SANDPAPER_POLISHING, null, "SandPaperPolishingRecipe"),
            matcher(DEPLOYING, ".create.deployer.", null),
            matcher(SEQUENCED_ASSEMBLY, ".create.sequenced.", "SequencedAssemblyRecipe"),
            matcher(MECHANICAL_CRAFTING, null, "MechanicalCraftingRecipe"),
            matcher(FAN_WASHING, null, "SplashingRecipe"),
            matcher(FAN_HAUNTING, null, "HauntingRecipe")
    );

    private BreakTableRecipeCategories() {
    }

    public static Component name(ResourceLocation categoryId) {
        if (GoetyRitualLinks.isRitualCategory(categoryId)) {
            return GoetyRitualLinks.categoryName(categoryId);
        }

        String translationKey = CATEGORY_TRANSLATION_KEYS.get(categoryId);
        return translationKey == null
                ? Component.literal(categoryId.toString())
                : Component.translatable(translationKey);
    }

    public static ResourceLocation categoryId(BreakTableRecipeOption option) {
        String optionClassName = option.getClass().getName();
        String recipeClassName = option.recipe().getClass().getName();
        RecipeType<?> recipeType = option.recipe().getType();

        if (option instanceof GoetyRitualBreakTableRecipeOption goetyOption) {
            return GoetyRitualLinks.categoryId(goetyOption.craftType());
        }

        if (optionClassName.contains(".goety.brazier.")) {
            return GOETY_BRAZIER;
        }

        if (optionClassName.contains(".goety.cursedinfuser.")) {
            return GOETY_CURSED_INFUSER;
        }

        if (optionClassName.contains(".goety.witchcauldron.")) {
            return GOETY_BREWING;
        }

        if (optionClassName.contains(".minecraft.furnace.")) {
            return FURNACE;
        }

        if (optionClassName.contains(".minecraft.brewing.")) {
            return BREWING;
        }

        if (recipeType == RecipeType.SMELTING || recipeType == RecipeType.BLASTING) {
            return option.getClass() == BreakTableRecipeOption.class ? FAN_BLASTING : BLASTING;
        }

        if (recipeType == RecipeType.SMOKING) {
            return option.getClass() == BreakTableRecipeOption.class ? FAN_SMOKING : SMOKING;
        }

        for (CategoryMatcher matcher : CATEGORY_MATCHERS) {
            if (matcher.matches(optionClassName, recipeClassName)) {
                return matcher.categoryId();
            }
        }

        return CRAFTING;
    }

    public static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }

    public static ResourceLocation parseId(String id) {
        return Objects.requireNonNull(ResourceLocation.tryParse(id), () -> "Invalid recipe category id: " + id);
    }

    private static CategoryMatcher matcher(ResourceLocation categoryId, String optionClassToken, String recipeClassToken) {
        return new CategoryMatcher(categoryId, optionClassToken, recipeClassToken);
    }

    private record CategoryMatcher(
            ResourceLocation categoryId,
            String optionClassToken,
            String recipeClassToken
    ) {
        private boolean matches(String optionClassName, String recipeClassName) {
            return optionClassToken != null && optionClassName.contains(optionClassToken)
                    || recipeClassToken != null && recipeClassName.contains(recipeClassToken);
        }
    }
}

package com.mizi.create_break.jei;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

@JeiPlugin
public class BreakTableJeiPlugin implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return CreateBreak.getResource("jei_plugin");
    }

    public static Optional<IDrawable> getRecipeCategoryIcon(ResourceLocation categoryId) {
        IJeiRuntime currentRuntime = runtime;

        if (currentRuntime == null) {
            return Optional.empty();
        }

        return currentRuntime.getRecipeManager()
                .getRecipeType(categoryId)
                .map(recipeType -> {
                    IRecipeCategory<?> category = currentRuntime.getRecipeManager().getRecipeCategory(recipeType);
                    return category.getIcon();
                });
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                BreakTableJeiRecipeTransferHandler.create(registration.getTransferHelper(), RecipeTypes.CRAFTING),
                RecipeTypes.CRAFTING
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(RecipeTypes.CRAFTING, BlockRegistry.BREAK_TABLE.get());
        registration.addRecipeCatalysts(RecipeTypes.SMELTING, BlockRegistry.BREAK_TABLE.get());
        registration.addRecipeCatalysts(RecipeTypes.BREWING, BlockRegistry.BREAK_TABLE.get());
        registerCreateRecipeCatalysts(registration);
        registerCreateAdditionRecipeCatalysts(registration);
        registerFarmersDelightRecipeCatalysts(registration);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(BreakTableScreen.class, 88, 32, 28, 23, RecipeTypes.CRAFTING);
        registration.addGuiContainerHandler(BreakTableScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(BreakTableScreen screen) {
                return screen.getJeiExclusionAreas();
            }
        });
    }

    private void registerCreateRecipeCatalysts(IRecipeCatalystRegistration registration) {
        addOptionalRecipeCatalyst(registration, "create", "milling", "com.simibubi.create.content.kinetics.crusher.AbstractCrushingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "crushing", "com.simibubi.create.content.kinetics.crusher.AbstractCrushingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "pressing", "com.simibubi.create.content.kinetics.press.PressingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "fan_washing", "com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "fan_smoking", "net.minecraft.world.item.crafting.SmokingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "fan_blasting", "net.minecraft.world.item.crafting.AbstractCookingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "fan_haunting", "com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "mixing", "com.simibubi.create.content.processing.basin.BasinRecipe");
        addOptionalRecipeCatalyst(registration, "create", "automatic_shapeless", "com.simibubi.create.content.processing.basin.BasinRecipe");
        addOptionalRecipeCatalyst(registration, "create", "automatic_brewing", "com.simibubi.create.content.processing.basin.BasinRecipe");
        addOptionalRecipeCatalyst(registration, "create", "packing", "com.simibubi.create.content.processing.basin.BasinRecipe");
        addOptionalRecipeCatalyst(registration, "create", "automatic_packing", "com.simibubi.create.content.processing.basin.BasinRecipe");
        addOptionalRecipeCatalyst(registration, "create", "sawing", "com.simibubi.create.content.kinetics.saw.CuttingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "block_cutting", "com.simibubi.create.compat.jei.category.BlockCuttingCategory$CondensedBlockCuttingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "sandpaper_polishing", "com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "item_application", "com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe");
        addOptionalRecipeCatalyst(registration, "create", "deploying", "com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe");
        addOptionalRecipeCatalyst(registration, "create", "spout_filling", "com.simibubi.create.content.fluids.transfer.FillingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "automatic_shaped", "net.minecraft.world.item.crafting.CraftingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "mechanical_crafting", "net.minecraft.world.item.crafting.CraftingRecipe");
        addOptionalRecipeCatalyst(registration, "create", "sequenced_assembly", "com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe");
    }

    private void registerCreateAdditionRecipeCatalysts(IRecipeCatalystRegistration registration) {
        addOptionalRecipeCatalyst(registration, "createaddition", "rolling", "com.mrh0.createaddition.recipe.rolling.RollingRecipe");
    }

    private void registerFarmersDelightRecipeCatalysts(IRecipeCatalystRegistration registration) {
        addOptionalRecipeCatalyst(registration, "farmersdelight", "cooking", "vectorwing.farmersdelight.common.crafting.CookingPotRecipe");
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private void addOptionalRecipeCatalyst(IRecipeCatalystRegistration registration, String namespace, String path, String recipeClassName) {
        try {
            Class recipeClass = Class.forName(recipeClassName);
            RecipeType<?> recipeType = RecipeType.create(namespace, path, recipeClass);
            registration.addRecipeCatalysts(recipeType, BlockRegistry.BREAK_TABLE.get());
        } catch (ClassNotFoundException | LinkageError ignored) {
            // Optional integrations are only registered when their recipe classes are available.
        }
    }
}

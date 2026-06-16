package com.mizi.create_break.jei;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import com.mizi.create_break.recipe.BreakTableJeiRecipeBinding;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProviders;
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

        for (BreakTableJeiRecipeBinding binding : BreakTableLinkedRecipeProviders.jeiTransferBindings()) {
            addOptionalRecipeTransferHandler(registration, binding);
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(RecipeTypes.CRAFTING, BlockRegistry.BREAK_TABLE.get());
        registration.addRecipeCatalysts(RecipeTypes.SMELTING, BlockRegistry.BREAK_TABLE.get());
        registration.addRecipeCatalysts(RecipeTypes.BREWING, BlockRegistry.BREAK_TABLE.get());

        for (BreakTableJeiRecipeBinding binding : BreakTableLinkedRecipeProviders.jeiRecipeBindings()) {
            addOptionalRecipeCatalyst(registration, binding);
        }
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

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private void addOptionalRecipeTransferHandler(
            IRecipeTransferRegistration registration,
            BreakTableJeiRecipeBinding binding
    ) {
        try {
            Class recipeClass = Class.forName(binding.recipeClassName());
            RecipeType recipeType = RecipeType.create(
                    binding.categoryId().getNamespace(),
                    binding.categoryId().getPath(),
                    recipeClass
            );
            registration.addRecipeTransferHandler(
                    BreakTableJeiRecipeTransferHandler.create(registration.getTransferHelper(), recipeType),
                    recipeType
            );
        } catch (ClassNotFoundException | LinkageError ignored) {
            // Optional integrations are only registered when their recipe classes are available.
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private void addOptionalRecipeCatalyst(
            IRecipeCatalystRegistration registration,
            BreakTableJeiRecipeBinding binding
    ) {
        try {
            Class recipeClass = Class.forName(binding.recipeClassName());
            RecipeType<?> recipeType = RecipeType.create(
                    binding.categoryId().getNamespace(),
                    binding.categoryId().getPath(),
                    recipeClass
            );
            registration.addRecipeCatalysts(recipeType, BlockRegistry.BREAK_TABLE.get());
        } catch (ClassNotFoundException | LinkageError ignored) {
            // Optional integrations are only registered when their recipe classes are available.
        }
    }
}

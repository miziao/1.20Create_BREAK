package com.mizi.create_break.jei;

import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import com.mizi.create_break.network.RememberJeiTransferRecipePayload;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;

public class BreakTableJeiRecipeTransferHandler
        implements IRecipeTransferHandler<BreakTableMenu, RecipeHolder<CraftingRecipe>> {

    private final RecipeType<RecipeHolder<CraftingRecipe>> recipeType;
    private final IRecipeTransferHandler<BreakTableMenu, RecipeHolder<CraftingRecipe>> delegate;

    public static BreakTableJeiRecipeTransferHandler create(
            IRecipeTransferHandlerHelper transferHelper,
            RecipeType<RecipeHolder<CraftingRecipe>> recipeType
    ) {
        IRecipeTransferInfo<BreakTableMenu, RecipeHolder<CraftingRecipe>> transferInfo =
                transferHelper.createBasicRecipeTransferInfo(
                        BreakTableMenu.class,
                        MenuRegistry.BREAK_TABLE_MENU.get(),
                        recipeType,
                        BreakTableMenu.CRAFT_SLOT_START,
                        BreakTableMenu.CRAFT_SLOT_COUNT,
                        BreakTableMenu.INV_SLOT_START,
                        36
                );

        return new BreakTableJeiRecipeTransferHandler(
                recipeType,
                transferHelper.createUnregisteredRecipeTransferHandler(transferInfo)
        );
    }

    private BreakTableJeiRecipeTransferHandler(
            RecipeType<RecipeHolder<CraftingRecipe>> recipeType,
            IRecipeTransferHandler<BreakTableMenu, RecipeHolder<CraftingRecipe>> delegate
    ) {
        this.recipeType = recipeType;
        this.delegate = delegate;
    }

    @Override
    public Class<? extends BreakTableMenu> getContainerClass() {
        return BreakTableMenu.class;
    }

    @Override
    public Optional<MenuType<BreakTableMenu>> getMenuType() {
        return Optional.of(MenuRegistry.BREAK_TABLE_MENU.get());
    }

    @Override
    public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return this.recipeType;
    }

    @Override
    public IRecipeTransferError transferRecipe(
            BreakTableMenu container,
            RecipeHolder<CraftingRecipe> recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer
    ) {
        if (!doTransfer) {
            return this.delegate.transferRecipe(
                    container,
                    recipe,
                    recipeSlots,
                    player,
                    maxTransfer,
                    false
            );
        }

        IRecipeTransferError validationError = this.delegate.transferRecipe(
                container,
                recipe,
                recipeSlots,
                player,
                maxTransfer,
                false
        );

        if (validationError != null) {
            return validationError;
        }

        container.rememberJeiTransferRecipe(recipe.id());
        PacketDistributor.sendToServer(new RememberJeiTransferRecipePayload(recipe.id()));

        return this.delegate.transferRecipe(
                container,
                recipe,
                recipeSlots,
                player,
                maxTransfer,
                true
        );
    }
}
package com.mizi.create_break.jei;

import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import com.mizi.create_break.network.PacketHandler;
import com.mizi.create_break.network.RememberJeiTransferRecipePayload;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Optional;

public class BreakTableJeiRecipeTransferHandler<R extends Recipe<?>> implements IRecipeTransferHandler<BreakTableMenu, R> {
    private final RecipeType<R> recipeType;
    private final IRecipeTransferHandler<BreakTableMenu, R> delegate;

    public static <R extends Recipe<?>> BreakTableJeiRecipeTransferHandler<R> create(
            IRecipeTransferHandlerHelper transferHelper,
            RecipeType<R> recipeType
    ) {
        IRecipeTransferInfo<BreakTableMenu, R> transferInfo = transferHelper.createBasicRecipeTransferInfo(
                BreakTableMenu.class,
                MenuRegistry.BREAK_TABLE_MENU.get(),
                recipeType,
                BreakTableMenu.CRAFT_SLOT_START,
                BreakTableMenu.CRAFT_SLOT_COUNT,
                BreakTableMenu.INV_SLOT_START,
                36
        );

        return new BreakTableJeiRecipeTransferHandler<>(
                recipeType,
                transferHelper.createUnregisteredRecipeTransferHandler(transferInfo)
        );
    }

    private BreakTableJeiRecipeTransferHandler(
            RecipeType<R> recipeType,
            IRecipeTransferHandler<BreakTableMenu, R> delegate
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
    public RecipeType<R> getRecipeType() {
        return this.recipeType;
    }

    @Override
    public IRecipeTransferError transferRecipe(
            BreakTableMenu container,
            R recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer
    ) {
        if (!doTransfer) {
            return this.delegate.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, false);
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

        container.rememberJeiTransferRecipe(recipe.getId());
        PacketHandler.INSTANCE.sendToServer(new RememberJeiTransferRecipePayload(recipe.getId()));
        return this.delegate.transferRecipe(container, recipe, recipeSlots, player, maxTransfer, true);
    }
}

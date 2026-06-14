package com.mizi.create_break.mixins;

import com.illusivesoulworks.polymorph.common.network.client.CPacketPlayerRecipeSelection;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CPacketPlayerRecipeSelection.class, remap = false)
public class PolymorphPlayerRecipeSelectionMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private static void createBreak$selectBreakTableSyntheticRecipe(
            CPacketPlayerRecipeSelection packet,
            ServerPlayer player,
            CallbackInfo ci
    ) {
        ResourceLocation recipeId = packet.recipe();

        if (!isBreakTableSyntheticRecipe(recipeId)) {
            return;
        }

        if (!(player.containerMenu instanceof BreakTableMenu menu)) {
            return;
        }

        if (menu.selectPolymorphRecipe(recipeId)) {
            ci.cancel();
        }
    }

    private static boolean isBreakTableSyntheticRecipe(ResourceLocation recipeId) {
        return "create_break".equals(recipeId.getNamespace());
    }
}

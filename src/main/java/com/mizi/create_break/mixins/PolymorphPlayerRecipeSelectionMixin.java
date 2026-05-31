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
    private static final String SPOUT_FILLING_PATH = "spout_filling/";

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private static void createBreak$selectBreakTableSyntheticRecipe(
            CPacketPlayerRecipeSelection packet,
            ServerPlayer player,
            CallbackInfo ci
    ) {
        ResourceLocation recipeId = packet.recipe();

        if (!"create_break".equals(recipeId.getNamespace()) || !recipeId.getPath().startsWith(SPOUT_FILLING_PATH)) {
            return;
        }

        if (!(player.containerMenu instanceof BreakTableMenu menu)) {
            return;
        }

        if (menu.selectPolymorphRecipe(recipeId)) {
            ci.cancel();
        }
    }
}

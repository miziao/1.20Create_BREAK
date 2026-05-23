package com.mizi.create_break.mixins.client;

import com.illusivesoulworks.polymorph.api.client.widget.OutputWidget;
import com.illusivesoulworks.polymorph.api.client.widget.SelectionWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = SelectionWidget.class, remap = false)
public class SelectionWidgetMixin {
    private static final int BUTTON_SIZE = 25;
    private static final int MAX_COLUMNS = 16;
    private static final int SCREEN_MARGIN = 4;

    @Shadow(remap = false)
    @Final
    private List<OutputWidget> outputWidgets;

    @Shadow(remap = false)
    @Final
    private AbstractContainerScreen<?> containerScreen;

    @Shadow(remap = false)
    private int x;

    @Shadow(remap = false)
    private int y;

    @Inject(method = "updateButtonPositions", at = @At("HEAD"), cancellable = true, remap = false)
    private void createBreak$wrapRecipeButtonsIntoGrid(CallbackInfo ci) {
        int totalButtons = this.outputWidgets.size();
        if (totalButtons <= 0) {
            ci.cancel();
            return;
        }

        int maxColumnsByScreen = Math.max(1, (this.containerScreen.width - SCREEN_MARGIN * 2) / BUTTON_SIZE);
        int columns = Math.max(1, Math.min(Math.min(MAX_COLUMNS, maxColumnsByScreen), totalButtons));
        int rows = (totalButtons + columns - 1) / columns;

        int gridWidth = columns * BUTTON_SIZE;
        int gridHeight = rows * BUTTON_SIZE;

        int startX = this.x - (gridWidth / 2);
        if (columns % 2 == 0) {
            startX += (BUTTON_SIZE / 2) + 1;
        }

        int startY = this.y - gridHeight + BUTTON_SIZE;

        startX = Math.max(SCREEN_MARGIN, Math.min(startX, this.containerScreen.width - SCREEN_MARGIN - gridWidth));
        startY = Math.max(SCREEN_MARGIN, Math.min(startY, this.containerScreen.height - SCREEN_MARGIN - gridHeight));

        for (int index = 0; index < totalButtons; index++) {
            int row = index / columns;
            int column = index % columns;
            OutputWidget widget = this.outputWidgets.get(index);
            widget.setPosition(startX + column * BUTTON_SIZE, startY + row * BUTTON_SIZE);
        }

        ci.cancel();
    }
}

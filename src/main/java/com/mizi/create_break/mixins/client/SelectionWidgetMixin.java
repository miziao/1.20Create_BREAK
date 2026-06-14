package com.mizi.create_break.mixins.client;

import com.illusivesoulworks.polymorph.api.client.widgets.children.OutputWidget;
import com.illusivesoulworks.polymorph.api.client.widgets.children.SelectionWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = SelectionWidget.class, remap = false)
public class SelectionWidgetMixin {
    @Unique
    private static final int createBreak$BUTTON_SIZE = 25;

    @Unique
    private static final int createBreak$MAX_COLUMNS = 16;

    @Unique
    private static final int createBreak$SCREEN_MARGIN = 4;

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

    @Inject(
            method = "updateButtonPositions()V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void createBreak$wrapRecipeButtonsIntoGrid(CallbackInfo ci) {
        int totalButtons = this.outputWidgets.size();

        if (totalButtons <= 0) {
            ci.cancel();
            return;
        }

        int maxColumnsByScreen = Math.max(
                1,
                (this.containerScreen.width - createBreak$SCREEN_MARGIN * 2) / createBreak$BUTTON_SIZE
        );

        int columns = Math.max(
                1,
                Math.min(Math.min(createBreak$MAX_COLUMNS, maxColumnsByScreen), totalButtons)
        );

        int rows = (totalButtons + columns - 1) / columns;

        int gridWidth = columns * createBreak$BUTTON_SIZE;
        int gridHeight = rows * createBreak$BUTTON_SIZE;

        int startX = this.x - gridWidth / 2;

        if (columns % 2 == 0) {
            startX += createBreak$BUTTON_SIZE / 2 + 1;
        }

        int startY = this.y - gridHeight + createBreak$BUTTON_SIZE;

        startX = Math.max(
                createBreak$SCREEN_MARGIN,
                Math.min(startX, this.containerScreen.width - createBreak$SCREEN_MARGIN - gridWidth)
        );

        startY = Math.max(
                createBreak$SCREEN_MARGIN,
                Math.min(startY, this.containerScreen.height - createBreak$SCREEN_MARGIN - gridHeight)
        );

        for (int index = 0; index < totalButtons; index++) {
            int row = index / columns;
            int column = index % columns;

            OutputWidget widget = this.outputWidgets.get(index);

            int buttonX = startX + column * createBreak$BUTTON_SIZE;
            int buttonY = startY + row * createBreak$BUTTON_SIZE;

            widget.setX(buttonX);
            widget.setY(buttonY);
        }

        ci.cancel();
    }
}
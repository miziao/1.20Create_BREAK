package com.mizi.create_break.client.screen;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public class BreakTableScreen extends AbstractContainerScreen<BreakTableMenu> implements RecipeUpdateListener {
    private static final ResourceLocation CRAFTING_TABLE_LOCATION =
            CreateBreak.getResource("textures/gui/break_table_ui.png");
    private static final ResourceLocation RECIPE_BUTTON_LOCATION =
            CreateBreak.getMinecraftResource("textures/gui/recipe_button.png");

    private final RecipeBookComponent recipeBookComponent = new RecipeBookComponent();
    private boolean widthTooNarrow;
    private static final int FLUID_OUTPUT_SLOT_X = 124;
    private static final int FLUID_OUTPUT_SLOT_Y = 57;

    private int lastFluidOutputSlotErrorPulse = -1;
    private int fluidOutputSlotFlashTicks = 0;

    private static final int RESULT_SLOT_X = 124;
    private static final int RESULT_SLOT_Y = 35;

    public BreakTableScreen(BreakTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.widthTooNarrow = this.width < 379;
        if (this.minecraft != null) {
            this.recipeBookComponent.init(this.width, this.height, this.minecraft, this.widthTooNarrow, this.menu);
        }
        this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
        this.addRenderableWidget(new ImageButton(this.leftPos + 5, this.height / 2 - 49, 20, 18,
                0, 0, 19, RECIPE_BUTTON_LOCATION, button -> {
            this.recipeBookComponent.toggleVisibility();
            this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
            button.setPosition(this.leftPos + 5, this.height / 2 - 49);
        }));
        this.addWidget(this.recipeBookComponent);
        this.setInitialFocus(this.recipeBookComponent);
        this.titleLabelX = 29;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.recipeBookComponent.tick();

        int pulse = this.menu.getFluidOutputSlotErrorPulse();

        if (this.lastFluidOutputSlotErrorPulse == -1) {
            this.lastFluidOutputSlotErrorPulse = pulse;
        } else if (pulse != this.lastFluidOutputSlotErrorPulse) {
            this.lastFluidOutputSlotErrorPulse = pulse;
            this.fluidOutputSlotFlashTicks = 20;
        }

        if (this.fluidOutputSlotFlashTicks > 0) {
            this.fluidOutputSlotFlashTicks--;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        if (this.recipeBookComponent.isVisible() && this.widthTooNarrow) {
            this.renderBg(graphics, partialTick, mouseX, mouseY);
            this.recipeBookComponent.render(graphics, mouseX, mouseY, partialTick);
        } else {
            this.recipeBookComponent.render(graphics, mouseX, mouseY, partialTick);
            super.render(graphics, mouseX, mouseY, partialTick);
            this.recipeBookComponent.renderGhostRecipe(graphics, this.leftPos, this.topPos, true, partialTick);
        }
        this.renderFluidOutputSlotFlash(graphics);

        this.renderFluidResult(graphics);
        this.renderFluidResultTooltip(graphics, mouseX, mouseY);

        this.renderTooltip(graphics, mouseX, mouseY);
        this.recipeBookComponent.renderTooltip(graphics, this.leftPos, this.topPos, mouseX, mouseY);
    }

    private void renderFluidResult(GuiGraphics graphics) {
        if (!this.menu.getSlot(BreakTableMenu.RESULT_SLOT).getItem().isEmpty()) {
            return;
        }

        FluidStack fluidStack = this.menu.getFluidResultPreview();
        if (fluidStack.isEmpty()) {
            return;
        }

        if (!this.menu.getCarried().isEmpty()) {
            return;
        }

        IClientFluidTypeExtensions extension = IClientFluidTypeExtensions.of(fluidStack.getFluid());
        ResourceLocation stillTexture = extension.getStillTexture(fluidStack);
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(stillTexture);

        int color = extension.getTintColor(fluidStack);
        float alpha = ((color >> 24) & 0xFF) / 255.0F;
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;

        if (alpha <= 0.0F) {
            alpha = 1.0F;
        }

        graphics.setColor(red, green, blue, alpha);
        graphics.blit(
                this.leftPos + RESULT_SLOT_X,
                this.topPos + RESULT_SLOT_Y,
                0,
                16,
                16,
                sprite
        );
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderFluidResultTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        FluidStack fluidStack = this.menu.getFluidResultPreview();
        if (fluidStack.isEmpty()) {
            return;
        }

        if (!this.isHovering(RESULT_SLOT_X, RESULT_SLOT_Y, 16, 16, mouseX, mouseY)) {
            return;
        }

        graphics.renderTooltip(
                this.font,
                List.of(
                        fluidStack.getDisplayName(),
                        Component.literal(fluidStack.getAmount() + " mB")
                ),
                Optional.empty(),
                mouseX,
                mouseY
        );
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(CRAFTING_TABLE_LOCATION, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        graphics.blit(
                CRAFTING_TABLE_LOCATION,
                this.leftPos + FLUID_OUTPUT_SLOT_X - 1,
                this.topPos + FLUID_OUTPUT_SLOT_Y - 1,
                123,
                34,
                18,
                18
        );
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return (!this.widthTooNarrow || !this.recipeBookComponent.isVisible())
                && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.recipeBookComponent.mouseClicked(mouseX, mouseY, button)) {
            this.setFocused(this.recipeBookComponent);
            return true;
        }
        return this.widthTooNarrow && this.recipeBookComponent.isVisible()
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        boolean outside = mouseX < guiLeft || mouseY < guiTop
                || mouseX >= guiLeft + this.imageWidth
                || mouseY >= guiTop + this.imageHeight;
        return this.recipeBookComponent.hasClickedOutside(mouseX, mouseY, this.leftPos, this.topPos,
                this.imageWidth, this.imageHeight, mouseButton) && outside;
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        super.slotClicked(slot, slotId, mouseButton, type);
        this.recipeBookComponent.slotClicked(slot);
    }

    @Override
    public void recipesUpdated() {
        this.recipeBookComponent.recipesUpdated();
    }

    @Override
    public RecipeBookComponent getRecipeBookComponent() {
        return this.recipeBookComponent;
    }

    public void updateStoredItems(List<ItemStack> items) {
    }

    private void renderFluidOutputSlotFlash(GuiGraphics graphics) {
        if (this.fluidOutputSlotFlashTicks <= 0) {
            return;
        }

        if (this.widthTooNarrow && this.recipeBookComponent.isVisible()) {
            return;
        }

        int alpha = 80 + this.fluidOutputSlotFlashTicks * 5;
        if (alpha > 180) {
            alpha = 180;
        }

        int color = (alpha << 24) | 0xFF3333;

        graphics.fill(
                this.leftPos + FLUID_OUTPUT_SLOT_X - 1,
                this.topPos + FLUID_OUTPUT_SLOT_Y - 1,
                this.leftPos + FLUID_OUTPUT_SLOT_X + 17,
                this.topPos + FLUID_OUTPUT_SLOT_Y + 17,
                color
        );
    }
}

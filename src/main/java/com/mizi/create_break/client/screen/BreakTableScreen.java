package com.mizi.create_break.client.screen;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.jei.BreakTableJeiPlugin;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.network.RequestLinkedRecipesPayload;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeDisplay;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public class BreakTableScreen extends AbstractContainerScreen<BreakTableMenu> implements RecipeUpdateListener {
    private static final ResourceLocation CRAFTING_TABLE_LOCATION =
            CreateBreak.getResource("textures/gui/break_table_ui.png");
    private static final ResourceLocation RECIPE_BUTTON_SPRITE =
            CreateBreak.getMinecraftResource("recipe_book/button");

    private static final WidgetSprites RECIPE_BUTTON_SPRITES =
            new WidgetSprites(RECIPE_BUTTON_SPRITE, RECIPE_BUTTON_SPRITE);

    private final RecipeBookComponent recipeBookComponent = new RecipeBookComponent();
    private boolean widthTooNarrow;
    private static final int FLUID_OUTPUT_SLOT_X = 124;
    private static final int FLUID_OUTPUT_SLOT_Y = 57;

    private int lastFluidOutputSlotErrorPulse = -1;
    private int fluidOutputSlotFlashTicks = 0;

    private static final int RESULT_SLOT_X = 124;
    private static final int RESULT_SLOT_Y = 35;
    private static final int LINKED_RECIPES_PER_PAGE = 8;
    private static final int LINKED_RECIPE_COLUMNS = 2;
    private static final int LINKED_ARROW_WIDTH = 12;
    private static final int LINKED_ARROW_HEIGHT = 24;
    private static final int LINKED_PANEL_WIDTH = 132;
    private static final int LINKED_PANEL_HEIGHT = 160;
    private static final int LINKED_GRID_X = 8;
    private static final int LINKED_GRID_Y = 22;
    private static final int LINKED_CELL_WIDTH = 56;
    private static final int LINKED_CELL_HEIGHT = 25;
    private static final int LINKED_CELL_GAP = 5;
    private static final int LINKED_PAGE_BUTTON_SIZE = 12;
    private static final int COLOR_PANEL_BORDER = 0xFF4B4238;
    private static final int COLOR_PANEL_BACKGROUND = 0xFFF0E6D2;
    private static final int COLOR_CELL_BACKGROUND = 0xFFBFAF91;
    private static final int COLOR_CELL_HOVERED = 0xFFD3C29F;

    private List<BreakTableLinkedRecipeDisplay> linkedRecipes = List.of();
    private boolean linkedRecipePanelOpen;
    private int linkedRecipePage;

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
        this.addRenderableWidget(new ImageButton(
                this.leftPos + 5,
                this.height / 2 - 49,
                20,
                18,
                RECIPE_BUTTON_SPRITES,
                button -> {
                    this.recipeBookComponent.toggleVisibility();
                    this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
                    button.setPosition(this.leftPos + 5, this.height / 2 - 49);
                }
        ));
        this.addWidget(this.recipeBookComponent);
        this.setInitialFocus(this.recipeBookComponent);
        this.titleLabelX = 29;
        this.updateLinkedRecipes(this.menu.getLinkedRecipeDisplays());
        this.requestLinkedRecipeRefresh();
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
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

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
        this.renderLinkedRecipeControls(graphics, mouseX, mouseY);

        this.renderTooltip(graphics, mouseX, mouseY);
        this.renderLinkedRecipeTooltip(graphics, mouseX, mouseY);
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
                        fluidStack.getHoverName(),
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
        if (this.handleLinkedRecipeMouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return this.widthTooNarrow && this.recipeBookComponent.isVisible()
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.shouldShowLinkedRecipeControls()
                && this.linkedRecipePanelOpen
                && this.isLinkedRecipePanelHovered(mouseX, mouseY)
                && this.getLinkedRecipePageCount() > 1) {
            if (scrollY < 0.0D) {
                this.setLinkedRecipePage(this.linkedRecipePage + 1);
            } else if (scrollY > 0.0D) {
                this.setLinkedRecipePage(this.linkedRecipePage - 1);
            }

            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        boolean outside = mouseX < guiLeft || mouseY < guiTop
                || mouseX >= guiLeft + this.imageWidth
                || mouseY >= guiTop + this.imageHeight;
        if (outside && this.isLinkedRecipeControlHovered(mouseX, mouseY)) {
            return false;
        }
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

    public void updateLinkedRecipes(List<BreakTableLinkedRecipeDisplay> recipes) {
        this.linkedRecipes = List.copyOf(recipes);
        this.clampLinkedRecipePage();
    }

    private void renderLinkedRecipeControls(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.shouldShowLinkedRecipeControls()) {
            return;
        }

        if (this.linkedRecipePanelOpen) {
            this.renderLinkedRecipePanel(graphics, mouseX, mouseY);
        }

        this.renderLinkedRecipeArrow(graphics, mouseX, mouseY);
    }

    private void renderLinkedRecipeArrow(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.getLinkedRecipeArrowX();
        int y = this.getLinkedRecipeArrowY();
        boolean hovered = this.isMouseOver(mouseX, mouseY, x, y, LINKED_ARROW_WIDTH, LINKED_ARROW_HEIGHT);
        int background = hovered ? 0xFFF3DFA8 : 0xFFE2C78D;

        graphics.fill(x, y, x + LINKED_ARROW_WIDTH, y + LINKED_ARROW_HEIGHT, COLOR_PANEL_BORDER);
        graphics.fill(x + 1, y + 1, x + LINKED_ARROW_WIDTH - 1, y + LINKED_ARROW_HEIGHT - 1, background);

        int arrowX = x + 4;
        int arrowY = y + 7;
        if (this.linkedRecipePanelOpen) {
            this.drawLeftArrow(graphics, arrowX, arrowY, 0xFF2F251C);
        } else {
            this.drawRightArrow(graphics, arrowX, arrowY, 0xFF2F251C);
        }
    }

    private void renderLinkedRecipePanel(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.getLinkedRecipePanelX();
        int y = this.getLinkedRecipePanelY();

        graphics.fill(x, y, x + LINKED_PANEL_WIDTH, y + LINKED_PANEL_HEIGHT, COLOR_PANEL_BORDER);
        graphics.fill(x + 1, y + 1, x + LINKED_PANEL_WIDTH - 1, y + LINKED_PANEL_HEIGHT - 1, COLOR_PANEL_BACKGROUND);
        graphics.drawString(
                this.font,
                Component.translatable("create_break.linked_recipes.title"),
                x + 8,
                y + 7,
                0x403326,
                false
        );

        if (this.linkedRecipes.isEmpty()) {
            Component empty = Component.translatable("create_break.linked_recipes.empty");
            graphics.drawString(
                    this.font,
                    empty,
                    x + (LINKED_PANEL_WIDTH - this.font.width(empty)) / 2,
                    y + 66,
                    0x6F6254,
                    false
            );
            return;
        }

        int startIndex = this.linkedRecipePage * LINKED_RECIPES_PER_PAGE;
        for (int slot = 0; slot < LINKED_RECIPES_PER_PAGE; slot++) {
            int recipeIndex = startIndex + slot;
            int col = slot % LINKED_RECIPE_COLUMNS;
            int row = slot / LINKED_RECIPE_COLUMNS;
            int cellX = x + LINKED_GRID_X + col * (LINKED_CELL_WIDTH + LINKED_CELL_GAP);
            int cellY = y + LINKED_GRID_Y + row * (LINKED_CELL_HEIGHT + LINKED_CELL_GAP);

            this.renderLinkedRecipeCell(graphics, mouseX, mouseY, cellX, cellY, recipeIndex);
        }

        this.renderLinkedRecipePageControls(graphics, mouseX, mouseY);
    }

    private void renderLinkedRecipeCell(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            int cellX,
            int cellY,
            int recipeIndex
    ) {
        boolean occupied = recipeIndex >= 0 && recipeIndex < this.linkedRecipes.size();
        boolean hovered = occupied && this.isMouseOver(mouseX, mouseY, cellX, cellY, LINKED_CELL_WIDTH, LINKED_CELL_HEIGHT);
        int border = hovered ? 0xFF66523D : COLOR_PANEL_BORDER;
        int background = hovered ? COLOR_CELL_HOVERED : COLOR_CELL_BACKGROUND;

        graphics.fill(cellX, cellY, cellX + LINKED_CELL_WIDTH, cellY + LINKED_CELL_HEIGHT, border);
        graphics.fill(cellX + 1, cellY + 1, cellX + LINKED_CELL_WIDTH - 1, cellY + LINKED_CELL_HEIGHT - 1, background);

        if (!occupied) {
            return;
        }

        BreakTableLinkedRecipeDisplay recipe = this.linkedRecipes.get(recipeIndex);
        this.renderLinkedRecipeCategoryIcon(graphics, recipe, cellX + 20, cellY + 5);
    }

    private void renderLinkedRecipeCategoryIcon(
            GuiGraphics graphics,
            BreakTableLinkedRecipeDisplay recipe,
            int x,
            int y
    ) {
        Optional<IDrawable> icon = BreakTableJeiPlugin.getRecipeCategoryIcon(recipe.categoryId());

        if (icon.isPresent()) {
            this.renderDrawable(graphics, icon.get(), x, y);
            return;
        }

        ItemStack fallbackIcon = recipe.fallbackIcon();
        ItemStack secondaryFallbackIcon = recipe.secondaryFallbackIcon();
        this.renderFallbackRecipeIcon(graphics, fallbackIcon, secondaryFallbackIcon, x, y);
    }

    private void renderFallbackRecipeIcon(GuiGraphics graphics, ItemStack primaryIcon, ItemStack secondaryIcon, int x, int y) {
        if (primaryIcon.isEmpty()) {
            return;
        }

        if (secondaryIcon.isEmpty()) {
            graphics.renderItem(primaryIcon, x, y);
            return;
        }

        graphics.renderItem(primaryIcon, x - 2, y - 2);
        graphics.pose().pushPose();
        graphics.pose().translate(x + 8.0F, y + 8.0F, 100.0F);
        graphics.pose().scale(0.625F, 0.625F, 1.0F);
        graphics.renderItem(secondaryIcon, 0, 0);
        graphics.pose().popPose();
    }

    private void renderDrawable(GuiGraphics graphics, IDrawable drawable, int x, int y) {
        int drawableWidth = Math.max(1, drawable.getWidth());
        int drawableHeight = Math.max(1, drawable.getHeight());
        float scale = Math.min((float) 16 / drawableWidth, (float) 16 / drawableHeight);
        float offsetX = (16 - drawableWidth * scale) / 2.0F;
        float offsetY = (16 - drawableHeight * scale) / 2.0F;

        graphics.pose().pushPose();
        graphics.pose().translate(x + offsetX, y + offsetY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        drawable.draw(graphics, 0, 0);
        graphics.pose().popPose();
    }

    private void renderLinkedRecipePageControls(GuiGraphics graphics, int mouseX, int mouseY) {
        int pageCount = this.getLinkedRecipePageCount();
        if (pageCount <= 1) {
            return;
        }

        int panelX = this.getLinkedRecipePanelX();
        int panelY = this.getLinkedRecipePanelY();
        int y = panelY + LINKED_PANEL_HEIGHT - LINKED_PAGE_BUTTON_SIZE - 7;
        int previousX = panelX + 12;
        int nextX = panelX + LINKED_PANEL_WIDTH - LINKED_PAGE_BUTTON_SIZE - 12;
        boolean canGoPrevious = this.linkedRecipePage > 0;
        boolean canGoNext = this.linkedRecipePage + 1 < pageCount;

        this.renderPageButton(
                graphics,
                previousX,
                y,
                true,
                canGoPrevious,
                canGoPrevious && this.isMouseOver(mouseX, mouseY, previousX, y, LINKED_PAGE_BUTTON_SIZE, LINKED_PAGE_BUTTON_SIZE)
        );
        this.renderPageButton(
                graphics,
                nextX,
                y,
                false,
                canGoNext,
                canGoNext && this.isMouseOver(mouseX, mouseY, nextX, y, LINKED_PAGE_BUTTON_SIZE, LINKED_PAGE_BUTTON_SIZE)
        );

        Component pageText = Component.literal((this.linkedRecipePage + 1) + "/" + pageCount);
        graphics.drawString(
                this.font,
                pageText,
                panelX + (LINKED_PANEL_WIDTH - this.font.width(pageText)) / 2,
                y + 2,
                0x403326,
                false
        );
    }

    private void renderPageButton(
            GuiGraphics graphics,
            int x,
            int y,
            boolean left,
            boolean enabled,
            boolean hovered
    ) {
        int background = !enabled ? 0xFF8F826F : (hovered ? 0xFFF3DFA8 : 0xFFE2C78D);
        int arrowColor = enabled ? 0xFF2F251C : 0xFF5F554A;

        graphics.fill(x, y, x + LINKED_PAGE_BUTTON_SIZE, y + LINKED_PAGE_BUTTON_SIZE, COLOR_PANEL_BORDER);
        graphics.fill(x + 1, y + 1, x + LINKED_PAGE_BUTTON_SIZE - 1, y + LINKED_PAGE_BUTTON_SIZE - 1, background);

        if (left) {
            this.drawLeftArrow(graphics, x + 4, y + 2, arrowColor);
        } else {
            this.drawRightArrow(graphics, x + 4, y + 2, arrowColor);
        }
    }

    private void renderLinkedRecipeTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.shouldShowLinkedRecipeControls()) {
            return;
        }

        if (this.isLinkedRecipeArrowHovered(mouseX, mouseY)) {
            graphics.renderTooltip(
                    this.font,
                    Component.translatable(this.linkedRecipePanelOpen
                            ? "create_break.linked_recipes.collapse"
                            : "create_break.linked_recipes.expand"),
                    mouseX,
                    mouseY
            );
            return;
        }

        if (!this.linkedRecipePanelOpen) {
            return;
        }

        int recipeIndex = this.getHoveredLinkedRecipeIndex(mouseX, mouseY);
        if (recipeIndex < 0) {
            return;
        }

        BreakTableLinkedRecipeDisplay recipe = this.linkedRecipes.get(recipeIndex);
        List<Component> tooltip = new ArrayList<>();

        tooltip.add(recipe.categoryName());
        if (!recipe.fallbackIcon().isEmpty()) {
            tooltip.add(recipe.fallbackIcon().getHoverName().copy().withStyle(ChatFormatting.GRAY));
        }
        if (!recipe.secondaryFallbackIcon().isEmpty()) {
            tooltip.add(recipe.secondaryFallbackIcon().getHoverName().copy().withStyle(ChatFormatting.GRAY));
        }

        graphics.renderTooltip(this.font, tooltip, Optional.empty(), mouseX, mouseY);
    }

    private boolean handleLinkedRecipeMouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !this.shouldShowLinkedRecipeControls()) {
            return false;
        }

        if (this.isLinkedRecipeArrowHovered(mouseX, mouseY)) {
            this.linkedRecipePanelOpen = !this.linkedRecipePanelOpen;
            this.clampLinkedRecipePage();
            if (this.linkedRecipePanelOpen) {
                this.requestLinkedRecipeRefresh();
            }
            return true;
        }

        if (!this.linkedRecipePanelOpen) {
            return false;
        }

        int recipeIndex = this.getHoveredLinkedRecipeIndex(mouseX, mouseY);
        if (recipeIndex >= 0) {
            return true;
        }

        int previousX = this.getPreviousPageButtonX();
        int nextX = this.getNextPageButtonX();
        int pageButtonY = this.getPageButtonY();
        int pageCount = this.getLinkedRecipePageCount();

        if (this.linkedRecipePage > 0
                && this.isMouseOver(mouseX, mouseY, previousX, pageButtonY, LINKED_PAGE_BUTTON_SIZE, LINKED_PAGE_BUTTON_SIZE)) {
            this.setLinkedRecipePage(this.linkedRecipePage - 1);
            return true;
        }

        if (this.linkedRecipePage + 1 < pageCount
                && this.isMouseOver(mouseX, mouseY, nextX, pageButtonY, LINKED_PAGE_BUTTON_SIZE, LINKED_PAGE_BUTTON_SIZE)) {
            this.setLinkedRecipePage(this.linkedRecipePage + 1);
            return true;
        }

        return this.isLinkedRecipePanelHovered(mouseX, mouseY);
    }

    private int getHoveredLinkedRecipeIndex(double mouseX, double mouseY) {
        if (this.linkedRecipes.isEmpty() || !this.isLinkedRecipePanelHovered(mouseX, mouseY)) {
            return -1;
        }

        int panelX = this.getLinkedRecipePanelX();
        int panelY = this.getLinkedRecipePanelY();
        int startIndex = this.linkedRecipePage * LINKED_RECIPES_PER_PAGE;

        for (int slot = 0; slot < LINKED_RECIPES_PER_PAGE; slot++) {
            int col = slot % LINKED_RECIPE_COLUMNS;
            int row = slot / LINKED_RECIPE_COLUMNS;
            int cellX = panelX + LINKED_GRID_X + col * (LINKED_CELL_WIDTH + LINKED_CELL_GAP);
            int cellY = panelY + LINKED_GRID_Y + row * (LINKED_CELL_HEIGHT + LINKED_CELL_GAP);

            if (this.isMouseOver(mouseX, mouseY, cellX, cellY, LINKED_CELL_WIDTH, LINKED_CELL_HEIGHT)) {
                int recipeIndex = startIndex + slot;
                return recipeIndex < this.linkedRecipes.size() ? recipeIndex : -1;
            }
        }

        return -1;
    }

    private boolean shouldShowLinkedRecipeControls() {
        return !this.widthTooNarrow || !this.recipeBookComponent.isVisible();
    }

    private boolean isLinkedRecipeControlHovered(double mouseX, double mouseY) {
        return this.shouldShowLinkedRecipeControls()
                && (this.isLinkedRecipeArrowHovered(mouseX, mouseY)
                || this.linkedRecipePanelOpen && this.isLinkedRecipePanelHovered(mouseX, mouseY));
    }

    private boolean isLinkedRecipeArrowHovered(double mouseX, double mouseY) {
        return this.isMouseOver(
                mouseX,
                mouseY,
                this.getLinkedRecipeArrowX(),
                this.getLinkedRecipeArrowY(),
                LINKED_ARROW_WIDTH,
                LINKED_ARROW_HEIGHT
        );
    }

    private boolean isLinkedRecipePanelHovered(double mouseX, double mouseY) {
        return this.isMouseOver(
                mouseX,
                mouseY,
                this.getLinkedRecipePanelX(),
                this.getLinkedRecipePanelY(),
                LINKED_PANEL_WIDTH,
                LINKED_PANEL_HEIGHT
        );
    }

    private boolean isMouseOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    private int getLinkedRecipeArrowX() {
        return this.leftPos + this.imageWidth + 3;
    }

    private int getLinkedRecipeArrowY() {
        return this.topPos + 9;
    }

    private int getLinkedRecipePanelX() {
        int preferred = this.getLinkedRecipeArrowX() + LINKED_ARROW_WIDTH + 2;
        int max = this.width - LINKED_PANEL_WIDTH - 4;
        return Math.max(4, Math.min(preferred, max));
    }

    private int getLinkedRecipePanelY() {
        int preferred = this.topPos + 4;
        int max = this.height - LINKED_PANEL_HEIGHT - 4;
        return Math.max(4, Math.min(preferred, max));
    }

    private int getPreviousPageButtonX() {
        return this.getLinkedRecipePanelX() + 12;
    }

    private int getNextPageButtonX() {
        return this.getLinkedRecipePanelX() + LINKED_PANEL_WIDTH - LINKED_PAGE_BUTTON_SIZE - 12;
    }

    private int getPageButtonY() {
        return this.getLinkedRecipePanelY() + LINKED_PANEL_HEIGHT - LINKED_PAGE_BUTTON_SIZE - 7;
    }

    private int getLinkedRecipePageCount() {
        return Math.max(1, (this.linkedRecipes.size() + LINKED_RECIPES_PER_PAGE - 1) / LINKED_RECIPES_PER_PAGE);
    }

    public List<Rect2i> getJeiExclusionAreas() {
        List<Rect2i> areas = new ArrayList<>();

        if (!this.shouldShowLinkedRecipeControls() || !this.linkedRecipePanelOpen) {
            return areas;
        }

        areas.add(new Rect2i(
                this.getLinkedRecipePanelX(),
                this.getLinkedRecipePanelY(),
                LINKED_PANEL_WIDTH,
                LINKED_PANEL_HEIGHT
        ));

        return areas;
    }

    private void requestLinkedRecipeRefresh() {
        PacketDistributor.sendToServer(new RequestLinkedRecipesPayload());
    }

    private void setLinkedRecipePage(int page) {
        int pageCount = this.getLinkedRecipePageCount();
        this.linkedRecipePage = Math.max(0, Math.min(page, pageCount - 1));
    }

    private void clampLinkedRecipePage() {
        this.setLinkedRecipePage(this.linkedRecipePage);
    }

    private void drawRightArrow(GuiGraphics graphics, int x, int y, int color) {
        for (int row = 0; row < 9; row++) {
            int width = 1 + Math.min(row, 8 - row);
            graphics.fill(x, y + row, x + width, y + row + 1, color);
        }
    }

    private void drawLeftArrow(GuiGraphics graphics, int x, int y, int color) {
        for (int row = 0; row < 9; row++) {
            int width = 1 + Math.min(row, 8 - row);
            graphics.fill(x + 5 - width, y + row, x + 5, y + row + 1, color);
        }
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

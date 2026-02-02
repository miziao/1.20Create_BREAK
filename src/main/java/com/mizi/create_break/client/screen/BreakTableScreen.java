package com.mizi.create_break.client.screen;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.network.ClickStoredItemPayload;
import com.mizi.create_break.network.PacketHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BreakTableScreen extends AbstractContainerScreen<BreakTableMenu> {
    private static final ResourceLocation BG_TEXTURE = new ResourceLocation(CreateBreak.MODID, "textures/gui/break_table_ui.png");
    private static final ResourceLocation CRAFT_SLOT_TEXTURE = new ResourceLocation(CreateBreak.MODID, "textures/gui/craft_ui.png");
    private static final ResourceLocation ADV_WIDGETS = new ResourceLocation("minecraft", "textures/gui/advancements/widgets.png");

    private EditBox searchBox;
    private List<ItemStack> allStoredItems = new ArrayList<>();
    private List<ItemStack> filteredItems = new ArrayList<>();
    private float scrollOffs = 0;

    public BreakTableScreen(BreakTableMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 194;
        this.imageHeight = 240;
    }

    @Override
    protected void init() {
        super.init();
        this.searchBox = new EditBox(this.font, leftPos + 82, topPos + 6, 80, 10, Component.literal(""));
        this.searchBox.setBordered(false);
        this.searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchBox);
    }

    // 核心修复：添加 updateStoredItems 方法
    public void updateStoredItems(List<ItemStack> items) {
        this.allStoredItems = items;
        onSearchChanged(this.searchBox.getValue());
    }

    private void onSearchChanged(String text) {
        filteredItems = allStoredItems.stream()
                .filter(s -> s.getHoverName().getString().toLowerCase().contains(text.toLowerCase()))
                .toList();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        renderStoredItems(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderStoredItems(GuiGraphics graphics, int mouseX, int mouseY) {
        int startX = leftPos + 8;
        int startY = topPos + 100;

        for (int i = 0; i < 45; i++) {
            int idx = i + (int)(scrollOffs * Math.max(0, (filteredItems.size() / 9.0) - 5)) * 9;
            if (idx < filteredItems.size()) {
                int col = i % 9;
                int row = i / 9;
                int ix = startX + col * 18;
                int iy = startY + row * 18;

                graphics.renderItem(filteredItems.get(idx), ix, iy);
                graphics.renderItemDecorations(this.font, filteredItems.get(idx), ix, iy);

                if (mouseX >= ix && mouseX < ix + 18 && mouseY >= iy && mouseY < iy + 18) {
                    graphics.fill(ix, iy, ix + 16, iy + 16, 0x80FFFFFF);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int startX = leftPos + 8;
        int startY = topPos + 100;
        for (int i = 0; i < 45; i++) {
            int col = i % 9;
            int row = i / 9;
            if (mouseX >= startX + col * 18 && mouseX < startX + col * 18 + 18 &&
                    mouseY >= startY + row * 18 && mouseY < startY + row * 18 + 18) {

                int idx = i + (int)(scrollOffs * Math.max(0, (filteredItems.size() / 9.0) - 5)) * 9;
                if (idx < filteredItems.size()) {
                    PacketHandler.INSTANCE.sendToServer(new ClickStoredItemPayload(idx));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float rows = (float) Math.ceil(filteredItems.size() / 9.0);
        if (rows > 5) {
            this.scrollOffs = Mth.clamp(this.scrollOffs - (float) delta / (rows - 5), 0, 1);
        }
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(BG_TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        int totalSlots = menu.getTotalCraftingSlots();
        for (int i = 0; i < totalSlots; i++) {
            int row = i / 9;
            int col = i % 9;
            graphics.blit(CRAFT_SLOT_TEXTURE, x + 7 + (col * 18), y + 17 + (row * 18), 0, 0, 18, 18, 18, 18);
        }

        if (this.menu.getBlockEntity().isHasMillstone()) {
            int iconX = x - 32;
            int iconY = y + 20;

            graphics.blit(ADV_WIDGETS, iconX, iconY, 0, 0, 26, 26);

            ItemStack millIcon = new ItemStack(Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "millstone"))));
            if (millIcon.isEmpty()) millIcon = new ItemStack(Items.COBBLESTONE);

            graphics.renderFakeItem(millIcon, iconX + 5, iconY + 5);

            if (mouseX >= iconX && mouseX < iconX + 26 && mouseY >= iconY && mouseY < iconY + 26) {
                graphics.renderTooltip(this.font, Component.translatable("create.recipe.milling"), mouseX, mouseY);
            }
        }
    }
}
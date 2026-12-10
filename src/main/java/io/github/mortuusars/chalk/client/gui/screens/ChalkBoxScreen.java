package io.github.mortuusars.chalk.client.gui.screens;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.client.gui.Sprites;
import io.github.mortuusars.chalk.world.inventory.ChalkBoxMenu;
import io.github.mortuusars.chalk.world.item.component.ChalkBoxContents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ChalkBoxScreen extends AbstractInHandContainerScreen<ChalkBoxMenu> {
    public static final ResourceLocation TEXTURE = Chalk.resource("textures/gui/container/chalk_box.png");
    public static final ResourceLocation CHALK_SLOT_PLACEHOLDER_SPRITE = Chalk.resource("chalk_box/chalk_slot_placeholder");
    public static final ResourceLocation GLOWING_SLOT_PLACEHOLDER_SPRITE = Chalk.resource("chalk_box/glowing_slot_placeholder");
    public static final ResourceLocation GLOW_BAR_SPRITE = Chalk.resource("chalk_box/glow_bar");
    public static final ResourceLocation SELECTED_CHALK_SLOT_OVERLAY_SPRITE = Chalk.resource("chalk_box/selected_chalk_slot_overlay");

    public static final int GLOW_BAR_HEIGHT = 18;

    protected final Player player;
    protected int selectedSlot;

    public ChalkBoxScreen(ChalkBoxMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, TEXTURE);
        this.player = playerInventory.player;
    }

    @Override
    protected void init() {
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
        super.init();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        selectedSlot = getMenu().getSelectedSlot();
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (getMenu().isGlowEnabled()) {
            graphics.blit(TEXTURE, leftPos + 133, topPos + 34, imageWidth, 0, 25, 18);
            renderGlowingBar(graphics, mouseX, mouseY, partialTick);
        }

        // Drawn under the items (1.20.1 has no per-slot render hook):
        for (Slot slot : getMenu().slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            if (slot.index == selectedSlot && slot.index < ChalkBoxContents.CHALK_SLOTS) {
                Sprites.blit(graphics, SELECTED_CHALK_SLOT_OVERLAY_SPRITE, x - 2, y - 2, 20, 20);
            }
            if (slot.index < ChalkBoxContents.CHALK_SLOTS && !slot.hasItem()) {
                Sprites.blit(graphics, CHALK_SLOT_PLACEHOLDER_SPRITE, x - 1, y - 1, 18, 18);
            }
            if (getMenu().isGlowEnabled() && slot.index == ChalkBoxContents.GLOWINGS_SLOT && !slot.hasItem()) {
                Sprites.blit(graphics, GLOWING_SLOT_PLACEHOLDER_SPRITE, x - 1, y - 1, 18, 18);
            }
        }
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics guiGraphics, int x, int y) {
        if (getMenu().isGlowEnabled()
              && x >= getLeftPos() + 151 && x <= getLeftPos() + 160
              && y >= getTopPos() + 34 && y <= getTopPos() + 51) {
            int glow = getMenu().getGlow();
            ChatFormatting glowAmountColor = glow > 0
                  ? ChatFormatting.GOLD
                  : ChatFormatting.GRAY;
            guiGraphics.renderTooltip(font, Component.translatable("item.chalk.chalk_box.tooltip.glow",
                  Component.literal(Integer.toString(glow)).withStyle(glowAmountColor)), x, y);
            return;
        }

        super.renderTooltip(guiGraphics, x, y);
    }

    @Override
    protected @NotNull List<Component> getTooltipFromContainerItem(@NotNull ItemStack stack) {
        List<Component> lines = super.getTooltipFromContainerItem(stack);
        @Nullable Slot hovered = hoveredSlot;
        if (hovered != null && hovered.index < ChalkBoxContents.CHALK_SLOTS && hovered.getItem() == stack) {
            lines = new ArrayList<>(lines);
            lines.add(Component.translatable("item.chalk.chalk_box.tooltip.alt_select"));
        }

        return lines;
    }

    protected void renderGlowingBar(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int currentGlow = getMenu().getGlow();
        int maxGlow = getMenu().getMaxGlow();
        int barSize = currentGlow == 0 ? 0
              : currentGlow == maxGlow ? 18
              : 2 + Math.round((currentGlow - 1) * 14f / Math.max(1, maxGlow - 2));
        int glowingBarFillLevel = Math.min(GLOW_BAR_HEIGHT, barSize);
        if (glowingBarFillLevel > 0) {
            Sprites.blit(graphics, GLOW_BAR_SPRITE, 5, 18, 0, 18 - glowingBarFillLevel,
                  getLeftPos() + 153, getTopPos() + 34 + 18 - glowingBarFillLevel, 5, glowingBarFillLevel);
        }
    }

    @Override
    protected void slotClicked(@Nullable Slot slot, int slotId, int mouseButton, @NotNull ClickType type) {
        if (slot != null && Screen.hasAltDown() && slotId >= 0 && slotId < ChalkBoxContents.CHALK_SLOTS && slot.hasItem()) {
            getMenu().setSelectedSlot(slotId);
            slotId += 100;
            assert minecraft != null;
            assert minecraft.gameMode != null;
            minecraft.gameMode.handleInventoryButtonClick(getMenu().containerId, slotId);
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }
}

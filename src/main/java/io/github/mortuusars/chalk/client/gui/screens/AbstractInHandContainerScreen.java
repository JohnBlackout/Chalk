package io.github.mortuusars.chalk.client.gui.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.mortuusars.chalk.client.gui.Sprites;
import io.github.mortuusars.chalk.world.inventory.AbstractInHandContainerMenu;
import io.github.mortuusars.chalk.world.inventory.slot.DisabledSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

public class AbstractInHandContainerScreen<T extends AbstractInHandContainerMenu> extends AbstractContainerScreen<T> {
    private final ResourceLocation texture;

    public AbstractInHandContainerScreen(T menu, Inventory playerInventory, Component title, ResourceLocation texture) {
        super(menu, playerInventory, title);
        this.texture = texture;
    }

    public ResourceLocation getTexture() {
        return texture;
    }

    public int getLeftPos() {
        return leftPos;
    }

    public int getTopPos() {
        return topPos;
    }

    @Override
    protected void init() {
        super.init();
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        updateButtons();
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderSlotsOverlays(guiGraphics);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /**
     * 1.20.1: AbstractContainerScreen#renderSlot is private, so overlays on top of slot items are drawn after the
     * screen is rendered (slot coordinates are relative to leftPos/topPos).
     */
    protected void renderSlotsOverlays(GuiGraphics guiGraphics) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(leftPos, topPos, 0);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                renderSlotOverlays(guiGraphics, slot);
            }
        }
        guiGraphics.pose().popPose();
    }

    protected void updateButtons() {

    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    protected void renderSlotOverlays(GuiGraphics guiGraphics, Slot slot) {
        if (shouldRenderDisabledOverlayOver(slot)) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0, 0, 300);
            RenderSystem.enableBlend();
            Sprites.blit(guiGraphics, DisabledSlot.OVERLAY_SPRITE, slot.x - 1, slot.y - 1, 18, 18);
            RenderSystem.disableBlend();
            guiGraphics.pose().popPose();
        }
    }

    protected boolean shouldRenderDisabledOverlayOver(Slot slot) {
        return slot instanceof DisabledSlot;
    }
}

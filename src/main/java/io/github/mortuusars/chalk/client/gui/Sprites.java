package io.github.mortuusars.chalk.client.gui;

import io.github.mortuusars.chalk.Chalk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * 1.20.1 has no GUI sprite atlas (GuiGraphics#blitSprite is 1.20.2+).
 * Sprites are blitted directly from their texture files (assets/chalk/textures/gui/sprites/...).
 */
public class Sprites {
    private static final Map<String, int[]> SIZES = Map.ofEntries(
          Map.entry("disabled_slot_overlay", new int[]{18, 18}),
          Map.entry("symbol_selection/border_gold", new int[]{18, 18}),
          Map.entry("symbol_selection/border_regular", new int[]{18, 18}),
          Map.entry("symbol_selection/border_hovered", new int[]{18, 18}),
          Map.entry("chalk_box/chalk_slot_placeholder", new int[]{18, 18}),
          Map.entry("chalk_box/glow_bar", new int[]{5, 18}),
          Map.entry("chalk_box/glowing_slot_placeholder", new int[]{18, 18}),
          Map.entry("chalk_box/selected_chalk_slot_overlay", new int[]{20, 20}),
          Map.entry("chalk_box/tooltip_glowing", new int[]{28, 24}),
          Map.entry("chalk_box/tooltip_slots", new int[]{58, 60})
    );

    public static ResourceLocation texture(ResourceLocation sprite) {
        return new ResourceLocation(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
    }

    private static int[] size(ResourceLocation sprite) {
        int[] size = sprite.getNamespace().equals(Chalk.ID) ? SIZES.get(sprite.getPath()) : null;
        return size != null ? size : new int[]{16, 16};
    }

    /**
     * Equivalent of 1.21 GuiGraphics#blitSprite(sprite, x, y, width, height): whole sprite stretched to the given size.
     */
    public static void blit(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
        int[] size = size(sprite);
        graphics.blit(texture(sprite), x, y, width, height, 0, 0, size[0], size[1], size[0], size[1]);
    }

    /**
     * Equivalent of 1.21 GuiGraphics#blitSprite(sprite, textureWidth, textureHeight, u, v, x, y, width, height): part of a sprite.
     */
    public static void blit(GuiGraphics graphics, ResourceLocation sprite, int textureWidth, int textureHeight,
                            int u, int v, int x, int y, int width, int height) {
        graphics.blit(texture(sprite), x, y, u, v, width, height, textureWidth, textureHeight);
    }
}

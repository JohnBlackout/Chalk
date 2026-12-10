package io.github.mortuusars.chalk.world.crafting;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.util.ColorUtils;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Chalk + dyes -> dyed chalk.
 * In 1.21 chalk uses the vanilla armor dyeing recipe (minecraft:dyeable tag) with a mixin that swaps dye colors
 * for the ones from the server config. In 1.20.1 that recipe only works with DyeableLeatherItem, so chalk gets its
 * own recipe with the same color mixing math.
 */
public class ChalkDyeRecipe extends CustomRecipe {
    public ChalkDyeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, @NotNull Level level) {
        ItemStack chalk = ItemStack.EMPTY;
        int dyes = 0;

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.getItem() instanceof ChalkItem) {
                if (!chalk.isEmpty()) {
                    return false;
                }
                chalk = stack;
            } else if (stack.getItem() instanceof DyeItem) {
                dyes++;
            } else {
                return false;
            }
        }

        return !chalk.isEmpty() && dyes > 0;
    }

    @Override
    public @NotNull ItemStack assemble(CraftingContainer container, @NotNull RegistryAccess registryAccess) {
        ItemStack chalk = ItemStack.EMPTY;
        List<DyeItem> dyes = new ArrayList<>();

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.getItem() instanceof ChalkItem) {
                if (!chalk.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                chalk = stack.copy();
                chalk.setCount(1);
            } else if (stack.getItem() instanceof DyeItem dyeItem) {
                dyes.add(dyeItem);
            } else {
                return ItemStack.EMPTY;
            }
        }

        if (chalk.isEmpty() || dyes.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return applyDyes(chalk, dyes);
    }

    /**
     * Same math as vanilla leather/1.21 DyedItemColor#applyDyes, using chalk colors for each dye.
     */
    public static ItemStack applyDyes(ItemStack chalk, List<DyeItem> dyes) {
        int red = 0;
        int green = 0;
        int blue = 0;
        int maxSum = 0;
        int count = 0;

        if (ChalkItem.hasCustomColor(chalk)) {
            int color = ChalkItem.getColor(chalk, 0xFFFFFF);
            int r = ColorUtils.red(color);
            int g = ColorUtils.green(color);
            int b = ColorUtils.blue(color);
            maxSum += Math.max(r, Math.max(g, b));
            red += r;
            green += g;
            blue += b;
            count++;
        }

        for (DyeItem dye : dyes) {
            int color = ChalkItem.getColorFromDye(dye.getDyeColor());
            int r = ColorUtils.red(color);
            int g = ColorUtils.green(color);
            int b = ColorUtils.blue(color);
            maxSum += Math.max(r, Math.max(g, b));
            red += r;
            green += g;
            blue += b;
            count++;
        }

        int avgR = red / count;
        int avgG = green / count;
        int avgB = blue / count;
        float avgMax = (float) maxSum / (float) count;
        float maxAvg = (float) Math.max(avgR, Math.max(avgG, avgB));
        if (maxAvg > 0) {
            avgR = (int) ((float) avgR * avgMax / maxAvg);
            avgG = (int) ((float) avgG * avgMax / maxAvg);
            avgB = (int) ((float) avgB * avgMax / maxAvg);
        }

        int result = (avgR << 16) | (avgG << 8) | avgB;
        ChalkItem.setColor(chalk, result);
        return chalk;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return Chalk.RecipeSerializers.CHALK_DYEING.get();
    }
}

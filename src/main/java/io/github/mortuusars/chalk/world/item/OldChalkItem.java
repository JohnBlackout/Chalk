package io.github.mortuusars.chalk.world.item;

import io.github.mortuusars.chalk.Chalk;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Chalk 1.x item (one per color). Right click converts it into the new dyed chalk, keeping its durability.
 */
public class OldChalkItem extends Item {
    private final DyeColor color;

    public OldChalkItem(DyeColor color, Properties properties) {
        super(properties);
        this.color = color;
    }

    public DyeColor getColor() {
        return this.color;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> lines, @NotNull TooltipFlag tooltipFlag) {
        lines.add(Component.translatable("item.chalk.chalk.tooltip.deprecated").withStyle(ChatFormatting.DARK_RED));
        lines.add(Component.translatable("item.chalk.chalk.tooltip.deprecated_use_to_convert").withStyle(ChatFormatting.DARK_RED));
    }

    // --

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack convertedStack = convert(stack);
        player.setItemInHand(hand, convertedStack);
        level.playSound(player, player.blockPosition(), Chalk.SoundEvents.MARK_REMOVED.get(), SoundSource.PLAYERS, 1f, 1f);
        return InteractionResultHolder.sidedSuccess(convertedStack, level.isClientSide);
    }

    public @NotNull ItemStack convert(ItemStack stack) {
        ItemStack convertedStack = new ItemStack(Chalk.Items.CHALK.get(), stack.getCount());
        if (stack.getTag() != null) {
            convertedStack.setTag(stack.getTag().copy());
        }
        if (getColor() != DyeColor.WHITE) {
            ChalkItem.setColor(convertedStack, ChalkItem.getColorFromDye(getColor()));
        }
        return convertedStack;
    }
}

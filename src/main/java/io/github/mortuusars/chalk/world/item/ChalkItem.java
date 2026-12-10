package io.github.mortuusars.chalk.world.item;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.util.ColorUtils;
import io.github.mortuusars.chalk.world.chalk.Mark;
import io.github.mortuusars.chalk.world.chalk.MarkDrawingContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Single dyeable chalk. 1.20.1: the color is stored like leather armor color (display.color NBT),
 * instead of the 1.21 minecraft:dyed_color component.
 */
public class ChalkItem extends Item implements MarkDrawable {
    public static final String TAG_DISPLAY = "display";
    public static final String TAG_COLOR = "color";

    public ChalkItem(Properties properties) {
        super(properties);
    }

    // -- Color (NBT)

    public static boolean hasCustomColor(ItemStack stack) {
        @Nullable CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC);
    }

    public static int getColor(ItemStack stack, int defaultColor) {
        @Nullable CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, Tag.TAG_ANY_NUMERIC) ? display.getInt(TAG_COLOR) : defaultColor;
    }

    public static void setColor(ItemStack stack, int color) {
        stack.getOrCreateTagElement(TAG_DISPLAY).putInt(TAG_COLOR, ColorUtils.rgb(color));
    }

    public int getColorFromDye(ItemStack stack, DyeColor dye) {
        return getColorFromDye(dye);
    }

    @Override
    public int getMarkDrawingColor(ItemStack stack) {
        return getColor(stack, 0xFFFFFF);
    }

    public int getTintColor(ItemStack stack, int index) {
        return ColorUtils.opaque(getMarkDrawingColor(stack));
    }

    @Override
    public @NotNull String getDescriptionId(@NotNull ItemStack stack) {
        if (Config.get(Config.Server.DYED_CHALK_NAMES)) {
            if (!hasCustomColor(stack)) {
                return "item.chalk.white_chalk";
            }

            @Nullable DyeColor dyeColor = Config.Server.CHALK_COLORS.inverse().get(getColor(stack, 0xFFFFFF));
            if (dyeColor != null) {
                return "item.chalk." + dyeColor.getName() + "_chalk";
            }
        }

        return super.getDescriptionId(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag tooltipFlag) {
        if (!hasCustomColor(stack)) {
            tooltipComponents.add(Component.translatable("item.chalk.chalk.tooltip.dyeable").withStyle(ChatFormatting.GRAY));
        }
    }

    // --

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        if (!Config.get(Config.Server.CAN_EAT)) {
            return InteractionResultHolder.pass(player.getItemInHand(usedHand));
        }
        return super.use(level, player, usedHand);
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();

        if (player == null) {
            return InteractionResult.FAIL;
        }

        MarkDrawingContext drawingContext = createMarkDrawingContext(player, context.getHand(),
              context.getClickLocation(), context.getClickedPos(), context.getClickedFace());

        if (!canDrawMark(player, drawingContext)) {
            return InteractionResult.FAIL;
        }

        if (player.isSecondaryUseActive()) {
            selectSymbolAndDraw(player, drawingContext);
            return InteractionResult.CONSUME;
        }

        if (drawMark(player, drawingContext, createRegularMark(player, drawingContext, stack))) {
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        return InteractionResult.FAIL;
    }

    // -- Drawable

    @Override
    public void onMarkDrawn(Player player, MarkDrawingContext context, Mark mark) {
        MarkDrawable.super.onMarkDrawn(player, context, mark);
        ItemStack stack = player.getItemInHand(context.hand());
        onChalkMarkDrawn(player, context.hand(), stack, context.markPos(), context.markFacing(), mark);
        if (!player.isCreative()) {
            InteractionHand hand = context.hand();
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
    }

    public void onChalkMarkDrawn(Player player, InteractionHand hand, ItemStack stack, BlockPos markPos, Direction markFacing, Mark mark) {
        if (player instanceof ServerPlayer serverPlayer) {
            Chalk.CriteriaTriggers.MARK_DRAWN.trigger(serverPlayer, stack, markPos, mark, markPos.relative(markFacing.getOpposite()));
        }
    }

    // --

    public static int getColorFromDye(DyeColor dye) {
        Integer color = Config.Server.CHALK_COLORS.get(dye);
        return color != null ? color : ColorUtils.dyeTextureColor(dye);
    }

    public static ItemStack create(int color, int damage) {
        ItemStack stack = new ItemStack(Chalk.Items.CHALK.get());
        if (ColorUtils.rgb(color) != 0xFFFFFF) setColor(stack, color);
        if (damage > 0) stack.setDamageValue(damage);
        return stack;
    }
}

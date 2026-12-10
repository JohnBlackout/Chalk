package io.github.mortuusars.chalk.world.item;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.world.chalk.Mark;
import io.github.mortuusars.chalk.world.chalk.MarkDrawingContext;
import io.github.mortuusars.chalk.world.inventory.ChalkBoxMenu;
import io.github.mortuusars.chalk.world.item.component.ChalkBoxContents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class ChalkBoxItem extends Item implements MarkDrawable {
    public ChalkBoxItem(Properties properties) {
        super(properties);
    }

    public @NotNull ChalkBoxContents getContents(ItemStack stack) {
        return ChalkBoxContents.of(stack);
    }

    public ItemStack getSelectedChalk(ItemStack stack) {
        return getContents(stack).getSelectedChalk();
    }

    public int getTintColor(ItemStack stack, int index) {
        if (index != 1) {
            return 0xFFFFFFFF;
        }

        ItemStack selectedChalk = getSelectedChalk(stack);
        if (selectedChalk.isEmpty() || !(selectedChalk.getItem() instanceof ChalkItem chalkItem)) {
            return 0x00000000;
        }

        return chalkItem.getTintColor(selectedChalk, 0);
    }

    // -- Tooltip

    @Override
    public @NotNull Optional<TooltipComponent> getTooltipImage(@NotNull ItemStack stack) {
        ChalkBoxContents contents = getContents(stack);
        return Config.get(Config.Client.CHALK_BOX_TOOLTIP_CONTENTS) && !contents.isEmpty()
              ? Optional.of(contents) : Optional.empty();
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag tooltipFlag) {
        if (!Config.get(Config.Client.CHALK_BOX_TOOLTIP_DETAILS)) {
            return;
        }

        if (!FMLEnvironment.dist.isClient() || !Screen.hasShiftDown()) {
            tooltipComponents.add(Component.translatable("item.chalk.tooltip.hold_for_details"));
        } else {
            tooltipComponents.add(Component.translatable("item.chalk.chalk_box.tooltip.open"));
            tooltipComponents.add(Component.translatable("item.chalk.chalk_box.tooltip.insert"));
            tooltipComponents.add(Component.translatable("item.chalk.chalk_box.tooltip.remove"));
            tooltipComponents.add(Component.translatable("item.chalk.chalk_box.tooltip.change_selected"));
        }
    }

    // -- Bar

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return Config.get(Config.Server.CHALK_BOX_SHOW_DURABILITY_BAR)
              ? getSelectedChalk(stack).isBarVisible()
              : super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return getSelectedChalk(stack).getBarWidth();
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return getSelectedChalk(stack).getBarColor();
    }

    // --

    @Override
    public boolean isEnchantable(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public boolean overrideOtherStackedOnMe(@NotNull ItemStack stack, @NotNull ItemStack other, @NotNull Slot slot,
                                            @NotNull ClickAction action, @NotNull Player player, @NotNull SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }

        ChalkBoxContents contents = getContents(stack);

        // Extract selected
        if (other.isEmpty()) {
            ItemStack selectedChalk = contents.getSelectedChalk();
            if (!selectedChalk.isEmpty()) {
                slot.set(contents.mutable().setItem(contents.selected(), ItemStack.EMPTY).toImmutable(stack));
                access.set(selectedChalk.copy());
                player.level().playSound(player, player.blockPosition(), Chalk.SoundEvents.CHALK_BOX_CHANGE.get(), SoundSource.PLAYERS, 1, 1);
                player.resetAttackStrengthTicker();
                return true;
            }

            ItemStack glowingItem = contents.getItem(ChalkBoxContents.GLOWINGS_SLOT);
            if (Config.get(Config.Server.CHALK_BOX_GLOWING_ENABLED) && !glowingItem.isEmpty()) {
                slot.set(contents.mutable().setItem(ChalkBoxContents.GLOWINGS_SLOT, ItemStack.EMPTY).toImmutable(stack));
                access.set(glowingItem.copy());
                player.level().playSound(player, player.blockPosition(), Chalk.SoundEvents.CHALK_BOX_CHANGE.get(), SoundSource.PLAYERS, 1, 1);
                player.resetAttackStrengthTicker();
                return true;
            }

            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
            return true;
        }

        // Insert chalk
        if (other.getItem() instanceof ChalkItem) {
            for (int i = 0; i < ChalkBoxContents.CHALK_SLOTS; i++) {
                if (contents.getItem(i).isEmpty()) {
                    access.set(ItemStack.EMPTY);
                    slot.set(contents.mutable().setItem(i, other.copy()).toImmutable(stack));
                    player.level().playSound(player, player.blockPosition(), Chalk.SoundEvents.CHALK_BOX_CHANGE.get(), SoundSource.PLAYERS, 1, 1);
                    player.resetAttackStrengthTicker();
                    return true;
                }
            }

            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
            return true;
        }

        // Insert glowing
        if (Config.get(Config.Server.GLOWING_ENABLED) && Config.get(Config.Server.CHALK_BOX_GLOWING_ENABLED) && other.is(Chalk.Tags.Items.GLOWINGS)) {
            ItemStack existing = contents.getItem(ChalkBoxContents.GLOWINGS_SLOT);
            int glowBeforeInsertion = contents.glow();

            if (existing.isEmpty()) {
                access.set(ItemStack.EMPTY);
                slot.set(contents.mutable()
                      .setItem(ChalkBoxContents.GLOWINGS_SLOT, other.copy())
                      .updateGlow()
                      .toImmutable(stack));
            } else if (existing.getCount() >= existing.getMaxStackSize() || !ItemStack.isSameItemSameTags(existing, other)) {
                player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
                return true;
            } else {
                int insertedAmount = Math.min(other.getCount(), existing.getMaxStackSize() - existing.getCount());
                if (insertedAmount <= 0) {
                    return true;
                }

                existing = existing.copy();
                existing.setCount(existing.getCount() + insertedAmount);
                slot.set(contents.mutable()
                      .setItem(ChalkBoxContents.GLOWINGS_SLOT, existing)
                      .updateGlow()
                      .toImmutable(stack));

                other.split(insertedAmount);
                access.set(other);
            }

            player.level().playSound(player, player.blockPosition(), Chalk.SoundEvents.CHALK_BOX_CHANGE.get(), SoundSource.PLAYERS, 1, 1);
            player.resetAttackStrengthTicker();

            if (glowBeforeInsertion < getContents(slot.getItem()).glow()) {
                player.playSound(Chalk.SoundEvents.GLOW_APPLIED.get(), 1f, 1f);
                player.playSound(Chalk.SoundEvents.GLOWING.get(), 1f, 1f);
            }

            return true;
        }

        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
        return true;
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        InteractionHand hand = context.getHand();
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();

        if (player == null) {
            return InteractionResult.FAIL;
        }

        ItemStack selectedChalk = getSelectedChalk(stack);

        if (selectedChalk.isEmpty()) {
            if (player instanceof ServerPlayer serverPlayer) {
                open(serverPlayer, hand);
            }
            player.resetAttackStrengthTicker();
            return InteractionResult.SUCCESS;
        }

        if (!(selectedChalk.getItem() instanceof MarkDrawable)) {
            Chalk.LOGGER.error("Cannot draw mark using a Chalk Box: selected chalk is not a drawable item, but {}.", selectedChalk.getItem());
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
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

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isSecondaryUseActive()) {
            ChalkBoxContents contents = getContents(stack);
            if (contents.getChalkCount() <= 1) {
                player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1f);
                return InteractionResultHolder.fail(stack);
            }

            int newSelected = contents.selected() + 1;
            if (newSelected >= ChalkBoxContents.CHALK_SLOTS) {
                newSelected = 0;
            }
            contents.mutable()
                  .setSelected(newSelected)
                  .toImmutable(stack);

            player.level().playSound(player, player.blockPosition(), Chalk.SoundEvents.CHALK_BOX_CHANGE.get(), SoundSource.PLAYERS, 1, 1);
            player.resetAttackStrengthTicker();

            return InteractionResultHolder.consume(stack);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            open(serverPlayer, hand);
        }
        player.resetAttackStrengthTicker();
        return InteractionResultHolder.consume(stack);
    }

    public void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!(stack.getItem() instanceof ChalkBoxItem)) {
            Chalk.LOGGER.error("Cannot open Chalk Box menu: {} is not a ChalkBoxItem.", stack);
            return;
        }

        // Rewrites Chalk 1.x contents (if any) in the new format before the menu reads them.
        getContents(stack).saveTo(stack);

        Component title = stack.hasCustomHoverName()
              ? stack.getHoverName()
              : Component.translatable("container.chalk.chalk_box");

        SimpleMenuProvider menuProvider = new SimpleMenuProvider((containerID, playerInventory, playerEntity) ->
              new ChalkBoxMenu(containerID, playerInventory, hand), title);

        NetworkHooks.openScreen(player, menuProvider, buffer -> buffer.writeEnum(hand));

        player.level().playSound(null, player.position().x, player.position().y, player.position().z,
              Chalk.SoundEvents.CHALK_BOX_OPEN.get(), SoundSource.PLAYERS,
              0.9f, 0.9f + player.level().random.nextFloat() * 0.2f);
    }

    // -- Drawable

    @Override
    public int getMarkDrawingColor(ItemStack chalkBoxStack) {
        ItemStack chalk = getSelectedChalk(chalkBoxStack);
        return chalk.getItem() instanceof MarkDrawable drawable
              ? drawable.getMarkDrawingColor(chalk)
              : 0xFFFFFFFF;
    }

    @Override
    public boolean shouldDrawGlowingMark(ItemStack chalkBoxStack) {
        return Config.get(Config.Server.CHALK_BOX_GLOWING_ENABLED) && getContents(chalkBoxStack).glow() > 0;
    }

    @Override
    public void onMarkDrawn(Player player, MarkDrawingContext context, Mark mark) {
        MarkDrawable.super.onMarkDrawn(player, context, mark);

        ItemStack chalkBoxStack = player.getItemInHand(context.hand());
        ChalkBoxContents contents = getContents(chalkBoxStack);
        int selectedChalkIndex = contents.selected();
        if (selectedChalkIndex < 0) {
            Chalk.LOGGER.error("Failed to apply Chalk Box onMarkDrawn side effects: no selected chalk. {}", chalkBoxStack.getTag());
            return;
        }

        ItemStack selectedChalk = contents.getItem(selectedChalkIndex).copy();
        if (selectedChalk.getItem() instanceof ChalkItem chalk) {
            chalk.onChalkMarkDrawn(player, context.hand(), selectedChalk, context.markPos(), context.markFacing(), mark);
        }

        if (contents.glow() > 0 && player instanceof ServerPlayer serverPlayer) {
            BlockPos surfacePos = context.surfacePos();
            Chalk.CriteriaTriggers.MARK_GLOWING.trigger(
                  serverPlayer, mark, context.markPos(), player.level().getBlockState(surfacePos).getMapColor(player.level(), surfacePos));
        }

        if (!player.isCreative()) {
            InteractionHand hand = context.hand();
            selectedChalk.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));

            player.setItemInHand(context.hand(), contents.mutable()
                  .setItem(selectedChalkIndex, selectedChalk)
                  .consumeGlow()
                  .toImmutable(chalkBoxStack));
        }
    }
}

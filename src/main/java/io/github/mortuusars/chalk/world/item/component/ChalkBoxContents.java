package io.github.mortuusars.chalk.world.item.component;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import io.github.mortuusars.chalk.world.item.OldChalkItem;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Contents of a chalk box.
 * 1.20.1: stored in the item's NBT under "ChalkBoxContents" instead of the 1.21 data component.
 * Chalk boxes from Chalk 1.x ("Items" + "GlowUses" tags, 8 chalk slots) are read and converted on the fly.
 *
 * @param items    Readonly list of the items. Use {@link #copyItems()} if modification is needed.
 * @param glow     Remaining glow uses.
 * @param selected Slot selected for drawing. Always points to the slot with item or -1 if Chalk Box is empty.
 */
public record ChalkBoxContents(List<ItemStack> items, int glow, int selected) implements TooltipComponent {
    public static final int SLOTS = 10;
    public static final int CHALK_SLOTS = 9;
    public static final int GLOWINGS_SLOT = SLOTS - 1;

    public static final String TAG = "ChalkBoxContents";
    public static final String TAG_ITEMS = "Items";
    public static final String TAG_GLOW = "Glow";
    public static final String TAG_SELECTED = "Selected";
    public static final String TAG_SLOT = "Slot";

    // Chalk 1.x
    private static final String OLD_TAG_ITEMS = "Items";
    private static final String OLD_TAG_GLOW = "GlowUses";
    private static final int OLD_CHALK_SLOTS = 8;
    private static final int OLD_GLOWINGS_SLOT = 8;

    public static final ChalkBoxContents EMPTY = new ChalkBoxContents(Collections.emptyList(), 0, -1);

    public ChalkBoxContents(List<ItemStack> items, int glow, int selected) {
        this.items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(items.size(), SLOTS); i++) {
            this.items.set(i, items.get(i));
        }
        this.glow = Math.max(glow, 0);
        this.selected = correctSelected(selected);
    }

    private int correctSelected(int selected) {
        if (!getItem(selected).isEmpty() && selected < CHALK_SLOTS) {
            return selected;
        }

        if (selected <= -1) {
            for (int i = 0; i < CHALK_SLOTS; i++) {
                if (!getItem(i).isEmpty()) {
                    return i;
                }
            }
            return -1;
        }

        if (selected > CHALK_SLOTS - 1) {
            selected = CHALK_SLOTS - 1;
        }

        for (int index = selected; index < CHALK_SLOTS; index++) {
            if (!getItem(index).isEmpty()) {
                return index;
            }
        }

        for (int index = 0; index < selected; index++) {
            if (!getItem(index).isEmpty()) {
                return index;
            }
        }

        return -1;
    }

    public ChalkBoxContents(List<ItemStack> items, int glow) {
        this(items, glow, 0);
    }

    // -- NBT

    public static ChalkBoxContents of(ItemStack stack) {
        @Nullable CompoundTag stackTag = stack.getTag();
        if (stackTag == null) {
            return EMPTY;
        }

        if (stackTag.contains(TAG, Tag.TAG_COMPOUND)) {
            return load(stackTag.getCompound(TAG));
        }

        if (stackTag.contains(OLD_TAG_ITEMS, Tag.TAG_LIST)) {
            return loadOld(stackTag);
        }

        return EMPTY;
    }

    public static ChalkBoxContents load(CompoundTag tag) {
        List<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            int slot = itemTag.getByte(TAG_SLOT) & 255;
            if (slot < SLOTS) {
                items.set(slot, ItemStack.of(itemTag));
            }
        }
        int glow = tag.getInt(TAG_GLOW);
        int selected = tag.contains(TAG_SELECTED, Tag.TAG_ANY_NUMERIC) ? tag.getInt(TAG_SELECTED) : -1;
        return new ChalkBoxContents(items, glow, selected);
    }

    private static ChalkBoxContents loadOld(CompoundTag stackTag) {
        List<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ListTag list = stackTag.getList(OLD_TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.of(list.getCompound(i));
            if (stack.getItem() instanceof OldChalkItem oldChalkItem) {
                stack = oldChalkItem.convert(stack);
            }
            if (i < OLD_CHALK_SLOTS) {
                items.set(i, stack);
            } else if (i == OLD_GLOWINGS_SLOT) {
                items.set(GLOWINGS_SLOT, stack);
            }
        }
        return new ChalkBoxContents(items, stackTag.getInt(OLD_TAG_GLOW), -1);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte(TAG_SLOT, (byte) i);
                stack.save(itemTag);
                list.add(itemTag);
            }
        }
        tag.put(TAG_ITEMS, list);
        if (glow > 0) {
            tag.putInt(TAG_GLOW, glow);
        }
        tag.putInt(TAG_SELECTED, selected);
        return tag;
    }

    public void saveTo(ItemStack stack) {
        CompoundTag stackTag = stack.getOrCreateTag();
        // Remove Chalk 1.x data, if any. It's converted when read.
        stackTag.remove(OLD_TAG_ITEMS);
        stackTag.remove(OLD_TAG_GLOW);
        stackTag.put(TAG, save());
    }

    public ChalkBoxContents.Mutable mutable() {
        return new Mutable(this);
    }

    // --

    public boolean isEmpty() {
        return this == EMPTY || items().isEmpty() || items().stream().allMatch(ItemStack::isEmpty);
    }

    public int size() {
        return items.size();
    }

    public boolean hasChalks() {
        return items().stream().anyMatch(s -> s.getItem() instanceof ChalkItem);
    }

    public int getChalkCount() {
        int count = 0;
        for (int i = 0; i < CHALK_SLOTS; i++) {
            if (!getItem(i).isEmpty()) count++;
        }
        return count;
    }

    /**
     * Items should not be modified. Use {@link ChalkBoxContents#copyItems()} if modification is needed.
     */
    @Override
    public List<ItemStack> items() {
        return items;
    }

    /**
     * Item should not be modified. Copy the stack if modification is needed.
     */
    public @NotNull ItemStack getItem(int index) {
        return index >= 0 && index < size() ? items.get(index) : ItemStack.EMPTY;
    }

    /**
     * Returned item can be modified safely.
     */
    public @NotNull ItemStack copyItem(int index) {
        return getItem(index).copy();
    }

    /**
     * Returned items can be modified safely.
     */
    public List<ItemStack> copyItems() {
        List<ItemStack> copies = new ArrayList<>(items.size());
        for (ItemStack item : items) {
            copies.add(item.copy());
        }
        return copies;
    }

    public ItemStack getSelectedChalk() {
        return getItem(selected);
    }

    // --

    public ChalkBoxContents withGlow(int glow) {
        return new ChalkBoxContents(items, glow, selected);
    }

    public ChalkBoxContents withSelected(int selected) {
        return new ChalkBoxContents(items, glow, selected);
    }

    // --

    @Override
    public boolean equals(Object another) {
        if (this == another) return true;
        if (!(another instanceof ChalkBoxContents anotherContents)) return false;
        if (glow != anotherContents.glow() || items.size() != anotherContents.items.size()) return false;
        for (int i = 0; i < items.size(); i++) {
            if (!ItemStack.matches(items.get(i), anotherContents.items.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int hash = glow;
        for (ItemStack item : items) {
            hash = hash * 31 + (item.isEmpty() ? 0 : item.getItem().hashCode() * 31 + item.getCount());
        }
        return hash;
    }

    @Override
    public @NotNull String toString() {
        return "ChalkBoxContents{" +
              "items=" + items +
              ", glow=" + glow +
              ", selected=" + selected +
              '}';
    }

    // --

    public static boolean canHold(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOTS) {
            return false;
        } else if (!stack.getItem().canFitInsideContainerItems()) {
            return false;
        } else if (slot == GLOWINGS_SLOT) {
            return Config.get(Config.Server.GLOWING_ENABLED) && Config.get(Config.Server.CHALK_BOX_GLOWING_ENABLED) && stack.is(Chalk.Tags.Items.GLOWINGS);
        } else {
            return stack.getItem() instanceof ChalkItem;
        }
    }

    public static boolean canHold(ItemStack stack) {
        if (!stack.getItem().canFitInsideContainerItems()) {
            return false;
        }
        return stack.getItem() instanceof ChalkItem
              || (Config.get(Config.Server.GLOWING_ENABLED)
                  && Config.get(Config.Server.CHALK_BOX_GLOWING_ENABLED)
                  && stack.is(Chalk.Tags.Items.GLOWINGS));
    }

    public static class Mutable {
        private List<ItemStack> items;
        private int glow;
        private int selected;

        public Mutable(ChalkBoxContents contents) {
            this.items = new ArrayList<>(contents.copyItems());
            this.glow = contents.glow;
            this.selected = contents.selected;
        }

        public ChalkBoxContents toImmutable() {
            return new ChalkBoxContents(items, glow, selected);
        }

        public ItemStack toImmutable(ItemStack stack) {
            new ChalkBoxContents(items, glow, selected).saveTo(stack);
            return stack;
        }

        public Mutable setItems(Container container) {
            for (int i = 0; i < items.size(); i++) {
                items.set(i, container.getItem(i).copy());
            }
            return this;
        }

        public Mutable setItems(List<ItemStack> items) {
            this.items = new ArrayList<>(items);
            return this;
        }

        public Mutable setItem(int index, ItemStack item) {
            items.set(index, item);
            return this;
        }

        public Mutable consumeGlow() {
            glow -= 1;
            return updateGlow();
        }

        public Mutable updateGlow() {
            if (glow <= 0 && !items.get(GLOWINGS_SLOT).isEmpty()) {
                items.get(GLOWINGS_SLOT).shrink(1);
                glow = Config.get(Config.Server.CHALK_BOX_GLOWING_AMOUNT_PER_ITEM);
            }
            return this;
        }

        public Mutable setSelected(int slot) {
            selected = slot;
            return this;
        }
    }
}

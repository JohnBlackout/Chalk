package io.github.mortuusars.chalk.world.chalk;

import com.google.common.base.Preconditions;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.stream.IntStream;

public class MarkSet {
    private final Mark[] marks;
    private int mask;

    public MarkSet(Mark[] marks) {
        Preconditions.checkState(marks.length == 6, "MarkSet should always have 6 marks.");
        this.marks = marks;
        mask = 0;
        for (int i = 0; i < 6; i++) {
            if (marks[i] != null) {
                mask |= 1 << i;
            }
        }
    }

    public MarkSet() {
        this(new Mark[6]);
    }

    // -- NBT: {"down": {...}, "north": {...}, ...} (same layout as Chalk 2.0)

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        forEach((direction, mark) -> tag.put(direction.getSerializedName(), mark.save()));
        return tag;
    }

    public static MarkSet load(CompoundTag tag, RegistryAccess registryAccess) {
        Mark[] marks = new Mark[6];
        for (Direction direction : Direction.values()) {
            if (tag.contains(direction.getSerializedName(), Tag.TAG_COMPOUND)) {
                marks[direction.get3DDataValue()] = Mark.load(tag.getCompound(direction.getSerializedName()), registryAccess);
            }
        }
        return new MarkSet(marks);
    }

    // --

    public @Nullable Mark get(Direction face) {
        return marks[face.get3DDataValue()];
    }

    public @Nullable Mark get(int index) {
        if (index < 0 || index >= 6) return null;
        return marks[index];
    }

    public void set(Direction face, @NotNull Mark mark) {
        marks[face.get3DDataValue()] = mark;
        mask |= 1 << face.get3DDataValue();
    }

    public void remove(Direction face) {
        marks[face.get3DDataValue()] = null;
        mask &= ~(1 << face.get3DDataValue());
    }

    public int[] getIndices() {
        return IntStream.range(0, marks.length)
              .filter(i -> marks[i] != null)
              .toArray();
    }

    public int getMask() {
        return mask;
    }

    public boolean isEmpty() {
        return mask == 0;
    }

    public int getCount() {
        int count = 0;
        for (Mark mark : marks) {
            if (mark != null) {
                count++;
            }
        }
        return count;
    }

    public void forEach(BiConsumer<Direction, Mark> consumer) {
        for (int i = 0; i < 6; i++) {
            @Nullable Mark mark = marks[i];
            if (mark != null) {
                consumer.accept(Direction.from3DDataValue(i), mark);
            }
        }
    }

    public Mark[] copyArray() {
        return marks.clone();
    }
}

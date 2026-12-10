package io.github.mortuusars.chalk.world.block;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.world.chalk.MarkSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MarkBlockEntity extends BlockEntity {
    protected MarkSet marks = new MarkSet();

    /**
     * Marks read from NBT before the level (and therefore the mark symbol registry) was available.
     * In 1.20.1 chunk loading calls load() before setLevel().
     */
    protected @Nullable CompoundTag pendingMarks;

    protected MarkBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public MarkBlockEntity(BlockPos pos, BlockState blockState) {
        super(Chalk.BlockEntityTypes.MARK.get(), pos, blockState);
    }

    public MarkSet getMarks() {
        return marks;
    }

    public void marksChanged() {
        if (getBlockState().getBlock() instanceof MarkBlock markBlock) {
            assert getLevel() != null;
            markBlock.recheckAndUpdate(getLevel(), getBlockPos());
        }
        setChanged();
        if (level != null) {
            // Forces client to update
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        @Nullable CompoundTag tag = packet.getTag();
        if (tag != null) {
            load(tag);
        }
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    // --

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.builder().with(MarkModelProperties.MARKS, marks.copyArray()).build();
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (pendingMarks != null) {
            CompoundTag tag = pendingMarks;
            pendingMarks = null;
            decodeMarks(tag);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        if (pendingMarks != null) {
            tag.put("Marks", pendingMarks.copy());
        } else {
            tag.put("Marks", marks.save());
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Marks", Tag.TAG_COMPOUND)) {
            CompoundTag marksTag = tag.getCompound("Marks");
            if (level == null) {
                pendingMarks = marksTag.copy();
            } else {
                decodeMarks(marksTag);
            }
        }
    }

    protected void decodeMarks(CompoundTag marksTag) {
        if (level == null) {
            return;
        }

        try {
            marks = MarkSet.load(marksTag, level.registryAccess());
        } catch (Exception e) {
            Chalk.LOGGER.error("Failed to load chalk marks at {}: {}", getBlockPos(), e.toString());
            return;
        }

        if (level.isClientSide) {
            requestModelDataUpdate();
            // Updates model on the client
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}

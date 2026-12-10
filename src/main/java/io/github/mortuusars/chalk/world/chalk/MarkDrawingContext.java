package io.github.mortuusars.chalk.world.chalk;

import io.github.mortuusars.chalk.util.GridCell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public record MarkDrawingContext(InteractionHand hand, Vec3 clickLocation, BlockPos markPos, Direction markFacing) {
    public void toBuffer(FriendlyByteBuf buffer) {
        buffer.writeEnum(hand);
        buffer.writeDouble(clickLocation.x);
        buffer.writeDouble(clickLocation.y);
        buffer.writeDouble(clickLocation.z);
        buffer.writeBlockPos(markPos);
        buffer.writeEnum(markFacing);
    }

    public static MarkDrawingContext fromBuffer(FriendlyByteBuf buffer) {
        return new MarkDrawingContext(
              buffer.readEnum(InteractionHand.class),
              new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
              buffer.readBlockPos(),
              buffer.readEnum(Direction.class));
    }

    public GridCell clickedCell() {
        return GridCell.fromClickLocation(clickLocation, markFacing);
    }

    public BlockPos surfacePos() {
        return markPos.relative(markFacing.getOpposite());
    }
}

package io.github.mortuusars.chalk.network.packet;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.world.block.MarkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record DestroyMarkServerboundPacket(BlockPos pos, Direction face) {
    public void toBuffer(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeEnum(face);
    }

    public static DestroyMarkServerboundPacket fromBuffer(FriendlyByteBuf buffer) {
        return new DestroyMarkServerboundPacket(buffer.readBlockPos(), buffer.readEnum(Direction.class));
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true);

        ServerPlayer player = context.getSender();
        if (player == null) {
            Chalk.LOGGER.error("Cannot handle DestroyMark packet: sender is null.");
            return;
        }

        double reach = player.getAttributeValue(ForgeMod.BLOCK_REACH.get()) + 1.0;
        if (player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > reach * reach) {
            Chalk.LOGGER.error("Cannot destroy mark: player is not in range: Player: [{}], Mark: [{}].",
                  player.blockPosition().toShortString(), pos.toShortString());
            return;
        }

        if (player.blockActionRestricted(player.level(), pos, player.gameMode.getGameModeForPlayer())) {
            Chalk.LOGGER.error("Cannot destroy mark: block action restricted: Player: [{}], Mark: [{}].",
                  player.blockPosition().toShortString(), pos.toShortString());
            return;
        }

        if (player.level().getBlockState(pos).getBlock() instanceof MarkBlock markBlock) {
            markBlock.removeMarkWithEffects(player.level(), pos, face);
        }
    }
}

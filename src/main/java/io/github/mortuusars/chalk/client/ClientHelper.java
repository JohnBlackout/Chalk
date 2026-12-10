package io.github.mortuusars.chalk.client;

import io.github.mortuusars.chalk.network.ChalkPackets;
import io.github.mortuusars.chalk.network.packet.DestroyMarkServerboundPacket;
import io.github.mortuusars.chalk.world.block.MarkBlock;
import io.github.mortuusars.chalk.world.chalk.DrawnMark;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class ClientHelper {
    /**
     * @return true if the click was on a mark block and was handled (only the targeted mark gets removed).
     */
    public static boolean handleCreativeStartDestroyBlock(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return false;
        }

        if (minecraft.hitResult instanceof BlockHitResult hitResult
              && hitResult.getType() != HitResult.Type.MISS
              && level.getWorldBorder().isWithinBounds(pos)
              && level.getBlockState(pos).getBlock() instanceof MarkBlock) {
            if (((Object) MarkBlock.getMarkAt(level, hitResult.getLocation())) instanceof DrawnMark mark) {
                ChalkPackets.sendToServer(new DestroyMarkServerboundPacket(pos, mark.facing()));
            }

            return true;
        }

        return false;
    }

    public static void attackMarkBlock(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        if (minecraft.hitResult instanceof BlockHitResult hitResult
              && hitResult.getType() != HitResult.Type.MISS
              && level.getWorldBorder().isWithinBounds(pos)
              && level.getBlockState(pos).getBlock() instanceof MarkBlock
              && ((Object) MarkBlock.getMarkAt(level, hitResult.getLocation())) instanceof DrawnMark mark) {
            ChalkPackets.sendToServer(new DestroyMarkServerboundPacket(pos, mark.facing()));
        }
    }
}

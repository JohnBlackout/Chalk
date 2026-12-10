package io.github.mortuusars.chalk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.client.gui.screens.SymbolSelectScreen;
import io.github.mortuusars.chalk.world.block.MarkBlock;
import io.github.mortuusars.chalk.world.chalk.DrawnMark;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client Forge events replacing the 1.21 client mixins:
 * creative_mark_breaking, keep_sneaking_while_selecting and single_mark_outline.
 */
@Mod.EventBusSubscriber(modid = Chalk.ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {
    /**
     * Creative left click destroys the whole block. Remove only the targeted mark instead.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()
              && event.getEntity().isCreative()
              && level.getBlockState(event.getPos()).getBlock() instanceof MarkBlock
              && event.getEntity() == Minecraft.getInstance().player) {
            ClientHelper.handleCreativeStartDestroyBlock(event.getPos());
            event.setCanceled(true);
        }
    }

    /**
     * Keeps the player sneaking while the symbol selection screen is open (key presses are released when a screen opens).
     */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (Minecraft.getInstance().screen instanceof SymbolSelectScreen) {
            event.getInput().shiftKeyDown = true;
        }
    }

    /**
     * Outline only the mark that the player is looking at, not all marks in the block.
     */
    @SubscribeEvent
    public static void onRenderHighlight(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        BlockHitResult hitResult = event.getTarget();
        BlockPos pos = hitResult.getBlockPos();
        if (!(minecraft.level.getBlockState(pos).getBlock() instanceof MarkBlock)
              || !(((Object) MarkBlock.getMarkAt(minecraft.level, hitResult.getLocation())) instanceof DrawnMark mark)) {
            return;
        }

        event.setCanceled(true);

        VoxelShape shape = MarkBlock.SHAPES[mark.facing().get3DDataValue()];
        Vec3 camera = event.getCamera().getPosition();
        double x = pos.getX() - camera.x;
        double y = pos.getY() - camera.y;
        double z = pos.getZ() - camera.z;

        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.lines());
        PoseStack.Pose pose = event.getPoseStack().last();

        shape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> {
            float dx = (float) (maxX - minX);
            float dy = (float) (maxY - minY);
            float dz = (float) (maxZ - minZ);
            float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (length > 0) {
                dx /= length;
                dy /= length;
                dz /= length;
            }
            consumer.vertex(pose.pose(), (float) (minX + x), (float) (minY + y), (float) (minZ + z))
                  .color(0f, 0f, 0f, 0.4f)
                  .normal(pose.normal(), dx, dy, dz)
                  .endVertex();
            consumer.vertex(pose.pose(), (float) (maxX + x), (float) (maxY + y), (float) (maxZ + z))
                  .color(0f, 0f, 0f, 0.4f)
                  .normal(pose.normal(), dx, dy, dz)
                  .endVertex();
        });
    }
}

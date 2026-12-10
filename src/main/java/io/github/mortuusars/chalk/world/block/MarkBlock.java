package io.github.mortuusars.chalk.world.block;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.client.ClientHelper;
import io.github.mortuusars.chalk.util.ColorUtils;
import io.github.mortuusars.chalk.util.ParticleUtils;
import io.github.mortuusars.chalk.util.PositionUtils;
import io.github.mortuusars.chalk.world.chalk.DrawnMark;
import io.github.mortuusars.chalk.world.chalk.Mark;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import io.github.mortuusars.chalk.world.item.MarkDrawable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Optional;

@SuppressWarnings("deprecation")
public class MarkBlock extends BaseEntityBlock {
    public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");

    public static final VoxelShape SHAPE_DOWN = Block.box(1.5D, 15.5D, 1.5D, 14.5D, 16D, 14.5D);
    public static final VoxelShape SHAPE_UP = Block.box(1.5D, 0D, 1.5D, 14.5D, 0.5D, 14.5D);
    public static final VoxelShape SHAPE_NORTH = Block.box(1.5D, 1.5D, 15.5D, 14.5D, 14.5D, 16D);
    public static final VoxelShape SHAPE_SOUTH = Block.box(1.5D, 1.5D, 0D, 14.5D, 14.5D, 0.5D);
    public static final VoxelShape SHAPE_WEST = Block.box(15.5D, 1.5D, 1.5D, 16D, 14.5D, 14.5D);
    public static final VoxelShape SHAPE_EAST = Block.box(0D, 1.5D, 1.5D, 0.5D, 14.5D, 14.5D);

    public static final VoxelShape[] SHAPES = new VoxelShape[]{
          SHAPE_DOWN,
          SHAPE_UP,
          SHAPE_NORTH,
          SHAPE_SOUTH,
          SHAPE_WEST,
          SHAPE_EAST
    };

    public static final VoxelShape[] COMBINED_SHAPES = Util.make(new VoxelShape[64], shapes -> {
        for (int mask = 0; mask < 64; mask++) {
            VoxelShape shape = Shapes.empty();
            for (int i = 0; i < 6; i++) {
                if ((mask & (1 << i)) != 0) {
                    shape = Shapes.or(shape, SHAPES[i]);
                }
            }
            shapes[mask] = shape;
        }
    });

    public MarkBlock(Properties properties) {
        super(properties);
        registerDefaultState(getStateDefinition().any()
              .setValue(GLOWING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GLOWING);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MarkBlockEntity(pos, state);
    }

    // --

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return level.getBlockEntity(pos) instanceof MarkBlockEntity markBlockEntity
              ? COMBINED_SHAPES[markBlockEntity.getMarks().getMask()]
              : Shapes.empty();
    }

    @Override
    public boolean canSurvive(@NotNull BlockState state, LevelReader level, @NotNull BlockPos pos) {
        return !(level.getBlockEntity(pos) instanceof MarkBlockEntity markBlockEntity) || !markBlockEntity.getMarks().isEmpty();
    }

    @Override
    public void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Block block, @NotNull BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        recheckAndUpdate(level, pos);
    }

    public void recheckAndUpdate(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof MarkBlockEntity blockEntity)) {
            return;
        }

        boolean glowing = false;

        for (int i = 0; i < 6; i++) {
            @Nullable Mark mark = blockEntity.getMarks().get(i);
            if (mark != null) {
                Direction facing = Direction.from3DDataValue(i);
                if (!canMarkSurvive(level, pos, facing)) {
                    removeMarkWithEffects(level, pos, facing);
                } else if (mark.glowing()) {
                    glowing = true;
                }
            }
        }

        if (blockEntity.getMarks().isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof MarkBlock && state.getValue(GLOWING) != glowing) {
                level.setBlock(pos, state.setValue(GLOWING, glowing), UPDATE_ALL_IMMEDIATE);
            }
        }
    }

    public boolean canMarkSurvive(Level level, BlockPos pos, Direction facing) {
        BlockPos surfacePos = pos.relative(facing.getOpposite());
        BlockState surfaceBlockState = level.getBlockState(surfacePos);
        return !surfaceBlockState.is(Chalk.Tags.Blocks.CHALK_CANNOT_DRAW_ON)
              && surfaceBlockState.isFaceSturdy(level, surfacePos, facing);
    }

    @Override
    public void animateTick(@NotNull BlockState blockState, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (Config.get(Config.Common.GLOWING_MARK_PARTICLES) && level.getBlockEntity(pos) instanceof MarkBlockEntity markBlockEntity) {
            markBlockEntity.getMarks().forEach((facing, mark) -> {
                if (mark.glowing() && random.nextInt(90) == 0) {
                    ParticleUtils.spawnParticle(level, ParticleTypes.END_ROD, PositionUtils.blockCenterOffsetToFace(pos, facing,
                          0.33f), new Vector3f(0f, facing == Direction.DOWN ? -0.005f : 0.015f, 0f), 1);
                }
            });
        }
    }

    // -- Interact

    @Override
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        ItemStack usedStack = player.getItemInHand(hand);

        if (Config.get(Config.Server.GLOWING_ENABLED)
              && usedStack.is(Chalk.Tags.Items.GLOWINGS)
              && level.getBlockEntity(pos) instanceof MarkBlockEntity blockEntity
              && ((Object) getMarkAt(level, hitResult.getLocation())) instanceof DrawnMark drawnMark
              && !drawnMark.mark().glowing()) {
            Direction facing = drawnMark.facing();
            Mark existingMark = drawnMark.mark();

            if (!player.isCreative()) {
                usedStack.shrink(1);
            }

            level.playSound(null, pos, Chalk.SoundEvents.GLOW_APPLIED.get(), SoundSource.BLOCKS, 1f, 1f);
            level.playSound(null, pos, Chalk.SoundEvents.GLOWING.get(), SoundSource.BLOCKS, 0.8f, 1f);
            ParticleUtils.spawnParticle(level, ParticleTypes.END_ROD, PositionUtils.blockCenterOffsetToFace(pos, facing, 0.3f),
                  new Vector3f(0f, 0.03f, 0f), 2);

            Mark mark = existingMark.withGlowing(true);
            blockEntity.getMarks().set(facing, mark);
            blockEntity.marksChanged();

            if (player instanceof ServerPlayer serverPlayer) {
                BlockPos surfacePos = pos.relative(facing.getOpposite());
                Chalk.CriteriaTriggers.MARK_GLOWING.trigger(
                      serverPlayer, mark, pos, level.getBlockState(surfacePos).getMapColor(level, pos));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return pick(player, level, target);
    }

    public ItemStack pick(Player player, BlockGetter level, HitResult hitResult) {
        if (((Object) getMarkAt(level, hitResult.getLocation())) instanceof DrawnMark mark) {
            int color = mark.mark().color();
            return MarkDrawable.findMatching(player.getInventory(), color, player.isCreative()
                  ? () -> ChalkItem.create(color, 0)
                  : null);
        }
        return MarkDrawable.findMatching(player.getInventory(), 0x000000);
    }

    public void removeMarkWithEffects(Level level, BlockPos pos, Direction facing) {
        if (level.getBlockEntity(pos) instanceof MarkBlockEntity blockEntity
              && ((Object) blockEntity.getMarks().get(facing)) instanceof Mark mark) {

            blockEntity.getMarks().remove(facing);
            blockEntity.marksChanged();

            if (level instanceof ServerLevel serverLevel) {
                Vector3f centerOffset = PositionUtils.blockCenterOffsetToFace(pos, facing, 0.25f);
                Vector3f color = new Vector3f(
                      ColorUtils.redF(mark.color()),
                      ColorUtils.greenF(mark.color()),
                      ColorUtils.blueF(mark.color()));
                serverLevel.sendParticles(new DustParticleOptions(color, 2f),
                      centerOffset.x(), centerOffset.y(), centerOffset.z(),
                      1, 0.1, 0.1, 0.1, 0.02);

                level.playSound(null, pos, Chalk.SoundEvents.MARK_REMOVED.get(), SoundSource.BLOCKS,
                      0.5f, level.getRandom().nextFloat() * 0.2f + 0.8f);
            }

            if (blockEntity.getMarks().isEmpty()) {
                level.removeBlock(pos, false);
            }
        }
    }

    /**
     * Handles mark destroying (survival). One at a time.<br>
     * Creative mode doesn't call this, it's handled in {@link io.github.mortuusars.chalk.client.ClientEvents} (LeftClickBlock).
     */
    @Override
    public void attack(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player) {
        if (level.isClientSide() && FMLEnvironment.dist.isClient()) {
            ClientHelper.attackMarkBlock(pos);
        }
    }

    /**
     * We handle mark destroying in {@link MarkBlock#attack}.<br>
     * Returning 0 here prevents usual block behavior.
     */
    @Override
    public float getDestroyProgress(@NotNull BlockState state, @NotNull Player player, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return 0;
    }

    // --

    public static @Nullable MarkBlockEntity getExistingOrPlaceNew(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MarkBlockEntity existingBlockEntity) {
            return existingBlockEntity;
        }

        level.setBlock(pos, Chalk.Blocks.MARK.get().defaultBlockState(), UPDATE_ALL_IMMEDIATE);

        return level.getBlockEntity(pos) instanceof MarkBlockEntity existingBlockEntity
              ? existingBlockEntity
              : null;
    }

    public static @Nullable DrawnMark getMarkAt(BlockGetter level, Vec3 location) {
        BlockPos pos = BlockPos.containing(location);

        if (!(level.getBlockEntity(pos) instanceof MarkBlockEntity blockEntity)) {
            return null;
        }

        Vec3 localLocation = location.subtract(Vec3.atLowerCornerOf(pos));

        double closestDistance = Double.MAX_VALUE;
        @Nullable Direction closestDirection = null;

        for (int index : blockEntity.getMarks().getIndices()) {
            VoxelShape shape = SHAPES[index];

            Optional<Vec3> closestPoint = shape.closestPointTo(localLocation);
            if (closestPoint.isEmpty()) {
                continue;
            }

            double distance = closestPoint.get().distanceToSqr(localLocation);

            if (distance < closestDistance) {
                closestDistance = distance;
                closestDirection = Direction.from3DDataValue(index);
            }
        }

        if (closestDirection == null) {
            return null;
        }

        @Nullable Mark mark = blockEntity.getMarks().get(closestDirection.get3DDataValue());
        return mark != null ? new DrawnMark(closestDirection, mark) : null;
    }
}

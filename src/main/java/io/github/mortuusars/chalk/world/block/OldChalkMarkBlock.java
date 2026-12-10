package io.github.mortuusars.chalk.world.block;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.world.chalk.Mark;
import io.github.mortuusars.chalk.world.chalk.OldMarkSymbol;
import io.github.mortuusars.chalk.world.chalk.symbol.SymbolOrientation;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Chalk 1.x mark block (one per color, symbol in blockstate). Converts itself into the new {@link MarkBlock}.
 */
@SuppressWarnings("deprecation")
public class OldChalkMarkBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<OldMarkSymbol> SYMBOL = EnumProperty.create("symbol", OldMarkSymbol.class);
    public static final EnumProperty<SymbolOrientation> ORIENTATION = EnumProperty.create("orientation", SymbolOrientation.class);
    public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");

    private final DyeColor color;

    public OldChalkMarkBlock(DyeColor dyeColor, Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any()
              .setValue(FACING, Direction.NORTH)
              .setValue(SYMBOL, OldMarkSymbol.CENTER)
              .setValue(ORIENTATION, SymbolOrientation.NORTH)
              .setValue(GLOWING, false));
        color = dyeColor;
    }

    public DyeColor getColor() {
        return color;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING).add(ORIENTATION).add(GLOWING).add(SYMBOL);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new OldMarkBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> blockEntityType) {
        return !level.isClientSide()
              ? createTickerHelper(blockEntityType, Chalk.BlockEntityTypes.CHALK_MARK.get(), OldChalkMarkBlock::convertMark)
              : null;
    }

    @Override
    public void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Block neighborBlock, @NotNull BlockPos neighborPos, boolean movedByPiston) {
        if (!level.isClientSide()) {
            convertMark(level, pos, state);
        }
    }

    @Override
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            convertMark(serverLevel, pos, state);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void randomTick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        convertMark(level, pos, state);
    }

    public static void convertMark(Level level, BlockPos pos, BlockState state, OldMarkBlockEntity ignored) {
        convertMark(level, pos, state);
    }

    public static void convertMark(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide() || !(state.getBlock() instanceof OldChalkMarkBlock oldBlock)) {
            return;
        }

        try {
            Mark mark = new Mark(
                  state.getValue(SYMBOL).convert(level.registryAccess()),
                  ChalkItem.getColorFromDye(oldBlock.getColor()),
                  state.getValue(ORIENTATION),
                  state.getValue(GLOWING)
            );
            Direction facing = state.getValue(FACING);

            // Old block is replaced by the new one here (setBlock inside getExistingOrPlaceNew):
            if (((Object) MarkBlock.getExistingOrPlaceNew(level, pos)) instanceof MarkBlockEntity blockEntity) {
                blockEntity.getMarks().set(facing, mark);
                blockEntity.marksChanged();
                return;
            }
        } catch (Exception e) {
            Chalk.LOGGER.error("Failed to convert old chalk mark. Block will be removed.", e);
        }

        level.removeBlock(pos, false);
    }
}

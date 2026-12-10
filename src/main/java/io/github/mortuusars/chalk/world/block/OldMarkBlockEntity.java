package io.github.mortuusars.chalk.world.block;

import io.github.mortuusars.chalk.Chalk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/*
Dummy block entity to be able to tick a block and convert the old mark.
 */
public class OldMarkBlockEntity extends BlockEntity {
    public OldMarkBlockEntity(BlockPos pos, BlockState blockState) {
        super(Chalk.BlockEntityTypes.CHALK_MARK.get(), pos, blockState);
    }
}

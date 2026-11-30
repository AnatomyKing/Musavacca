package space.anatomyuniverse.musavacca.block.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntities;

public class PearlFireBlockEntity extends HexBlockEntity {
    public PearlFireBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEARL_FIRE_BLOCK_ENTITY.get(), pos, state);
    }
}

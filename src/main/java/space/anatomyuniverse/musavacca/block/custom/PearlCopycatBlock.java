package space.anatomyuniverse.musavacca.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import space.anatomyuniverse.musavacca.block.entity.custom.PearlCopycatBlockEntity;
import space.anatomyuniverse.musavacca.tint.BlockTintData;

import java.util.List;

public interface PearlCopycatBlock extends EntityBlock {
    BlockState fallbackState(BlockState state);

    default BlockState resolveOriginalState(BlockState original, BlockState carrier) {
        return original;
    }

    default BlockState originalState(BlockState state, BlockGetter level, BlockPos pos) {
        if (!(level instanceof Level)) {
            var data = level.getModelData(pos).get(BlockTintData.PROPERTY);
            if (data != null && data.material() != null) return data.material();
        }
        return level.getBlockEntity(pos) instanceof PearlCopycatBlockEntity copycat
                ? copycat.originalState() : fallbackState(state);
    }

    default List<ItemStack> copycatDrops(LootParams.Builder builder) {
        if (!(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PearlCopycatBlockEntity copycat))
            return List.of();
        BlockState original = copycat.originalState();
        builder.withParameter(LootContextParams.BLOCK_STATE, original);
        builder.withOptionalParameter(LootContextParams.BLOCK_ENTITY,
                original.hasBlockEntity() ? copycat.originalBlockEntity() : null);
        return original.getDrops(builder);
    }
}

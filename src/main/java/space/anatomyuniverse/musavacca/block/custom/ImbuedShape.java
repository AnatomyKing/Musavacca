package space.anatomyuniverse.musavacca.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntities;
import space.anatomyuniverse.musavacca.block.entity.custom.PearlCopycatBlockEntity;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

public interface ImbuedShape extends PearlCopycatBlock, IBlockExtension {
    @Nullable
    static Block carrier(BlockState material) {
        if (material.getBlock() instanceof StairBlock) return ModBlocks.IMBUED_STAIRS.get();
        if (material.getBlock() instanceof SlabBlock && material.getValue(SlabBlock.TYPE) != SlabType.DOUBLE)
            return ModBlocks.IMBUED_SLAB.get();
        return null;
    }

    default float materialProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState source = originalState(state, level, pos);
        if (source.hasBlockEntity()) source = Blocks.STONE.defaultBlockState();
        return source.getDestroyProgress(player, level, pos);
    }

    @Override
    default BlockState resolveOriginalState(BlockState original, BlockState carrier) {
        for (Property<?> property : carrier.getProperties()) {
            if (original.hasProperty(property)) original = copy(original, carrier, property);
        }
        return original;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState original, BlockState carrier, Property<T> property) {
        return original.setValue(property, carrier.getValue(property));
    }

    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.IMBUED_BLOCK_ENTITY.get().create(pos, state);
    }

    @Override
    default int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? source.getLightEmission() : source.getLightEmission(level, pos);
    }

    @Override
    default SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? source.getSoundType() : source.getSoundType(level, pos, entity);
    }

    @Override
    //? if >=1.21.4 {
    default ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
    //?} else {
    /*default ItemStack getCloneItemStack(BlockState state, net.minecraft.world.phys.HitResult hit, LevelReader level, BlockPos pos, Player player) {
    *///?}
        if (level.getBlockEntity(pos) instanceof PearlCopycatBlockEntity copycat && copycat.storedMaterial() != null)
            return ImbuedBlock.create(copycat.storedMaterial(), copycat.getHexColor());
        return new ItemStack(ModBlocks.IMBUED_BLOCK.get());
    }

    final class Stairs extends StairBlock implements ImbuedShape {
        public Stairs(Properties properties) { super(Blocks.STONE.defaultBlockState(), properties); }

        @Override public Item asItem() { return ModBlocks.IMBUED_BLOCK.get().asItem(); }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
        @Override public BlockState fallbackState(BlockState state) { return Blocks.STONE_STAIRS.defaultBlockState(); }
        @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return materialProgress(state, player, level, pos);
        }
    }

    final class Slab extends SlabBlock implements ImbuedShape {
        public Slab(Properties properties) { super(properties); }

        @Override public Item asItem() { return ModBlocks.IMBUED_BLOCK.get().asItem(); }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
        @Override public BlockState fallbackState(BlockState state) { return Blocks.STONE_SLAB.defaultBlockState(); }
        @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return materialProgress(state, player, level, pos);
        }

        @Override
        protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
            if (!super.canBeReplaced(state, context)) return false;
            ItemStack held = context.getItemInHand();
            return context.getLevel().getBlockEntity(context.getClickedPos()) instanceof PearlCopycatBlockEntity placed
                    && placed.storedMaterial() != null && placed.storedMaterial() == ImbuedBlock.material(held)
                    && placed.getHexColor() == held.getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT);
        }
    }

}

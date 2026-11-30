package space.anatomyuniverse.musavacca.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntities;
import space.anatomyuniverse.musavacca.block.entity.custom.PearlCopycatBlockEntity;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

public final class ImbuedBlock extends Block implements PearlCopycatBlock {
    public ImbuedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AXIS);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState original = material(context.getItemInHand());
        if (original == null) return defaultBlockState();
        if (!supportedMaterial(original)) return null;
        Block shape = ImbuedShape.carrier(original);
        if (shape != null) return shape.getStateForPlacement(context);
        return original.hasProperty(BlockStateProperties.AXIS)
                ? defaultBlockState().setValue(BlockStateProperties.AXIS, context.getClickedFace().getAxis()) : defaultBlockState();
    }

    @Nullable
    public static BlockState material(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ModBlocks.IMBUED_BLOCK.get().asItem()))
            return stack.get(ModDataComponents.ORIGINAL_STATE.get());
        if (!(stack.getItem() instanceof BlockItem item)) return null;
        BlockState state = item.getBlock().defaultBlockState();
        var properties = stack.get(DataComponents.BLOCK_STATE);
        if (properties != null) state = properties.apply(state);
        return state;
    }

    private static boolean validMaterial(@Nullable BlockState state) {
        return state != null && !state.isAir() && !(state.getBlock() instanceof PearlCopycatBlock);
    }

    public static boolean fullMaterial(BlockState state, BlockGetter level, BlockPos pos) {
        return validMaterial(state) && !state.hasBlockEntity() && state.getRenderShape() == RenderShape.MODEL
                && state.getFluidState().isEmpty() && state.isCollisionShapeFullBlock(level, pos);
    }

    public static boolean supportedMaterial(@Nullable BlockState state) {
        if (!validMaterial(state) || state.hasBlockEntity() || state.getRenderShape() != RenderShape.MODEL
                || !state.getFluidState().isEmpty()) return false;
        return state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock
                || state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Nullable
    public static BlockState materialForImbuing(ItemStack stack) {
        if (hasStoredData(stack)) return null;
        BlockState state = material(stack);
        return supportedMaterial(state) ? state : null;
    }

    private static boolean hasStoredData(ItemStack stack) {
        if (stack.has(DataComponents.BLOCK_ENTITY_DATA) || stack.has(DataComponents.CONTAINER_LOOT)
                || stack.has(DataComponents.CUSTOM_DATA)) return true;
        var contents = stack.get(DataComponents.CONTAINER);
        if (contents != null && contents.nonEmptyItems().iterator().hasNext()) return true;
        var bees = stack.get(DataComponents.BEES);
        //? if >=1.21.5 {
        return bees != null && !bees.bees().isEmpty();
        //?} else {
        /*return bees != null && !bees.isEmpty();
        *///?}
    }

    public static ItemStack create(BlockState original, int hex) {
        if (!supportedMaterial(original)) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(ModBlocks.IMBUED_BLOCK.get());
        stack.set(ModDataComponents.ORIGINAL_STATE.get(), original);
        stack.set(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.stored(hex));
        return stack;
    }

    public static ItemStack restore(ItemStack stack) {
        BlockState original = materialForImbuing(stack);
        if (original == null) return ItemStack.EMPTY;
        ItemStack result = stack.transmuteCopy(original.getBlock(), 1);
        result.remove(ModDataComponents.ORIGINAL_STATE.get());
        result.remove(ModDataComponents.HEX_COLOR.get());
        result.remove(DataComponents.BLOCK_STATE);
        BlockItemStateProperties properties = BlockItemStateProperties.EMPTY;
        BlockState defaults = original.getBlock().defaultBlockState();
        for (var property : original.getProperties()) {
            if (!original.getValue(property).equals(defaults.getValue(property))) properties = properties.with(property, original);
        }
        if (!properties.properties().isEmpty()) result.set(DataComponents.BLOCK_STATE, properties);
        return result;
    }

    @Override public BlockState fallbackState(BlockState state) { return Blocks.STONE.defaultBlockState(); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.IMBUED_BLOCK_ENTITY.get().create(pos, state);
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof PearlCopycatBlockEntity entity)) return;
        BlockState original = material(stack);
        if (!supportedMaterial(original)) original = fallbackState(state);
        if (placer != null && original.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            original = original.setValue(BlockStateProperties.HORIZONTAL_FACING, placer.getDirection().getOpposite());
        entity.setCopycat(original, stack.getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT));
    }

    @Override public BlockState resolveOriginalState(BlockState original, BlockState carrier) {
        return original.hasProperty(BlockStateProperties.AXIS)
                ? original.setValue(BlockStateProperties.AXIS, carrier.getValue(BlockStateProperties.AXIS)) : original;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState source = originalState(state, level, pos);
        if (source.hasBlockEntity()) return Shapes.block();
        VoxelShape outline = source.getShape(EmptyBlockGetter.INSTANCE, pos, context);
        return outline.isEmpty() ? Shapes.block() : outline;
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? Shapes.block() : source.getCollisionShape(EmptyBlockGetter.INSTANCE, pos, context);
    }

    @Override public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? source.getLightEmission() : source.getLightEmission(level, pos);
    }
    @Override public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? source.getSoundType() : source.getSoundType(level, pos, entity);
    }
    @Override protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState source = originalState(state, level, pos);
        return source.hasBlockEntity() ? super.getDestroyProgress(state, player, level, pos) : source.getDestroyProgress(player, level, pos);
    }

    @Override
    //? if >=1.21.4 {
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    //?} else {
    /*public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
    *///?}
        if (level.getBlockEntity(pos) instanceof PearlCopycatBlockEntity copycat && copycat.storedMaterial() != null)
            return create(copycat.storedMaterial(), copycat.getHexColor());
        return new ItemStack(this);
    }
}

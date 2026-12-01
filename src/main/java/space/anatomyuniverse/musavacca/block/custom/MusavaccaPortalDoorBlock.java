package space.anatomyuniverse.musavacca.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaMessages;
import space.anatomyuniverse.musavacca.block.custom.logic.InteractionResultCompat;
import space.anatomyuniverse.musavacca.block.custom.logic.MusavaccaPortalDoorHitboxes;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlSlotIgnition;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoDustRide;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalDoorBlockEntity;
import space.anatomyuniverse.musavacca.door.MusavaccaDoorTeleport;
import space.anatomyuniverse.musavacca.door.MusavaccaDoorTeleportNetwork;
import space.anatomyuniverse.musavacca.door.MusavaccaDoorTeleportTransform;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.particle.ModParticleTypes;
import space.anatomyuniverse.musavacca.particle.tinted.ParticleCapture;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
//? if <1.21.2 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
//? if >=1.21.5 {
import net.minecraft.world.entity.InsideBlockEffectApplier;
//?}
//? if <1.21.2 {
/*import net.minecraft.world.level.LevelAccessor;
*///?}
//? if >=1.21.2 {
import net.minecraft.world.level.ScheduledTickAccess;
//?}
//? if >=1.21.2 {
import net.minecraft.world.level.portal.TeleportTransition;
//?} else {
/*import net.minecraft.world.level.portal.DimensionTransition;
*///?}

public final class MusavaccaPortalDoorBlock extends DoorBlock implements EntityBlock, Portal {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty LIT_PORTAL = BooleanProperty.create("lit_portal");
    public static final BooleanProperty PORTAL = BooleanProperty.create("portal");
    private static final int UPDATE_FLAGS = Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE;
    private static final double PORTAL_TRIGGER_EPSILON = 1.0D / 1024.0D;

    public MusavaccaPortalDoorBlock(BlockSetType blockSetType, Properties properties) {
        super(blockSetType, properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, false).setValue(LIT_PORTAL, false).setValue(PORTAL, false));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return new MusavaccaPortalDoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return (tickLevel, tickPos, tickState, blockEntity) -> {
            if (tickLevel instanceof ServerLevel serverLevel && blockEntity instanceof MusavaccaPortalDoorBlockEntity) {
                tickEntranceNudge(serverLevel, tickPos, tickState);
            }
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, LIT_PORTAL, PORTAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape doorShape = Shapes.or(super.getShape(state, level, pos, context), MusavaccaPortalDoorHitboxes.receptorShape(state));
        return MusavaccaPortalDoorHitboxes.hasOpenPortal(state)
                ? Shapes.or(doorShape, MusavaccaPortalDoorHitboxes.portalPanel(state))
                : doorShape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getShape(state, level, pos, context);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PORTAL) || random.nextFloat() > 0.35F) return;
        if (!(level.getBlockEntity(lowerDoorPos(state, pos)) instanceof MusavaccaPortalDoorBlockEntity blockEntity)) return;
        SimpleParticleType particle = ModParticleTypes.glyph(blockEntity.getGlyph());
        if (particle == null) return;
        if (!state.getValue(OPEN)) {
            if (state.getValue(HALF) != DoubleBlockHalf.LOWER) return;
            Vec3 center = VocoReceptorLogic.receptorCenter(level, pos, ReceptorPosition.NORTH_EAST);
            Direction facing = state.getValue(FACING);
            int side = random.nextBoolean() ? 1 : -1;
            double nx = facing.getStepX() * side;
            double nz = facing.getStepZ() * side;
            ParticleCapture.spawnGlyph(level, particle, blockEntity.getHexColor(), center.x + nx * 0.125D, center.y, center.z + nz * 0.125D, nx * 0.04D, 0.01D, nz * 0.04D);
            return;
        }
        AABB panel = MusavaccaPortalDoorHitboxes.portalPanel(state).bounds();
        double x = pos.getX() + panel.minX + random.nextDouble() * panel.getXsize();
        double y = pos.getY() + panel.minY + random.nextDouble() * panel.getYsize();
        double z = pos.getZ() + panel.minZ + random.nextDouble() * panel.getZsize();
        double dx = (random.nextFloat() - 0.5D) * 0.5D;
        double dy = (random.nextFloat() - 0.5D) * 0.5D;
        double dz = (random.nextFloat() - 0.5D) * 0.5D;
        int side = random.nextInt(2) * 2 - 1;
        if (MusavaccaPortalDoorHitboxes.portalFacing(state).getAxis() == Direction.Axis.X) {
            x = pos.getX() + (panel.minX + panel.maxX) * 0.5D + 0.25D * side;
            dx = random.nextFloat() * 2.0F * side;
        } else {
            z = pos.getZ() + (panel.minZ + panel.maxZ) * 0.5D + 0.25D * side;
            dz = random.nextFloat() * 2.0F * side;
        }
        ParticleCapture.spawnGlyph(level, particle, blockEntity.getHexColor(), x, y, z, dx, dy, dz);
    }

    //? if >=1.21.2 {
    @Override
    //? if >=1.21.5 {
    protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    //?} else {
    /*protected VoxelShape getEntityInsideCollisionShape(BlockState state, Level level, BlockPos pos) {
    *///?}
        if (MusavaccaPortalDoorHitboxes.hasOpenPortal(state)) return entranceTriggerShape(state);
        //? if >=1.21.5 {
        return super.getEntityInsideCollisionShape(state, level, pos, entity);
        //?} else {
        /*return super.getEntityInsideCollisionShape(state, level, pos);
        *///?}
    }

    //?}
    @Override
    //? if >=1.21.10 {
    /*protected void entityInside(
            BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean intersects) {
    *///?} else if >=1.21.5 <1.21.10 {
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {
    //?} else {
    /*protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    *///?}
        if (!entity.canUsePortal(false) || !MusavaccaPortalDoorHitboxes.hasOpenPortal(state)) {
            return;
        }
        VoxelShape entranceShape = entranceTriggerShape(state);
        if (entranceShape.isEmpty()) return;
        AABB entranceBox = entranceShape.bounds().move(pos.getX(), pos.getY(), pos.getZ());
        Vec3 movement = entity.getDeltaMovement();
        AABB sweptEntityBox = entity.getBoundingBox().expandTowards(-movement.x, -movement.y, -movement.z);
        if (!entranceBox.intersects(sweptEntityBox)) {
            return;
        }
        entity.setAsInsidePortal(this, lowerDoorPos(state, pos));
    }

    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (state.getBlock() != newState.getBlock() && level.getBlockEntity(pos) instanceof MusavaccaPortalDoorBlockEntity blockEntity) {
            blockEntity.cleanupBeforeRemoval();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    *///?}
    private void tickEntranceNudge(ServerLevel level, BlockPos lowerPos, BlockState lowerState) {
        if (!lowerState.is(this)
                || lowerState.getValue(HALF) != DoubleBlockHalf.LOWER
                || !MusavaccaPortalDoorHitboxes.hasOpenPortal(lowerState)) {
            return;
        }
        AABB lowerEntranceBox = entranceTriggerWorldBox(lowerState, lowerPos);
        BlockPos upperPos = lowerPos.above();
        BlockState upperState = level.getBlockState(upperPos);
        AABB upperEntranceBox = null;
        if (upperState.is(this)
                && upperState.getValue(HALF) == DoubleBlockHalf.UPPER
                && MusavaccaPortalDoorHitboxes.hasOpenPortal(upperState)) {
            upperEntranceBox = entranceTriggerWorldBox(upperState, upperPos);
        }
        AABB entranceBox = combineEntranceBoxes(lowerEntranceBox, upperEntranceBox);
        if (entranceBox == null) return;
        for (Entity entity : level.getEntities((Entity) null, entranceBox, entity -> entity.canUsePortal(false))) {
            entity.setAsInsidePortal(this, lowerPos);
        }
    }

    @Nullable
    private static AABB entranceTriggerWorldBox(BlockState state, BlockPos pos) {
        VoxelShape shape = entranceTriggerShape(state);
        if (shape.isEmpty()) return null;
        return shape.bounds().move(pos.getX(), pos.getY(), pos.getZ());
    }

    @Nullable
    private static AABB combineEntranceBoxes(@Nullable AABB first, @Nullable AABB second) {
        if (first == null) return second;
        if (second == null) return first;
        return new AABB(
                Math.min(first.minX, second.minX),
                Math.min(first.minY, second.minY),
                Math.min(first.minZ, second.minZ),
                Math.max(first.maxX, second.maxX),
                Math.max(first.maxY, second.maxY),
                Math.max(first.maxZ, second.maxZ));
    }

    private static VoxelShape entranceTriggerShape(BlockState state) {
        VoxelShape portalPanel = MusavaccaPortalDoorHitboxes.portalPanel(state);
        if (portalPanel.isEmpty()) return Shapes.empty();
        AABB portalBox = portalPanel.bounds();
        Direction facing = MusavaccaPortalDoorHitboxes.portalFacing(state);
        double entranceNudge = Math.max(0.0D, MusavaccaDoorTeleportTransform.PORTAL_ENTRANCE_NUDGE);
        double centerX = (portalBox.minX + portalBox.maxX) * 0.5D;
        double centerZ = (portalBox.minZ + portalBox.maxZ) * 0.5D;
        if (facing.getAxis() == Direction.Axis.X) {
            return Shapes.create(
                    new AABB(
                            centerX - entranceNudge - PORTAL_TRIGGER_EPSILON,
                            portalBox.minY - PORTAL_TRIGGER_EPSILON,
                            portalBox.minZ - PORTAL_TRIGGER_EPSILON,
                            centerX + entranceNudge + PORTAL_TRIGGER_EPSILON,
                            portalBox.maxY + PORTAL_TRIGGER_EPSILON,
                            portalBox.maxZ + PORTAL_TRIGGER_EPSILON));
        }
        return Shapes.create(
                new AABB(
                        portalBox.minX - PORTAL_TRIGGER_EPSILON,
                        portalBox.minY - PORTAL_TRIGGER_EPSILON,
                        centerZ - entranceNudge - PORTAL_TRIGGER_EPSILON,
                        portalBox.maxX + PORTAL_TRIGGER_EPSILON,
                        portalBox.maxY + PORTAL_TRIGGER_EPSILON,
                        centerZ + entranceNudge + PORTAL_TRIGGER_EPSILON));
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return 0;
    }

    @Nullable
    @Override
    public
            //? if >=1.21.2 {
            TeleportTransition
            //?} else {
            /*DimensionTransition
            *///?}
            getPortalDestination(ServerLevel currentLevel, Entity entity, BlockPos entryPos) {
        return MusavaccaDoorTeleport.getPortalDestination(currentLevel, entity, entryPos);
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        BlockPos lowerPos = lowerDoorPos(state, pos);
        synchronizePearlState(level, lowerPos, false);
        BlockState placedState = level.getBlockState(lowerPos);
        boolean portal = placedState.is(this) && placedState.getValue(PORTAL);
        PearlSlotIgnition.playPortalStateChangeSound(level, lowerPos, false, portal);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!MusavaccaPortalDoorHitboxes.isReceptor(state, pos, hit)) return super.useWithoutItem(state, level, pos, player, hit);
        BlockPos owner = VocoReceptorLogic.ownerPos(level, pos);
        if (VocoReceptorLogic.tryOpenCameraEditor(level, owner, player, ReceptorPosition.NORTH_EAST)) return InteractionResult.SUCCESS;
        if (!VocoReceptorLogic.isCompletelyEmptyHanded(player)) return InteractionResult.PASS;
        BlockState ownerState = level.getBlockState(owner);
        if (!ownerState.is(this)) return InteractionResult.PASS;
        if (ownerState.getValue(LIT)) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer rider) {
                VocoDustRide.start(rider, server, owner, ReceptorPosition.NORTH_EAST);
            }
            return InteractionResult.SUCCESS;
        }
        MusavaccaPortalDoorBlockEntity blockEntity = level.getBlockEntity(owner) instanceof MusavaccaPortalDoorBlockEntity found ? found : null;
        if (!level.isClientSide() && PearlSlotIgnition.igniteFromBalance(
                ownerState, level, owner, player, pearlSlot(ownerState),
                () -> reserveCharge(blockEntity, player), () -> rollbackCharge(level, blockEntity))) {
            synchronizePearlState(level, owner);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    //? if >=1.21.2 {
    protected InteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    //?} else {
    /*protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    *///?}
        if (!MusavaccaPortalDoorHitboxes.isReceptor(state, pos, hit)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (VocoReceptorLogic.tryOpenCameraEditor(level, pos, player, ReceptorPosition.NORTH_EAST)) {
            //? if >=1.21.2 {
            return InteractionResult.SUCCESS;
            //?} else {
            /*return InteractionResultCompat.forItemUse(InteractionResult.SUCCESS);
            *///?}
        }
        if (!isPearlSlotItem(stack)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        //? if >=1.21.2 {
        return this.handlePearlSlotItem(stack, state, level, pos, player, hand);
        //?} else {
        /*return InteractionResultCompat.forItemUse(this.handlePearlSlotItem(stack, state, level, pos, player, hand));
        *///?}
    }

    private static boolean isPearlSlotItem(ItemStack stack) {
        return stack.is(ModItems.BANANA_PEARL.get()) || stack.is(Items.SHEARS);
    }

    private InteractionResult handlePearlSlotItem(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        BlockPos lowerPos = lowerDoorPos(state, pos);
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!lowerState.is(this)) return InteractionResult.PASS;
        MusavaccaPortalDoorBlockEntity blockEntity = level.getBlockEntity(lowerPos) instanceof MusavaccaPortalDoorBlockEntity found ? found : null;
        InteractionResult result = PearlSlotIgnition.handleHeldItemUse(
                stack, lowerState, level, lowerPos, player, hand, pearlSlot(lowerState),
                () -> reserveCharge(blockEntity, player), () -> rollbackCharge(level, blockEntity));
        if (result == InteractionResult.SUCCESS && !level.isClientSide()) {
            synchronizePearlState(level, lowerPos);
        }
        return result;
    }

    private static PearlSlotIgnition.Slot pearlSlot(BlockState state) {
        return PearlSlotIgnition.Slot.of(LIT, PORTAL, MusavaccaPortalDoorHitboxes.receptorCenter(state), new Vec3(0.0D, 0.18D, 0.0D));
    }

    private static boolean reserveCharge(@Nullable MusavaccaPortalDoorBlockEntity blockEntity, Player player) {
        if (blockEntity == null) return false;
        if (!blockEntity.hasHexColor()) return true;
        HexTeleportDirectory.Result result = MusavaccaDoorTeleportNetwork.tryRegister(blockEntity);
        if (result.success()) return true;
        if (result == HexTeleportDirectory.Result.HEX_OCCUPIED) {
            MusaMessages.hexOccupied(player, blockEntity.getHexColor());
        }
        return false;
    }

    private static void rollbackCharge(Level level, @Nullable MusavaccaPortalDoorBlockEntity blockEntity) {
        if (level instanceof ServerLevel server && blockEntity != null) {
            MusavaccaDoorTeleportNetwork.removeDoor(server, blockEntity.getDeviceId());
            blockEntity.setGlyph(-1);
        }
    }

    public static void synchronizePearlState(Level level, BlockPos lowerPos) {
        synchronizePearlState(level, lowerPos, true);
    }

    public static void synchronizePearlState(Level level, BlockPos lowerPos, boolean playPortalSound) {
        if (level.isClientSide()) return;
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!(lowerState.getBlock() instanceof MusavaccaPortalDoorBlock) || lowerState.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return;
        }
        boolean wasPortal = lowerState.getValue(PORTAL);
        boolean lit = lowerState.getValue(LIT);
        MusavaccaPortalDoorBlockEntity blockEntity = level.getBlockEntity(lowerPos) instanceof MusavaccaPortalDoorBlockEntity found ? found : null;
        boolean portal = blockEntity != null && MusavaccaDoorTeleportNetwork.refresh(blockEntity);
        boolean litPortal = blockEntity != null && blockEntity.hasHexColor();
        if (lit && litPortal && !portal) {
            if (!PearlSlotIgnition.unchargeAndRefund(lowerState, level, lowerPos, pearlSlot(lowerState))) return;
            BlockState current = level.getBlockState(lowerPos);
            if (level.getBlockEntity(lowerPos) != blockEntity || !current.is(lowerState.getBlock()) || current.getValue(LIT)) return;
            lit = false;
            litPortal = blockEntity.hasHexColor();
        }
        setVisualState(level, lowerPos, lit, litPortal, portal);
        setVisualState(level, lowerPos.above(), lit, litPortal, portal);
        if (playPortalSound) {
            PearlSlotIgnition.playPortalStateChangeSound(level, lowerPos, wasPortal, portal);
        }
    }

    private static void setVisualState(Level level, BlockPos pos, boolean lit, boolean litPortal, boolean registered) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MusavaccaPortalDoorBlock)) {
            return;
        }
        boolean resolvedPortal = lit && litPortal && registered;
        if (state.getValue(LIT) == lit && state.getValue(LIT_PORTAL) == litPortal && state.getValue(PORTAL) == resolvedPortal) {
            return;
        }
        level.setBlock(pos, state.setValue(LIT, lit).setValue(LIT_PORTAL, litPortal).setValue(PORTAL, resolvedPortal), UPDATE_FLAGS);
    }

    public static BlockPos lowerDoorPos(BlockState clickedState, BlockPos clickedPos) {
        return clickedState.getValue(HALF) == DoubleBlockHalf.UPPER ? clickedPos.below() : clickedPos;
    }

    @Override
    //? if >=1.21.2 {
    protected BlockState updateShape(
            BlockState state,
            LevelReader levelReader,
            ScheduledTickAccess scheduledTickAccess,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random) {
    //?} else {
    /*protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelAccessor levelReader,
            BlockPos pos,
            BlockPos neighborPos) {
    *///?}
        //? if >=1.21.2 {
        BlockState updatedState =
                super.updateShape(state, levelReader, scheduledTickAccess, pos, direction, neighborPos, neighborState, random);
        //?} else {
        /*BlockState updatedState = super.updateShape(state, direction, neighborState, levelReader, pos, neighborPos);
        *///?}
        return this.synchronizeOtherHalf(updatedState, direction, neighborState);
    }

    private BlockState synchronizeOtherHalf(
            BlockState updatedState, Direction direction, BlockState neighborState) {
        if (!updatedState.is(this) || direction.getAxis() != Direction.Axis.Y || !neighborState.is(this)) {
            return updatedState;
        }
        if (updatedState.getValue(HALF) == neighborState.getValue(HALF)) {
            return updatedState;
        }
        if (updatedState.getValue(HALF) == DoubleBlockHalf.LOWER) return updatedState;
        return updatedState.setValue(LIT, neighborState.getValue(LIT))
                .setValue(LIT_PORTAL, neighborState.getValue(LIT_PORTAL))
                .setValue(PORTAL, neighborState.getValue(PORTAL));
    }
}

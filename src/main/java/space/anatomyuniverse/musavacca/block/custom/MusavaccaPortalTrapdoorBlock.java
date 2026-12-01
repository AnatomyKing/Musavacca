package space.anatomyuniverse.musavacca.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaMessages;
import space.anatomyuniverse.musavacca.block.custom.logic.InteractionResultCompat;
import space.anatomyuniverse.musavacca.block.custom.logic.MusavaccaPortalTrapdoorHitboxes;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlSlotIgnition;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoDustRide;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalTrapdoorBlockEntity;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.particle.ModParticleTypes;
import space.anatomyuniverse.musavacca.particle.tinted.ParticleCapture;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.trapdoor.MusavaccaTrapdoorTeleport;
import space.anatomyuniverse.musavacca.trapdoor.MusavaccaTrapdoorTeleportNetwork;
import space.anatomyuniverse.musavacca.trapdoor.MusavaccaTrapdoorTeleportTransform;
//? if <1.21.2 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
//? if >=1.21.5 {
import net.minecraft.world.entity.InsideBlockEffectApplier;
//?}
//? if >=1.21.2 {
import net.minecraft.world.level.portal.TeleportTransition;
//?} else {
/*import net.minecraft.world.level.portal.DimensionTransition;
*///?}

public final class MusavaccaPortalTrapdoorBlock extends TrapDoorBlock implements EntityBlock, Portal {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty LIT_PORTAL = BooleanProperty.create("lit_portal");
    public static final BooleanProperty PORTAL = BooleanProperty.create("portal");
    private static final int UPDATE_FLAGS = Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE;
    private static final double PORTAL_TRIGGER_EPSILON = 1.0D / 1024.0D;

    public MusavaccaPortalTrapdoorBlock(BlockSetType blockSetType, Properties properties) {
        super(blockSetType, properties);
        this.registerDefaultState(this.defaultBlockState().setValue(LIT, false).setValue(LIT_PORTAL, false).setValue(PORTAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, LIT_PORTAL, PORTAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape trapdoorShape = Shapes.or(super.getShape(state, level, pos, context), MusavaccaPortalTrapdoorHitboxes.receptorShape(state));
        return MusavaccaPortalTrapdoorHitboxes.hasOpenPortal(state)
                ? Shapes.or(trapdoorShape, MusavaccaPortalTrapdoorHitboxes.portalPanel(state))
                : trapdoorShape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getShape(state, level, pos, context);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PORTAL) || random.nextFloat() > 0.35F) return;
        if (!(level.getBlockEntity(pos) instanceof MusavaccaPortalTrapdoorBlockEntity blockEntity)) return;
        SimpleParticleType particle = ModParticleTypes.glyph(blockEntity.getGlyph());
        if (particle == null) return;
        if (!state.getValue(OPEN)) {
            Vec3 center = VocoReceptorLogic.receptorCenter(level, pos, ReceptorPosition.NORTH_EAST);
            int side = random.nextBoolean() ? 1 : -1;
            ParticleCapture.spawnGlyph(level, particle, blockEntity.getHexColor(), center.x, center.y + 0.125D * side, center.z, 0.0D, 0.04D * side, 0.0D);
            return;
        }
        AABB panel = MusavaccaPortalTrapdoorHitboxes.portalPanel(state).bounds();
        double x = pos.getX() + panel.minX + random.nextDouble() * panel.getXsize();
        double z = pos.getZ() + panel.minZ + random.nextDouble() * panel.getZsize();
        double dx = (random.nextFloat() - 0.5D) * 0.5D;
        double dz = (random.nextFloat() - 0.5D) * 0.5D;
        int side = random.nextInt(2) * 2 - 1;
        double y = pos.getY() + (panel.minY + panel.maxY) * 0.5D + 0.25D * side;
        double dy = random.nextFloat() * 2.0F * side;
        ParticleCapture.spawnGlyph(level, particle, blockEntity.getHexColor(), x, y, z, dx, dy, dz);
    }

    //? if >=1.21.2 {
    @Override
    //? if >=1.21.5 {
    protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    //?} else {
    /*protected VoxelShape getEntityInsideCollisionShape(BlockState state, Level level, BlockPos pos) {
    *///?}
        if (MusavaccaPortalTrapdoorHitboxes.hasOpenPortal(state)) return entranceTriggerShape(state);
        //? if >=1.21.5 {
        return super.getEntityInsideCollisionShape(state, level, pos, entity);
        //?} else {
        /*return super.getEntityInsideCollisionShape(state, level, pos);
        *///?}
    }

    //?}
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MusavaccaPortalTrapdoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide()) return null;
        return (tickLevel, tickPos, tickState, blockEntity) -> {
            if (tickLevel instanceof ServerLevel serverLevel && blockEntity instanceof MusavaccaPortalTrapdoorBlockEntity) {
                tickEntranceNudge(serverLevel, tickPos, tickState);
            }
        };
    }

    @Override
    //? if >=1.21.10 {
    /*protected void entityInside(
            BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean intersects) {
    *///?} else if >=1.21.5 <1.21.10 {
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {
    //?} else {
    /*protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    *///?}
        if (!entity.canUsePortal(false) || !MusavaccaPortalTrapdoorHitboxes.hasOpenPortal(state)) {
            return;
        }
        VoxelShape entranceShape = entranceTriggerShape(state);
        if (entranceShape.isEmpty()) return;
        AABB entranceBox = entranceShape.bounds().move(pos.getX(), pos.getY(), pos.getZ());
        Vec3 movement = entity.getDeltaMovement();
        AABB sweptEntityBox = entity.getBoundingBox().expandTowards(-movement.x, -movement.y, -movement.z);
        if (!entranceBox.intersects(sweptEntityBox) || !isApproachingPortalPlane(entity, state, pos)) {
            return;
        }
        entity.setAsInsidePortal(this, pos);
    }

    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (state.getBlock() != newState.getBlock()
                && level.getBlockEntity(pos) instanceof MusavaccaPortalTrapdoorBlockEntity blockEntity) {
            blockEntity.cleanupBeforeRemoval();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    *///?}
    private void tickEntranceNudge(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(this) || !MusavaccaPortalTrapdoorHitboxes.hasOpenPortal(state)) {
            return;
        }
        AABB entranceBox = entranceTriggerWorldBox(state, pos);
        if (entranceBox == null) return;
        for (Entity entity : level.getEntities((Entity) null, entranceBox, entity -> entity.canUsePortal(false))) {
            if (!isApproachingPortalPlane(entity, state, pos)) {
                continue;
            }
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Nullable
    private static AABB entranceTriggerWorldBox(BlockState state, BlockPos pos) {
        VoxelShape shape = entranceTriggerShape(state);
        if (shape.isEmpty()) return null;
        return shape.bounds().move(pos.getX(), pos.getY(), pos.getZ());
    }

    private static VoxelShape entranceTriggerShape(BlockState state) {
        VoxelShape portalPanel = MusavaccaPortalTrapdoorHitboxes.portalPanel(state);
        if (portalPanel.isEmpty()) return Shapes.empty();
        AABB portalBox = portalPanel.bounds();
        double entranceNudge = Math.max(0.0D, MusavaccaTrapdoorTeleportTransform.PORTAL_ENTRANCE_NUDGE);
        double centerY = (portalBox.minY + portalBox.maxY) * 0.5D;
        return Shapes.create(
                new AABB(
                        portalBox.minX - PORTAL_TRIGGER_EPSILON,
                        centerY - entranceNudge - PORTAL_TRIGGER_EPSILON,
                        portalBox.minZ - PORTAL_TRIGGER_EPSILON,
                        portalBox.maxX + PORTAL_TRIGGER_EPSILON,
                        centerY + entranceNudge + PORTAL_TRIGGER_EPSILON,
                        portalBox.maxZ + PORTAL_TRIGGER_EPSILON));
    }

    private static boolean isApproachingPortalPlane(Entity entity, BlockState state, BlockPos pos) {
        VoxelShape portalPanel = MusavaccaPortalTrapdoorHitboxes.portalPanel(state);
        if (portalPanel.isEmpty()) return false;
        AABB portalBox = portalPanel.bounds().move(pos.getX(), pos.getY(), pos.getZ());
        double planeY = (portalBox.minY + portalBox.maxY) * 0.5D;
        AABB entityBox = entity.getBoundingBox();
        double verticalMovement = entity.getDeltaMovement().y;
        if (entityBox.maxY < planeY - PORTAL_TRIGGER_EPSILON) {
            return verticalMovement > PORTAL_TRIGGER_EPSILON;
        }
        if (entityBox.minY > planeY + PORTAL_TRIGGER_EPSILON) {
            return verticalMovement < -PORTAL_TRIGGER_EPSILON;
        }
        return true;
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
        return MusavaccaTrapdoorTeleport.getPortalDestination(currentLevel, entity, entryPos);
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        synchronizePearlState(level, pos, false);
        BlockState placedState = level.getBlockState(pos);
        boolean portal = placedState.is(this) && placedState.getValue(PORTAL);
        PearlSlotIgnition.playPortalStateChangeSound(level, pos, false, portal);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!MusavaccaPortalTrapdoorHitboxes.isReceptor(state, pos, hit)) return super.useWithoutItem(state, level, pos, player, hit);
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
        MusavaccaPortalTrapdoorBlockEntity blockEntity = level.getBlockEntity(owner) instanceof MusavaccaPortalTrapdoorBlockEntity found ? found : null;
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
        if (!MusavaccaPortalTrapdoorHitboxes.isReceptor(state, pos, hit)) {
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
        MusavaccaPortalTrapdoorBlockEntity blockEntity = level.getBlockEntity(pos) instanceof MusavaccaPortalTrapdoorBlockEntity found ? found : null;
        InteractionResult result = PearlSlotIgnition.handleHeldItemUse(
                stack, state, level, pos, player, hand, pearlSlot(state),
                () -> reserveCharge(blockEntity, player), () -> rollbackCharge(level, blockEntity));
        if (result == InteractionResult.SUCCESS && !level.isClientSide()) {
            synchronizePearlState(level, pos);
        }
        return result;
    }

    private static PearlSlotIgnition.Slot pearlSlot(BlockState state) {
        return PearlSlotIgnition.Slot.of(LIT, PORTAL, MusavaccaPortalTrapdoorHitboxes.receptorCenter(state), new Vec3(0.0D, 0.18D, 0.0D));
    }

    private static boolean reserveCharge(@Nullable MusavaccaPortalTrapdoorBlockEntity blockEntity, Player player) {
        if (blockEntity == null) return false;
        if (!blockEntity.hasHexColor()) return true;
        HexTeleportDirectory.Result result = MusavaccaTrapdoorTeleportNetwork.tryRegister(blockEntity);
        if (result.success()) return true;
        if (result == HexTeleportDirectory.Result.HEX_OCCUPIED) {
            MusaMessages.hexOccupied(player, blockEntity.getHexColor());
        }
        return false;
    }

    private static void rollbackCharge(Level level, @Nullable MusavaccaPortalTrapdoorBlockEntity blockEntity) {
        if (level instanceof ServerLevel server && blockEntity != null) {
            MusavaccaTrapdoorTeleportNetwork.removeTrapdoor(server, blockEntity.getDeviceId());
            blockEntity.setGlyph(-1);
        }
    }

    public static void synchronizePearlState(Level level, BlockPos pos) {
        synchronizePearlState(level, pos, true);
    }

    public static void synchronizePearlState(Level level, BlockPos pos, boolean playPortalSound) {
        if (level.isClientSide()) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MusavaccaPortalTrapdoorBlock)) {
            return;
        }
        boolean wasPortal = state.getValue(PORTAL);
        boolean lit = state.getValue(LIT);
        MusavaccaPortalTrapdoorBlockEntity blockEntity = level.getBlockEntity(pos) instanceof MusavaccaPortalTrapdoorBlockEntity found ? found : null;
        boolean portal = blockEntity != null && MusavaccaTrapdoorTeleportNetwork.refresh(blockEntity);
        boolean litPortal = blockEntity != null && blockEntity.hasHexColor();
        if (lit && litPortal && !portal) {
            if (!PearlSlotIgnition.unchargeAndRefund(state, level, pos, pearlSlot(state))) return;
            BlockState current = level.getBlockState(pos);
            if (level.getBlockEntity(pos) != blockEntity || !current.is(state.getBlock()) || current.getValue(LIT)) return;
            lit = false;
            litPortal = blockEntity.hasHexColor();
        }
        setVisualState(level, pos, lit, litPortal, portal);
        if (playPortalSound) {
            PearlSlotIgnition.playPortalStateChangeSound(level, pos, wasPortal, portal);
        }
    }

    private static void setVisualState(Level level, BlockPos pos, boolean lit, boolean litPortal, boolean registered) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MusavaccaPortalTrapdoorBlock)) {
            return;
        }
        boolean resolvedPortal = lit && litPortal && registered;
        if (state.getValue(LIT) == lit && state.getValue(LIT_PORTAL) == litPortal && state.getValue(PORTAL) == resolvedPortal) {
            return;
        }
        level.setBlock(pos, state.setValue(LIT, lit).setValue(LIT_PORTAL, litPortal).setValue(PORTAL, resolvedPortal), UPDATE_FLAGS);
    }

}

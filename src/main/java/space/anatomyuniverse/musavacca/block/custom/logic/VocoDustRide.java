package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import space.anatomyuniverse.musavacca.MusaMessages;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.gui.voco.VocoCameraServerSessions;
import space.anatomyuniverse.musavacca.teleport.HexTeleportResolver;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

//? if >=26.2 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}
//? if >=1.21.6 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

public final class VocoDustRide extends Display.BlockDisplay {
    public static final float TRAIL_EYE_HEIGHT = 0.70F;
    private static final int ARRIVAL_TICKS = 4;
    private static final long VEHICLE_ID_MASK = 0x766f636f00000000L;
    private final ServerLevel world;
    private final ServerPlayer rider;
    private final ArrayList<VocoDustRoute.Node> path = new ArrayList<>();
    private final Set<VocoDustRoute.Node> visited = new HashSet<>();
    private final VocoDustReturn departure;
    private VocoDustRoute.Node pending;
    private VocoDustRoute.Node destination;
    private int arrivalTick;
    private int nextReturnTick;
    private boolean boarded;

    private VocoDustRide(ServerLevel level, VocoDustRoute.Node source, VocoDustReturn departure, ServerPlayer player) {
        //? if >=26.2 {
        /*super(EntityTypes.BLOCK_DISPLAY, level);
        *///?} else {
        super(EntityType.BLOCK_DISPLAY, level);
        //?}
        this.world = level;
        this.rider = player;
        this.path.add(source);
        this.visited.add(source);
        this.departure = departure;
        CompoundTag settings = new CompoundTag();
        settings.putInt(TAG_POS_ROT_INTERPOLATION_DURATION, 1);
        //? if >=1.21.6 {
        readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), settings));
        //?} else {
        /*readAdditionalSaveData(settings);
        *///?}
        UUID id = player.getUUID();
        setUUID(new UUID(id.getMostSignificantBits() ^ VEHICLE_ID_MASK, id.getLeastSignificantBits()));
        setPos(nodePosition(source).add(player.getDimensions(Pose.STANDING).attachments().get(EntityAttachment.VEHICLE, 0, player.getYRot())));
        setYRot(departure.yaw());
        setXRot(departure.pitch());
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(VocoDustRide::protectRider);
        bus.addListener(VocoDustRide::onChangeTarget);
        bus.addListener(EventPriority.HIGHEST, AttackEntityEvent.class, VocoDustRide::cancelAction);
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.LeftClickBlock.class, VocoDustRide::cancelAction);
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.RightClickBlock.class, VocoDustRide::cancelAction);
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.RightClickItem.class, VocoDustRide::cancelAction);
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.EntityInteract.class, VocoDustRide::cancelAction);
        //? if <26.2 {
        bus.addListener(EventPriority.HIGHEST, PlayerInteractEvent.EntityInteractSpecific.class, VocoDustRide::cancelAction);
        //?}
        bus.addListener(VocoDustReturn::onLogin);
        bus.addListener(VocoDustRide::onLogout);
    }

    private static void protectRider(EntityInvulnerabilityCheckEvent event) {
        if (isRiding(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setInvulnerable(true);
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (isRiding(event.getNewAboutToBeSetTarget())) event.setCanceled(true);
    }

    private static <T extends PlayerEvent & ICancellableEvent> void cancelAction(T event) {
        if (event.getEntity().getVehicle() instanceof VocoDustRide) event.setCanceled(true);
    }

    private Vec3 nodePosition(VocoDustRoute.Node node) {
        BlockPos pos = node.pos();
        if (!node.isReceptor()) return Vec3.atBottomCenterOf(pos);
        return VocoReceptorLogic.receptorCenter(world, pos, node.receptor()).subtract(0, TRAIL_EYE_HEIGHT, 0);
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    //? if >=1.21.6 {
    public boolean saveAsPassenger(ValueOutput output) {
    //?} else {
    /*public boolean saveAsPassenger(CompoundTag output) {
    *///?}
        return false;
    }

    public static boolean isRiding(Entity rider) {
        if (!(rider instanceof Player) || !(rider.getVehicle() instanceof BlockDisplay vehicle)) return false;
        if (rider instanceof ServerPlayer player) return vehicle instanceof VocoDustRide ride && ride.rider == player;
        UUID vehicleId = vehicle.getUUID();
        UUID riderId = rider.getUUID();
        return vehicleId.getMostSignificantBits() == (riderId.getMostSignificantBits() ^ VEHICLE_ID_MASK)
                && vehicleId.getLeastSignificantBits() == riderId.getLeastSignificantBits();
    }

    public static void start(ServerPlayer player, ServerLevel level, BlockPos pos, ReceptorPosition receptor) {
        if (player instanceof FakePlayer
                || player.isSpectator()
                || player.isPassenger()
                || player.isSleeping()
                || !player.isAlive()) return;
        pos = VocoReceptorLogic.ownerPos(level, pos);
        ReceptorPosition singleton = VocoReceptorLogic.singletonReceptor(level.getBlockState(pos));
        var source = new VocoDustRoute.Node(pos, singleton == null ? receptor : singleton);
        if (VocoDustRoute.neighbors(level, source).isEmpty()) return;
        var departure = VocoDustReturn.capture(player, level);
        var ride = new VocoDustRide(level, source, departure, player);
        HexTeleportResolver.keepChunkLoaded(level, pos);
        if (!level.addFreshEntity(ride)) return;
        if (!player.startRiding(ride)) {
            ride.discard();
            return;
        }
        ride.boarded = true;
        departure.save(player);
        VocoCameraServerSessions.end(player);
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        player.stopUsingItem();
        player.setPortalCooldown();
    }

    @Override
    public void tick() {
        super.tick();
        if (rider.getVehicle() != this || !rider.isAlive() || rider.level() != world) {
            endRide();
            return;
        }
        if (nextReturnTick != 0) {
            if (tickCount >= nextReturnTick) returnHome();
            return;
        }
        int age = tickCount;
        if (destination != null) {
            if (!VocoDustRoute.isLit(world, destination)) destination = null;
            else {
                if (age - arrivalTick >= ARRIVAL_TICKS) arrive();
                return;
            }
        }
        boolean nextStep = pending == null;
        if (nextStep) {
            pending = chooseNext();
            if (pending == null) {
                if (path.size() == 1) {
                    returnHome();
                    return;
                }
                pending = path.get(path.size() - 2);
            }
        }
        VocoDustRoute.Node current = path.getLast();
        BlockPos from = current.pos();
        BlockPos to = pending.pos();
        if (nextStep && ((from.getX() >> 4) != (to.getX() >> 4) || (from.getZ() >> 4) != (to.getZ() >> 4))) {
            HexTeleportResolver.keepChunkLoaded(world, to);
        }
        if (nextStep && !current.isReceptor() && !pending.isReceptor() && from.getY() != to.getY()) {
            setPos(new Vec3(
                    (from.getX() + (double) to.getX() + 1) * 0.5,
                    Math.max(from.getY(), to.getY()) + 0.52 - TRAIL_EYE_HEIGHT,
                    (from.getZ() + (double) to.getZ() + 1) * 0.5).add(rider.getVehicleAttachmentPoint(this)));
            return;
        }
        setPos(nodePosition(pending).add(rider.getVehicleAttachmentPoint(this)));
        if (!visited.add(pending)) path.removeLast();
        else {
            path.add(pending);
            if (pending.isReceptor()) {
                destination = pending;
                arrivalTick = age;
            }
        }
        pending = null;
    }

    private VocoDustRoute.Node chooseNext() {
        VocoDustRoute.Node current = path.getLast();
        VocoDustRoute.Node previous = path.size() > 1 ? path.get(path.size() - 2) : null;
        VocoDustRoute.Node best = null;
        int bestScore = Integer.MIN_VALUE;
        for (VocoDustRoute.Node candidate : VocoDustRoute.neighbors(world, current)) {
            if (visited.contains(candidate)) continue;
            int score = candidate.isReceptor() ? 4 : 0;
            if (previous != null) {
                score += (current.pos().getX() - previous.pos().getX()) * (candidate.pos().getX() - current.pos().getX());
                score += (current.pos().getZ() - previous.pos().getZ()) * (candidate.pos().getZ() - current.pos().getZ());
            }
            if (score <= bestScore) continue;
            best = candidate;
            bestScore = score;
        }
        return best;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (boarded && passenger == rider) {
            Vec3 landing = departure.landing(rider, world);
            if (landing != null) return landing;
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    private void arrive() {
        var target = VocoTeleportLogic.getEndpointTarget(world, destination.pos(), destination.receptor());
        boarded = false;
        if (HexTeleportResolver.teleportToVocoExit(rider, world, target)) {
            rider.setDeltaMovement(Vec3.ZERO);
            rider.resetFallDistance();
            endRide();
        } else if (rider.getVehicle() == this) {
            boarded = true;
            destination = null;
        } else if (!rider.isPassenger() && rider.level() == world && rider.isAlive()) {
            returnHome();
        } else endRide();
    }

    private void returnHome() {
        boarded = false;
        if (departure.moveHome(rider, world)) endRide();
        else if (rider.getVehicle() == this) {
            boarded = true;
            if (nextReturnTick == 0) MusaMessages.arrivalBlocked(rider);
            nextReturnTick = tickCount + 20;
        } else discardCarrier();
    }

    private void endRide() {
        if (!(rider.getVehicle() instanceof VocoDustRide other) || other == this) VocoDustReturn.clear(rider);
        discardCarrier();
    }

    private void discardCarrier() {
        boarded = false;
        discard();
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!boarded || rider.getVehicle() instanceof VocoDustRide) return;
        if (!rider.isPassenger() && rider.isAlive() && rider.level() == world
                && rider.position().distanceToSqr(position()) <= 4.0D && !departure.moveHome(rider, world)) return;
        VocoDustReturn.clear(rider);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().getVehicle() instanceof VocoDustRide ride) ride.discardCarrier();
    }
}

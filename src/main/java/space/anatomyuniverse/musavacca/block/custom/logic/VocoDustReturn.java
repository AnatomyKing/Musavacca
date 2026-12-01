package space.anatomyuniverse.musavacca.block.custom.logic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public record VocoDustReturn(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch) {
    private static final String KEY = "musavacca:voco_dust_origin";
    private static final String LEGACY_KEY = "musavacca:voco_dust_return";
    private static final Codec<VocoDustReturn> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(VocoDustReturn::dimension),
            Vec3.CODEC.fieldOf("position").forGetter(VocoDustReturn::pos),
            Codec.FLOAT.optionalFieldOf("yaw", 0.0F).forGetter(VocoDustReturn::yaw),
            Codec.FLOAT.optionalFieldOf("pitch", 0.0F).forGetter(VocoDustReturn::pitch)).apply(instance, VocoDustReturn::new));

    static VocoDustReturn capture(ServerPlayer player, ServerLevel level) {
        return new VocoDustReturn(level.dimension(), player.position(), player.getYRot(), player.getXRot());
    }

    void save(ServerPlayer player) {
        player.getPersistentData().put(KEY, CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
    }

    static void clear(ServerPlayer player) {
        player.getPersistentData().remove(KEY);
        player.getPersistentData().remove(LEGACY_KEY);
    }

    Vec3 landing(ServerPlayer player, ServerLevel level) {
        if (!dimension.equals(level.dimension()) || !player.isAlive()) return null;
        Vec3 landing = PortalShape.findCollisionFreePosition(pos, level, player, player.getDimensions(Pose.STANDING));
        if (safe(player, level, landing, player.getAbilities().flying && !player.isSpectator())) return landing;
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(pos));
        landing = DismountHelper.findSafeDismountLocation(player.getType(), level, surface, true);
        return landing != null && safe(player, level, landing, false) ? landing : null;
    }

    boolean moveHome(ServerPlayer player, ServerLevel level) {
        if (player.isPassenger() && !(player.getVehicle() instanceof VocoDustRide)) return false;
        Vec3 landing = landing(player, level);
        if (landing == null) return false;
        player.stopRiding();
        if (player.isPassenger() || player.level() != level) return false;
        player.connection.teleport(landing.x, landing.y, landing.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        return true;
    }

    public static boolean safe(ServerPlayer player, ServerLevel level, Vec3 pos, boolean allowAir) {
        if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)) return false;
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(pos);
        var bounds = box.deflate(1.0E-7);
        BlockPos low = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos high = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        if (level.isOutsideBuildHeight(low.getY()) || level.isOutsideBuildHeight(high.getY())
                || !level.getWorldBorder().isWithinBounds(box)
                || !level.noCollision(player, box)) return false;
        BlockPos floor = BlockPos.containing(bounds.minX, bounds.minY - 0.0625, bounds.minZ);
        for (BlockPos block : BlockPos.betweenClosed(floor, high)) {
            if (player.getType().isBlockDangerous(level.getBlockState(block)) || level.getFluidState(block).is(FluidTags.LAVA))
                return false;
        }
        return allowAir || level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER)
                || level.getBlockCollisions(player, box.move(0, -0.0625, 0)).iterator().hasNext();
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        var data = player.getPersistentData();
        Tag saved = data.get(KEY);
        if (saved != null) {
            var origin = CODEC.parse(NbtOps.INSTANCE, saved).result().orElse(null);
            if (origin != null && !player.isSpectator() && !player.isPassenger()
                    && origin.dimension.equals(level.dimension()) && !origin.moveHome(player, level)) return;
        } else {
            if (!(data.get(LEGACY_KEY) instanceof CompoundTag legacy)) return;
            if (player.isSpectator() && !finishLegacy(player, level, legacy)) return;
        }
        clear(player);
    }

    private static boolean finishLegacy(ServerPlayer player, ServerLevel level, CompoundTag saved) {
        var origin = CODEC.parse(NbtOps.INSTANCE, saved).result().orElse(null);
        if (origin == null || saved.contains("positioned") || !origin.dimension.equals(level.dimension())) origin = capture(player, level);
        if (!origin.moveHome(player, level)) return false;
        saved.putBoolean("positioned", true);
        Tag mode = saved.get("mode");
        GameType fallback = level.getServer().getDefaultGameType();
        GameType previous = mode == null ? fallback : GameType.CODEC.parse(NbtOps.INSTANCE, mode).result().orElse(fallback);
        if (previous == GameType.SPECTATOR) previous = fallback;
        player.setGameMode(previous);
        return previous == GameType.SPECTATOR || !player.isSpectator();
    }
}

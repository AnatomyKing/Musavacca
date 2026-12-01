package space.anatomyuniverse.musavacca.trapdoor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalTrapdoorBlock;
import space.anatomyuniverse.musavacca.block.custom.logic.MusavaccaPortalTrapdoorHitboxes;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalTrapdoorBlockEntity;
import space.anatomyuniverse.musavacca.economy.EconomyConfig;
import space.anatomyuniverse.musavacca.economy.TeleportEconomy;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.teleport.HexTeleportPreloader;
import space.anatomyuniverse.musavacca.teleport.HexTeleportResolver;

import java.util.Optional;
//? if >=1.21.2 {
import java.util.Set;
//?}
//? if >=1.21.2 {
import net.minecraft.world.level.portal.TeleportTransition;
//?} else {
/*import net.minecraft.world.level.portal.DimensionTransition;
*///?}

public final class MusavaccaTrapdoorTeleport {
    private MusavaccaTrapdoorTeleport() {}

    public record ResolvedTrapdoor(
            String ownerKey, ServerLevel level, BlockPos pos, int hexColor, Direction facing, Half half, Vec3 portalCenter) {}

    @Nullable
    public static
            //? if >=1.21.2 {
            TeleportTransition
            //?} else {
            /*DimensionTransition
            *///?}
            getPortalDestination(ServerLevel currentLevel, Entity entity, BlockPos entryPos) {
        ResolvedTrapdoor source = resolveSourceTrapdoor(currentLevel, entryPos).orElse(null);
        if (source == null) return null;
        ResolvedTrapdoor target = resolveLinkedTrapdoor(source).orElse(null);
        if (target == null) return null;
        MusavaccaTrapdoorTeleportTransform.Result transform = MusavaccaTrapdoorTeleportTransform.calculate(entity, source, target);
        int cost = EconomyConfig.musavaccaTrapdoorTeleportCost();
        if (!TeleportEconomy.canAfford(entity, cost)) return null;
        HexTeleportPreloader.prepare(entity, target.level(), transform.position());
        BlockPos targetTicketPos = BlockPos.containing(transform.position());
        var postTeleport =
                //? if >=1.21.2 {
                TeleportTransition
                //?} else {
                /*DimensionTransition
                *///?}
                        .PLAY_PORTAL_SOUND.then(teleportedEntity -> {
                    if (teleportedEntity == entity) TeleportEconomy.tryCharge(teleportedEntity, cost);
                    teleportedEntity.setPortalCooldown();
                    teleportedEntity.setDeltaMovement(transform.deltaMovement());
                    teleportedEntity.placePortalTicket(targetTicketPos);
                });
        //? if >=1.21.2 {
        return new TeleportTransition(
        //?} else {
        /*return new DimensionTransition(
        *///?}
                target.level(),
                transform.position(),
                transform.deltaMovement(),
                transform.yRot(),
                transform.xRot(),
                //? if >=1.21.2 {
                Set.of(),
                //?}
                postTeleport);
    }

    private static Optional<ResolvedTrapdoor> resolveSourceTrapdoor(ServerLevel level, BlockPos entryPos) {
        BlockState state = level.getBlockState(entryPos);
        if (!isOpenPortalTrapdoor(state)) {
            return Optional.empty();
        }
        if (!(level.getBlockEntity(entryPos) instanceof MusavaccaPortalTrapdoorBlockEntity trapdoorBe) || !trapdoorBe.hasHexColor()) {
            return Optional.empty();
        }
        MusavaccaTrapdoorTeleportNetwork.refresh(trapdoorBe);
        String ownerKey = HexTeleportDirectory.trapdoorOwnerKey(trapdoorBe.getDeviceId());
        HexTeleportDirectory directory = HexTeleportDirectory.get(level.getServer());
        HexTeleportDirectory.DoorEndpoint registered = directory.getTrapdoorEndpointByOwner(ownerKey).orElse(null);
        if (registered == null || registered.hexColor() != HexTeleportDirectory.normalizeHex(trapdoorBe.getHexColor())) {
            return Optional.empty();
        }
        return Optional.of(resolvedTrapdoor(ownerKey, level, entryPos, state, trapdoorBe.getHexColor()));
    }

    private static Optional<ResolvedTrapdoor> resolveLinkedTrapdoor(ResolvedTrapdoor source) {
        HexTeleportResolver.ResolvedTrapdoorEndpoint loaded =
                HexTeleportResolver.resolveLinkedTrapdoor(source.level(), source.ownerKey()).orElse(null);
        if (loaded == null) return Optional.empty();
        ServerLevel targetLevel = loaded.level();
        HexTeleportDirectory.DoorEndpoint targetEndpoint = loaded.endpoint();
        BlockPos targetPos = targetEndpoint.ownerPos();
        BlockState targetState = targetLevel.getBlockState(targetPos);
        if (!(targetLevel.getBlockEntity(targetPos) instanceof MusavaccaPortalTrapdoorBlockEntity targetBe) || !targetBe.hasHexColor()) {
            return Optional.empty();
        }
        if (HexTeleportDirectory.normalizeHex(targetBe.getHexColor()) != source.hexColor()) {
            MusavaccaTrapdoorTeleportNetwork.refresh(targetBe);
            return Optional.empty();
        }
        if (!isOpenPortalTrapdoor(targetState)) {
            return Optional.empty();
        }
        return Optional.of(resolvedTrapdoor(targetEndpoint.ownerKey(), targetLevel, targetPos, targetState, targetBe.getHexColor()));
    }

    private static ResolvedTrapdoor resolvedTrapdoor(String ownerKey, ServerLevel level, BlockPos pos, BlockState state, int hexColor) {
        return new ResolvedTrapdoor(
                ownerKey,
                level,
                pos,
                HexTeleportDirectory.normalizeHex(hexColor),
                state.getValue(MusavaccaPortalTrapdoorBlock.FACING),
                state.getValue(MusavaccaPortalTrapdoorBlock.HALF),
                portalCenter(pos, state));
    }

    private static boolean isOpenPortalTrapdoor(BlockState state) {
        return state.getBlock() instanceof MusavaccaPortalTrapdoorBlock
                && state.getValue(MusavaccaPortalTrapdoorBlock.PORTAL)
                && state.getValue(MusavaccaPortalTrapdoorBlock.OPEN);
    }

    private static Vec3 portalCenter(BlockPos pos, BlockState state) {
        VoxelShape panel = MusavaccaPortalTrapdoorHitboxes.portalPanel(state);
        if (panel.isEmpty()) throw new IllegalStateException("Active Musavacca portal trapdoor has no portal panel.");
        AABB bounds = panel.bounds();
        return new Vec3(
                pos.getX() + (bounds.minX + bounds.maxX) * 0.5D,
                pos.getY() + (bounds.minY + bounds.maxY) * 0.5D,
                pos.getZ() + (bounds.minZ + bounds.maxZ) * 0.5D);
    }
}

package space.anatomyuniverse.musavacca.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaMessages;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.entity.custom.PearlPortalBlockEntity;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.UUID;

public final class PearlPortalCreator {
    private PearlPortalCreator() {}

    private static final int PORTAL_SET_FLAGS = Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS;

    public static InteractionResult tryCreatePortal(
            Level level, BlockPos insidePos, int hexColor, @Nullable Player player, @Nullable Direction ignitionFace) {
        var optionalShape = PearlPortalFrame.findIgnitableShape(level, insidePos);
        if (optionalShape.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.FAIL;
        int normalizedHex = MusavaccaTints.rgb(hexColor);
        PearlPortalFrame.Shape detectedShape = optionalShape.get();
        Direction frontDirection = determineFrontDirection(detectedShape, ignitionFace, player);
        PearlPortalFrame.Shape frontOrientedShape = detectedShape.withFrontDirection(frontDirection);
        BlockPos exitAnchor = determineExitAnchor(frontOrientedShape, insidePos, ignitionFace, player);
        Direction upDirection = determineUpDirection(frontOrientedShape, exitAnchor, insidePos, player);
        PearlPortalFrame.Shape shape = frontOrientedShape.withUpDirection(upDirection).withExitAnchor(exitAnchor);
        if (containsExistingPortalBlock(serverLevel, shape)) return InteractionResult.FAIL;
        UUID portalId = UUID.randomUUID();
        HexTeleportDirectory directory = HexTeleportDirectory.get(serverLevel.getServer());
        //? if >=1.21.11 {
        /*HexTeleportDirectory.Result result =
                directory.registerPortalEndpoint(portalId, normalizedHex, serverLevel.dimension().identifier(), shape);
        *///?} else {
        HexTeleportDirectory.Result result =
                directory.registerPortalEndpoint(portalId, normalizedHex, serverLevel.dimension().location(), shape);
        //?}
        if (!result.success()) {
            if (result == HexTeleportDirectory.Result.HEX_OCCUPIED) MusaMessages.hexOccupied(player, normalizedHex);
            return InteractionResult.FAIL;
        }
        boolean initialized = false;
        try {
            placePortalBlocks(serverLevel, shape);
            initialized = initializePortalBlockEntities(serverLevel, shape, portalId, normalizedHex);
            return initialized ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        } finally {
            if (!initialized) rollbackPlacedPortal(serverLevel, shape, portalId);
        }
    }

    private static Direction determineFrontDirection(
            PearlPortalFrame.Shape shape, @Nullable Direction ignitionFace, @Nullable Player player) {
        if (PearlPortalFrame.isValidFrontDirection(shape.axis(), ignitionFace)) return ignitionFace;
        return player == null ? PearlPortalFrame.defaultFrontDirection(shape.axis()) : shape.frontDirectionFromPosition(player.position());
    }

    private static Direction determineUpDirection(
            PearlPortalFrame.Shape shape, BlockPos exitAnchor, BlockPos insidePos, @Nullable Player player) {
        if (!shape.isFlat()) return Direction.UP;
        Direction fromAnchor = shape.upDirectionFromAnchor(exitAnchor);
        if (PearlPortalFrame.isValidUpDirection(shape.axis(), shape.frontDirection(), fromAnchor)) return fromAnchor;
        Vec3 reference = player == null ? Vec3.atCenterOf(insidePos) : player.position();
        Direction fromReference = shape.upDirectionFromReference(reference);
        if (PearlPortalFrame.isValidUpDirection(shape.axis(), shape.frontDirection(), fromReference)) return fromReference;
        return PearlPortalFrame.defaultUpDirection(shape.axis());
    }

    private static BlockPos determineExitAnchor(
            PearlPortalFrame.Shape shape, BlockPos insidePos, @Nullable Direction ignitionFace, @Nullable Player player) {
        Vec3 reference;
        if (player != null) {
            reference = player.position();
        } else if (ignitionFace != null) {
            reference = Vec3.atCenterOf(insidePos.relative(ignitionFace.getOpposite()));
        } else {
            reference = Vec3.atCenterOf(insidePos);
        }
        return shape.closestFrameAnchor(reference);
    }

    private static void placePortalBlocks(ServerLevel level, PearlPortalFrame.Shape shape) {
        BlockState portalState =
                ModBlocks.PEARL_PORTAL.get().defaultBlockState().setValue(ModBlocks.PEARL_PORTAL.get().getAxisProperty(), shape.axis());
        shape.forEachInteriorBlock(pos -> level.setBlock(pos, portalState, PORTAL_SET_FLAGS));
    }

    private static boolean initializePortalBlockEntities(ServerLevel level, PearlPortalFrame.Shape shape, UUID portalId, int hexColor) {
        boolean[] failed = {false};
        shape.forEachInteriorBlock(pos -> {
            if (level.getBlockEntity(pos) instanceof PearlPortalBlockEntity portalBlockEntity) {
                portalBlockEntity.initializePortal(portalId, hexColor, shape);
                if (portalBlockEntity.getGlyph() < 0) failed[0] = true;
            } else {
                failed[0] = true;
            }
        });
        return !failed[0];
    }

    private static boolean containsExistingPortalBlock(ServerLevel level, PearlPortalFrame.Shape shape) {
        boolean[] foundExistingPortal = {false};
        shape.forEachInteriorBlock(pos -> {
            if (level.getBlockState(pos).is(ModBlocks.PEARL_PORTAL.get())) {
                foundExistingPortal[0] = true;
            }
        });
        return foundExistingPortal[0];
    }

    private static void rollbackPlacedPortal(ServerLevel level, PearlPortalFrame.Shape shape, UUID portalId) {
        try {
            shape.forEachInteriorBlock(pos -> {
                if (level.getBlockState(pos).is(ModBlocks.PEARL_PORTAL.get())) level.destroyBlock(pos, false);
            });
        } finally {
            PearlPortalNetwork.removePortal(level, portalId);
        }
    }
}

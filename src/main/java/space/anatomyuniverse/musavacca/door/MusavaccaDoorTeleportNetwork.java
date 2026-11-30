package space.anatomyuniverse.musavacca.door;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalDoorBlockEntity;
import space.anatomyuniverse.musavacca.teleport.HexTeleportAddressNetwork;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.teleport.TeleportDeviceIdentity;

import java.util.UUID;

public final class MusavaccaDoorTeleportNetwork {
    private MusavaccaDoorTeleportNetwork() {}

    public static boolean refresh(MusavaccaPortalDoorBlockEntity door) {
        if (!(door.getLevel() instanceof ServerLevel level)) return false;
        BlockPos pos = door.getBlockPos();
        BlockState state = level.getBlockState(pos);
        door.setDeviceId(TeleportDeviceIdentity.unique(level, pos, door.getDeviceId()));
        if (!door.hasHexColor()
                || !(state.getBlock() instanceof MusavaccaPortalDoorBlock)
                || state.getValue(MusavaccaPortalDoorBlock.HALF) != DoubleBlockHalf.LOWER
                || !state.getValue(MusavaccaPortalDoorBlock.LIT)) {
            removeDoor(level, door.getDeviceId());
            door.setGlyph(-1);
            return false;
        }
        if (tryRegister(door).success()) return true;
        HexTeleportDirectory.Endpoint previous = HexTeleportDirectory.get(level.getServer()).getEndpoint(door.getDeviceId()).orElse(null);
        if (previous != null && previous.kind() == HexTeleportDirectory.Kind.PORTAL_DOOR
                && previous.hexColor() != HexTeleportDirectory.normalizeHex(door.getHexColor())) {
            door.setHexColor(previous.hexColor());
            door.setGlyph(previous.glyph());
            return true;
        }
        door.setGlyph(-1);
        return false;
    }

    public static HexTeleportDirectory.Result tryRegister(MusavaccaPortalDoorBlockEntity door) {
        if (!(door.getLevel() instanceof ServerLevel level) || !door.hasHexColor()) {
            return HexTeleportDirectory.Result.INVALID_OWNER;
        }
        BlockPos pos = door.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MusavaccaPortalDoorBlock)
                || state.getValue(MusavaccaPortalDoorBlock.HALF) != DoubleBlockHalf.LOWER) {
            return HexTeleportDirectory.Result.INVALID_OWNER;
        }
        door.setDeviceId(TeleportDeviceIdentity.unique(level, pos, door.getDeviceId()));
        MinecraftServer server = level.getServer();
        HexTeleportDirectory directory = HexTeleportDirectory.get(server);
        HexTeleportDirectory.Endpoint previous = directory.getEndpoint(door.getDeviceId()).orElse(null);
        int previousHex = previous == null ? -1 : previous.hexColor();
        int resolvedHex = HexTeleportDirectory.normalizeHex(door.getHexColor());
        //? if >=1.21.11 {
        /*HexTeleportDirectory.Result result = directory.registerDoorEndpoint(
                door.getDeviceId(), resolvedHex, level.dimension().identifier(), pos);
        *///?} else {
        HexTeleportDirectory.Result result = directory.registerDoorEndpoint(
                door.getDeviceId(), resolvedHex, level.dimension().location(), pos);
        //?}
        if (result.success()) {
            door.setGlyph(directory.getEndpoint(door.getDeviceId()).map(HexTeleportDirectory.Endpoint::glyph).orElse(-1));
            if (previousHex >= 0 && previousHex != resolvedHex) {
                HexTeleportAddressNetwork.addressChanged(server, previousHex, resolvedHex);
            }
        }
        return result;
    }

    public static void removeDoor(ServerLevel level, UUID deviceId) {
        if (level == null || deviceId == null) return;
        HexTeleportAddressNetwork.releaseOwner(level.getServer(), HexTeleportDirectory.doorOwnerKey(deviceId));
    }
}

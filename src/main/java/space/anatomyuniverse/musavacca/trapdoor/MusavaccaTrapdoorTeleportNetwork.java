package space.anatomyuniverse.musavacca.trapdoor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalTrapdoorBlock;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalTrapdoorBlockEntity;
import space.anatomyuniverse.musavacca.teleport.HexTeleportAddressNetwork;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.teleport.TeleportDeviceIdentity;

import java.util.UUID;

public final class MusavaccaTrapdoorTeleportNetwork {
    private MusavaccaTrapdoorTeleportNetwork() {}

    public static boolean refresh(MusavaccaPortalTrapdoorBlockEntity trapdoor) {
        if (!(trapdoor.getLevel() instanceof ServerLevel level)) return false;
        BlockPos pos = trapdoor.getBlockPos();
        BlockState state = level.getBlockState(pos);
        trapdoor.setDeviceId(TeleportDeviceIdentity.unique(level, pos, trapdoor.getDeviceId()));
        if (!trapdoor.hasHexColor()
                || !(state.getBlock() instanceof MusavaccaPortalTrapdoorBlock)
                || !state.getValue(MusavaccaPortalTrapdoorBlock.LIT)) {
            removeTrapdoor(level, trapdoor.getDeviceId());
            trapdoor.setGlyph(-1);
            return false;
        }
        if (tryRegister(trapdoor).success()) return true;
        HexTeleportDirectory.Endpoint previous = HexTeleportDirectory.get(level.getServer()).getEndpoint(trapdoor.getDeviceId()).orElse(null);
        if (previous != null && previous.kind() == HexTeleportDirectory.Kind.PORTAL_TRAPDOOR
                && previous.hexColor() != HexTeleportDirectory.normalizeHex(trapdoor.getHexColor())) {
            trapdoor.setHexColor(previous.hexColor());
            trapdoor.setGlyph(previous.glyph());
            return true;
        }
        trapdoor.setGlyph(-1);
        return false;
    }

    public static HexTeleportDirectory.Result tryRegister(MusavaccaPortalTrapdoorBlockEntity trapdoor) {
        if (!(trapdoor.getLevel() instanceof ServerLevel level) || !trapdoor.hasHexColor()) {
            return HexTeleportDirectory.Result.INVALID_OWNER;
        }
        BlockPos pos = trapdoor.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MusavaccaPortalTrapdoorBlock)) {
            return HexTeleportDirectory.Result.INVALID_OWNER;
        }
        trapdoor.setDeviceId(TeleportDeviceIdentity.unique(level, pos, trapdoor.getDeviceId()));
        MinecraftServer server = level.getServer();
        HexTeleportDirectory directory = HexTeleportDirectory.get(server);
        HexTeleportDirectory.Endpoint previous = directory.getEndpoint(trapdoor.getDeviceId()).orElse(null);
        int previousHex = previous == null ? -1 : previous.hexColor();
        int resolvedHex = HexTeleportDirectory.normalizeHex(trapdoor.getHexColor());
        //? if >=1.21.11 {
        /*HexTeleportDirectory.Result result = directory.registerTrapdoorEndpoint(
                trapdoor.getDeviceId(), resolvedHex, level.dimension().identifier(), pos);
        *///?} else {
        HexTeleportDirectory.Result result = directory.registerTrapdoorEndpoint(
                trapdoor.getDeviceId(), resolvedHex, level.dimension().location(), pos);
        //?}
        if (result.success()) {
            trapdoor.setGlyph(directory.getEndpoint(trapdoor.getDeviceId()).map(HexTeleportDirectory.Endpoint::glyph).orElse(-1));
            if (previousHex >= 0 && previousHex != resolvedHex) {
                HexTeleportAddressNetwork.addressChanged(server, previousHex, resolvedHex);
            }
        }
        return result;
    }

    public static void removeTrapdoor(ServerLevel level, UUID deviceId) {
        if (level == null || deviceId == null) return;
        HexTeleportAddressNetwork.releaseOwner(level.getServer(), HexTeleportDirectory.trapdoorOwnerKey(deviceId));
    }
}

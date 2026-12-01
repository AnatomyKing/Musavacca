package space.anatomyuniverse.musavacca.gui.voco;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalDoorBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalTrapdoorBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoPostBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;

public final class VocoCameraServerSessions {
    private static final long SESSION_LIFETIME_TICKS = 20L * 60L * 10L;
    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

    private VocoCameraServerSessions() {}

    public static void begin(ServerPlayer player, BlockPos pos, ReceptorPosition receptor) {
        Session session =
                new Session(
                        player.level().dimension(),
                        pos.immutable(),
                        receptor.id(),
                        player.position(),
                        deviceId(player.level().getBlockEntity(pos)),
                        player.level().getGameTime() + SESSION_LIFETIME_TICKS);
        SESSIONS.put(player, session);
    }

    public static void end(ServerPlayer player) {
        SESSIONS.remove(player);
    }

    public static Session consume(ServerPlayer player, BlockPos pos, int receptorId) {
        Session session = SESSIONS.remove(player);
        if (session == null) return null;
        if (player.level().getGameTime() > session.expiresAtGameTime()) return null;
        if (!session.dimension().equals(player.level().dimension()) || !session.pos().equals(pos) || session.receptorId() != receptorId) {
            return null;
        }
        if (session.deviceId() == null || !session.deviceId().equals(deviceId(player.level().getBlockEntity(pos)))) return null;
        return session;
    }

    private static UUID deviceId(BlockEntity owner) {
        if (owner instanceof VocoTableBlockEntity table) return table.getDeviceId();
        if (owner instanceof VocoPostBlockEntity post) return post.getDeviceId();
        if (owner instanceof MusavaccaPortalDoorBlockEntity door) return door.getDeviceId();
        if (owner instanceof MusavaccaPortalTrapdoorBlockEntity trapdoor) return trapdoor.getDeviceId();
        return null;
    }

    public record Session(ResourceKey<Level> dimension, BlockPos pos, int receptorId, Vec3 capturedTarget, UUID deviceId, long expiresAtGameTime) {}
}

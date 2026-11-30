package space.anatomyuniverse.musavacca.gui.menu.payloads;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.gui.menu.VocoDialerMenu;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

import java.util.UUID;

public record VocoDialerActionPayload(int containerId, int button, int sequence, UUID token) implements CustomPacketPayload {
    //? if >=1.21.11 {
    /*public static final Type<VocoDialerActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_dialer_action"));
    *///?} else {
    public static final Type<VocoDialerActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_dialer_action"));
    //?}
    public static final StreamCodec<ByteBuf, VocoDialerActionPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VocoDialerActionPayload decode(ByteBuf buffer) {
            return new VocoDialerActionPayload(buffer.readInt(), buffer.readInt(), buffer.readInt(),
                    new UUID(buffer.readLong(), buffer.readLong()));
        }

        @Override
        public void encode(ByteBuf buffer, VocoDialerActionPayload payload) {
            buffer.writeInt(payload.containerId());
            buffer.writeInt(payload.button());
            buffer.writeInt(payload.sequence());
            buffer.writeLong(payload.token().getMostSignificantBits());
            buffer.writeLong(payload.token().getLeastSignificantBits());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VocoDialerActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)
                || !(player.containerMenu instanceof VocoDialerMenu menu)
                || menu.containerId != payload.containerId()) return;
        menu.handleAction(player, payload.button(), payload.sequence(), payload.token());
    }
}

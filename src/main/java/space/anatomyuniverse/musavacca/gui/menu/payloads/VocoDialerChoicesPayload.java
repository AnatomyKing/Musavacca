package space.anatomyuniverse.musavacca.gui.menu.payloads;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import space.anatomyuniverse.musavacca.MusaCore;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

import java.util.UUID;

public record VocoDialerChoicesPayload(int containerId, int sequence, UUID token, int address, int firstGlyph, int secondGlyph)
        implements CustomPacketPayload {
    //? if >=1.21.11 {
    /*public static final Type<VocoDialerChoicesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_dialer_choices"));
    *///?} else {
    public static final Type<VocoDialerChoicesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_dialer_choices"));
    //?}
    public static final StreamCodec<ByteBuf, VocoDialerChoicesPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VocoDialerChoicesPayload decode(ByteBuf buffer) {
            return new VocoDialerChoicesPayload(buffer.readInt(), buffer.readInt(), new UUID(buffer.readLong(), buffer.readLong()),
                    buffer.readInt(), buffer.readInt(), buffer.readInt());
        }

        @Override
        public void encode(ByteBuf buffer, VocoDialerChoicesPayload payload) {
            buffer.writeInt(payload.containerId());
            buffer.writeInt(payload.sequence());
            buffer.writeLong(payload.token().getMostSignificantBits());
            buffer.writeLong(payload.token().getLeastSignificantBits());
            buffer.writeInt(payload.address());
            buffer.writeInt(payload.firstGlyph());
            buffer.writeInt(payload.secondGlyph());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

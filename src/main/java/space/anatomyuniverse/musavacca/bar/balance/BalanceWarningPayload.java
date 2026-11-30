package space.anatomyuniverse.musavacca.bar.balance;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import space.anatomyuniverse.musavacca.MusaCore;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public record BalanceWarningPayload(int requiredAmount) implements CustomPacketPayload {
    //? if >=1.21.11 {
    /*public static final Type<BalanceWarningPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "balance_warning"));
    *///?} else {
    public static final Type<BalanceWarningPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "balance_warning"));
    //?}
    public static final StreamCodec<ByteBuf, BalanceWarningPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, BalanceWarningPayload::requiredAmount, BalanceWarningPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

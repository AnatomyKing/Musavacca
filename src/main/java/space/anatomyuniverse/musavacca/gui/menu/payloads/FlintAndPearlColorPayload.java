package space.anatomyuniverse.musavacca.gui.menu.payloads;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.gui.menu.FlintAndPearlMenu;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public record FlintAndPearlColorPayload(int containerId, int hexColor) implements CustomPacketPayload {
    //? if >=1.21.11 {
    /*public static final Type<FlintAndPearlColorPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "flint_and_pearl_color"));
    *///?} else {
    public static final Type<FlintAndPearlColorPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "flint_and_pearl_color"));
    //?}
    public static final StreamCodec<ByteBuf, FlintAndPearlColorPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, FlintAndPearlColorPayload::containerId,
                    ByteBufCodecs.VAR_INT, FlintAndPearlColorPayload::hexColor, FlintAndPearlColorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FlintAndPearlColorPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof FlintAndPearlMenu menu)
                || menu.containerId != payload.containerId()) return;
        if (!menu.applyHexColor(player, payload.hexColor())) return;
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.broadcastChanges();
    }
}

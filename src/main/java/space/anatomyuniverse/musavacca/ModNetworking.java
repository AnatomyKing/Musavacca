package space.anatomyuniverse.musavacca;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import space.anatomyuniverse.musavacca.bar.balance.BalanceSyncPayload;
import space.anatomyuniverse.musavacca.bar.balance.BalanceWarningPayload;
import space.anatomyuniverse.musavacca.bar.hunger.BonusHungerSyncPayload;
import space.anatomyuniverse.musavacca.effect.playerstatus.PlayerStatusActionPayload;
import space.anatomyuniverse.musavacca.effect.playerstatus.PlayerStatusCallerPayload;
import space.anatomyuniverse.musavacca.gui.menu.payloads.FlintAndPearlColorPayload;
import space.anatomyuniverse.musavacca.gui.menu.payloads.VocoCallerStatePayload;
import space.anatomyuniverse.musavacca.gui.menu.payloads.VocoDialerActionPayload;
import space.anatomyuniverse.musavacca.gui.menu.payloads.VocoDialerChoicesPayload;
import space.anatomyuniverse.musavacca.gui.voco.VocoCameraSelectionPayload;
import space.anatomyuniverse.musavacca.gui.voco.VocoCameraStartPayload;
import space.anatomyuniverse.musavacca.gui.voco.VocoDustRideCancelPayload;
//? if <1.21.6 {
/*import space.anatomyuniverse.musavacca.bar.balance.ClientBalanceData;
*///?}
//? if <1.21.6 {
/*import space.anatomyuniverse.musavacca.bar.hunger.ClientBonusHungerData;
*///?}
//? if <1.21.6 {
/*import space.anatomyuniverse.musavacca.effect.playerstatus.PlayerStatusClient;
*///?}
//? if <1.21.6 {
/*import space.anatomyuniverse.musavacca.gui.voco.VocoCameraClient;
import space.anatomyuniverse.musavacca.gui.ModMenuEvents;
*///?}

public final class ModNetworking {
    private ModNetworking() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetworking::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("musavacca")
                //? if >=1.21.6 {
                .playToClient(PlayerStatusCallerPayload.TYPE, PlayerStatusCallerPayload.STREAM_CODEC)
                .playToClient(BonusHungerSyncPayload.TYPE, BonusHungerSyncPayload.STREAM_CODEC)
                .playToClient(BalanceSyncPayload.TYPE, BalanceSyncPayload.STREAM_CODEC)
                .playToClient(BalanceWarningPayload.TYPE, BalanceWarningPayload.STREAM_CODEC)
                .playToClient(VocoCameraStartPayload.TYPE, VocoCameraStartPayload.STREAM_CODEC)
                .playToClient(VocoDialerChoicesPayload.TYPE, VocoDialerChoicesPayload.STREAM_CODEC)
                //?} else {
                /*.playToClient(
                        PlayerStatusCallerPayload.TYPE,
                        PlayerStatusCallerPayload.STREAM_CODEC,
                        (payload, context) -> PlayerStatusClient.setCaller(payload))
                .playToClient(
                        BonusHungerSyncPayload.TYPE,
                        BonusHungerSyncPayload.STREAM_CODEC,
                        (payload, context) -> ClientBonusHungerData.set(payload.food(), payload.saturation(), payload.active()))
                .playToClient(
                        BalanceSyncPayload.TYPE,
                        BalanceSyncPayload.STREAM_CODEC,
                        (payload, context) -> ClientBalanceData.set(payload.balance(), payload.active()))
                .playToClient(
                        BalanceWarningPayload.TYPE,
                        BalanceWarningPayload.STREAM_CODEC,
                        (payload, context) -> ClientBalanceData.warn(payload.requiredAmount()))
                .playToClient(
                        VocoCameraStartPayload.TYPE,
                        VocoCameraStartPayload.STREAM_CODEC,
                        (payload, context) -> VocoCameraClient.start(payload))
                .playToClient(
                        VocoDialerChoicesPayload.TYPE,
                        VocoDialerChoicesPayload.STREAM_CODEC,
                        (payload, context) -> ModMenuEvents.applyDialerChoices(payload))
                *///?}
                .playToServer(VocoCameraSelectionPayload.TYPE, VocoCameraSelectionPayload.STREAM_CODEC, VocoCameraSelectionPayload::handle)
                .playToServer(FlintAndPearlColorPayload.TYPE, FlintAndPearlColorPayload.STREAM_CODEC, FlintAndPearlColorPayload::handle)
                .playToServer(VocoCallerStatePayload.TYPE, VocoCallerStatePayload.STREAM_CODEC, VocoCallerStatePayload::handle)
                .playToServer(VocoDialerActionPayload.TYPE, VocoDialerActionPayload.STREAM_CODEC, VocoDialerActionPayload::handle)
                .playToServer(PlayerStatusActionPayload.TYPE, PlayerStatusActionPayload.STREAM_CODEC, PlayerStatusActionPayload::handle)
                .playToServer(VocoDustRideCancelPayload.TYPE, VocoDustRideCancelPayload.STREAM_CODEC, VocoDustRideCancelPayload::handle);
    }
}

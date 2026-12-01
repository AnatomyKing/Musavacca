package space.anatomyuniverse.musavacca.gui.voco;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
//? if >=1.21.6 {
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
//?}

public final class VocoCameraClientModEvents {
    private VocoCameraClientModEvents() {}

    public static void register(IEventBus modBus) {
        //? if >=1.21.6 {
        modBus.addListener(VocoCameraClientModEvents::registerClientPayloads);
        //?}
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onClientTickPost);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onMouseButton);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onInteractionKey);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onGuiLayer);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onLogout);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onPlayerClone);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onRenderPlayer);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onBlockScreenEffect);
        NeoForge.EVENT_BUS.addListener(VocoCameraClient::onCameraSize);
    }

    //? if >=1.21.6 {
    private static void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(VocoCameraStartPayload.TYPE, (payload, context) -> VocoCameraClient.start(payload));
    }
    //?}
}

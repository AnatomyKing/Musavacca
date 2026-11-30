package space.anatomyuniverse.musavacca.gui;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.minecraft.client.Minecraft;
import space.anatomyuniverse.musavacca.gui.menu.VocoDialerMenu;
import space.anatomyuniverse.musavacca.gui.menu.payloads.VocoDialerChoicesPayload;
//? if >=1.21.6 {
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
//?}
import space.anatomyuniverse.musavacca.gui.screen.FlintAndPearlScreen;
import space.anatomyuniverse.musavacca.gui.screen.VocoCallerScreen;
import space.anatomyuniverse.musavacca.gui.screen.VocoDialerScreen;

public final class ModMenuEvents {
    private ModMenuEvents() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModMenuEvents::registerScreens);
        //? if >=1.21.6 {
        modBus.addListener(ModMenuEvents::registerClientPayloads);
        //?}
    }

    //? if >=1.21.6 {
    private static void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(VocoDialerChoicesPayload.TYPE, (payload, context) -> applyDialerChoices(payload));
    }
    //?}

    public static void applyDialerChoices(VocoDialerChoicesPayload payload) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof VocoDialerMenu menu) menu.applyChoices(payload);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuRegistries.VOCO_DIALER_MENU.get(), VocoDialerScreen::new);
        event.register(ModMenuRegistries.VOCO_CALLER_MENU.get(), VocoCallerScreen::new);
        event.register(ModMenuRegistries.FLINT_AND_PEARL_MENU.get(), FlintAndPearlScreen::new);
    }
}

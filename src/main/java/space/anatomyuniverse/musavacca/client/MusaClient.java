package space.anatomyuniverse.musavacca.client;

import net.neoforged.bus.api.IEventBus;
import space.anatomyuniverse.musavacca.bar.balance.BalanceClientModEvents;
import space.anatomyuniverse.musavacca.bar.hunger.BonusHungerClientModEvents;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntityRenderers;
import space.anatomyuniverse.musavacca.effect.playerstatus.PlayerStatusClient;
import space.anatomyuniverse.musavacca.entity.ModEntityRenderers;
import space.anatomyuniverse.musavacca.entity.projectile.PotassiumProjectileRenderer;
import space.anatomyuniverse.musavacca.gui.ModMenuEvents;
import space.anatomyuniverse.musavacca.gui.tooltip.HexTooltipClient;
import space.anatomyuniverse.musavacca.gui.voco.VocoCameraClientModEvents;
import space.anatomyuniverse.musavacca.item.custom.potassium.PotassiumDropProtection;
import space.anatomyuniverse.musavacca.particle.ModParticleProviders;
import space.anatomyuniverse.musavacca.particle.tinted.PearlBlockParticles;
import space.anatomyuniverse.musavacca.render.MusaRenderLayers;
import space.anatomyuniverse.musavacca.tint.ModTints;
import space.anatomyuniverse.musavacca.tint.SpriteTint;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import space.anatomyuniverse.musavacca.vococaller.VocoCallerTooltipClient;
//? if <1.21.4 {
/*import space.anatomyuniverse.musavacca.client.helmet.CustomHelmetModels;
*///?}

public final class MusaClient {
    private MusaClient() {}

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> SpriteTint.reset());
        ModTints.register(modBus);
        //? if <26.1 {
        modBus.addListener(MusaRenderLayers::onClientSetup);
        //?}
        modBus.addListener(MusaRenderLayers::onModifyBakingResult);
        //? if <1.21.4 {
        /*CustomHelmetModels.register(modBus);
        *///?}
        //? if <1.21.2 {
        /*PearlIgniterModels.register(modBus);
        *///?}
        ModMenuEvents.register(modBus);
        VocoCallerTooltipClient.register(modBus);
        HexTooltipClient.register(modBus);
        ModEntityRenderers.register(modBus);
        modBus.addListener(PotassiumProjectileRenderer::register);
        PotassiumDropProtection.register();
        ModBlockEntityRenderers.register(modBus);
        ModParticleProviders.register(modBus);
        modBus.addListener(PearlBlockParticles::register);
        BonusHungerClientModEvents.register(modBus);
        BalanceClientModEvents.register(modBus);
        VocoCameraClientModEvents.register(modBus);
        PlayerStatusClient.register(modBus);
    }
}

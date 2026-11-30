package space.anatomyuniverse.musavacca.particle;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import space.anatomyuniverse.musavacca.particle.particles.GlinsterParticle;
import space.anatomyuniverse.musavacca.particle.particles.HexSporeBlossomAirParticle;
import space.anatomyuniverse.musavacca.particle.particles.PearlGlyphPortalParticle;
import space.anatomyuniverse.musavacca.particle.tinted.PearlBlockParticles;

public final class ModParticleProviders {
    private ModParticleProviders() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModParticleProviders::registerParticles);
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticleTypes.GLINSTER.get(), sprites -> {
            PearlBlockParticles.setSprites(sprites);
            return new GlinsterParticle.Provider(sprites, false);
        });
        event.registerSpriteSet(ModParticleTypes.GLINSTER_BURST.get(), sprites -> new GlinsterParticle.Provider(sprites, true));
        event.registerSpriteSet(ModParticleTypes.HEX_SPORE_BLOSSOM_AIR.get(), HexSporeBlossomAirParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.PEARL_G.get(), PearlGlyphPortalParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.PEARL_2.get(), PearlGlyphPortalParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.PEARL_H.get(), PearlGlyphPortalParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.PEARL_C.get(), PearlGlyphPortalParticle.Provider::new);
    }
}

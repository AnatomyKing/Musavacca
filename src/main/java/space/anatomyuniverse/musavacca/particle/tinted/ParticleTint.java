package space.anatomyuniverse.musavacca.particle.tinted;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.entity.renderer.LayeredBlockTint;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles.Settings;
import space.anatomyuniverse.musavacca.tint.SpriteTintLayers;

import java.util.Objects;
import java.util.function.Predicate;

public record ParticleTint(int color, Settings settings, Predicate<Particle> filter) {
    public ParticleTint {
        Objects.requireNonNull(settings);
        Objects.requireNonNull(filter);
    }

    @Nullable
    public static ParticleTint of(int color, Settings settings, Predicate<Particle> filter) {
        return MusavaccaTints.hasTint(color) ? new ParticleTint(color, settings, filter) : null;
    }

    public boolean matchesSprite(TextureAtlasSprite sprite) {
        if (!MusavaccaTints.hasTint(color)) return false;
        var atlas = sprite.atlasLocation();
        if (!atlas.equals(TextureAtlas.LOCATION_PARTICLES)
                && !(atlas.equals(TextureAtlas.LOCATION_BLOCKS) && LayeredBlockTint.isFlame(sprite.contents()))) return false;
        var layers = SpriteTintLayers.layers(sprite, settings.dynamic());
        return layers != null && layers.sprites() != null;
    }
}

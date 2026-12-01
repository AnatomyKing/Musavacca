package space.anatomyuniverse.musavacca.particle.tinted;

import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.particle.particles.PearlGlyphPortalParticle;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles;

import java.util.function.Supplier;

public final class ParticleCapture {
    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

    private ParticleCapture() {}

    private static final class Scope {
        @Nullable private final ParticleTint tint;
        private Vec3 offset;

        private Scope(@Nullable ParticleTint tint, Vec3 offset) {
            this.tint = tint;
            this.offset = offset;
        }
    }

    public static void spawnGlyph(Level level, SimpleParticleType particle, int color,
                                  double x, double y, double z, double dx, double dy, double dz) {
        run(ParticleTint.of(color, PearlTintProfiles.PORTAL_GLYPH, p -> p instanceof PearlGlyphPortalParticle),
                Vec3.ZERO, () -> level.addParticle(particle, x, y, z, dx, dy, dz));
    }

    public static void run(@Nullable ParticleTint tint, Vec3 offset, Runnable emit) {
        call(tint, offset, () -> {
            emit.run();
            return null;
        });
    }

    public static <T> T call(@Nullable ParticleTint tint, Vec3 offset, Supplier<T> emit) {
        offset = canonicalOffset(offset);
        Scope previous = CURRENT.get();
        if (previous == null && tint == null && offset == Vec3.ZERO) return emit.get();
        CURRENT.set(new Scope(tint, offset));
        try {
            return emit.get();
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    public static Vec3 offset() {
        Scope scope = CURRENT.get();
        return scope == null ? Vec3.ZERO : scope.offset;
    }

    public static void setOffset(Vec3 offset) {
        Scope scope = CURRENT.get();
        if (scope != null) scope.offset = canonicalOffset(offset);
    }

    private static Vec3 canonicalOffset(Vec3 offset) {
        return offset.x == 0 && offset.y == 0 && offset.z == 0 ? Vec3.ZERO : offset;
    }

    @Nullable
    public static Particle wrap(@Nullable Particle particle) {
        Scope scope = CURRENT.get();
        if (scope == null || particle == null) return particle;
        ParticleTint tint = scope.tint;
        if (tint == null || !particle.isAlive() || particle instanceof TintedParticle
                || !(particle instanceof TintedParticle.Source source) || !tint.filter().test(particle)) return particle;
        return source.musavacca$wrap(tint);
    }
}

package space.anatomyuniverse.musavacca.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import space.anatomyuniverse.musavacca.particle.tinted.TintedParticle;
import space.anatomyuniverse.musavacca.particle.tinted.ParticleTint;
//? if <1.21.9 {
import net.minecraft.client.particle.TextureSheetParticle;
//?}

//? if >=1.21.9 {
/*@Mixin(SingleQuadParticle.class)
*///?} else {
@Mixin(TextureSheetParticle.class)
//?}
public abstract class ParticleSourceMixin extends Particle implements TintedParticle.Source {
    //? if >=1.21.9 {
    /*@Shadow protected float alpha;
    @Shadow protected float roll;
    @Shadow protected float oRoll;
    *///?}
    @Shadow protected TextureAtlasSprite sprite;

    @Shadow
    protected abstract float getU0();

    @Shadow
    protected abstract float getU1();

    @Shadow
    protected abstract float getV0();

    @Shadow
    protected abstract float getV1();

    protected ParticleSourceMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public Particle musavacca$wrap(ParticleTint tint) {
        if (this.sprite == null || !tint.matchesSprite(this.sprite)) return this;
        //? if >=1.21.9 {
        /*if (this.getGroup() != ParticleRenderType.SINGLE_QUADS) return this;
        *///?} else {
        ParticleRenderType type = this.getRenderType();
        if (type == ParticleRenderType.NO_RENDER || type == ParticleRenderType.CUSTOM) return this;
        if (type != ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT
                && type != ParticleRenderType.PARTICLE_SHEET_OPAQUE && type != ParticleRenderType.TERRAIN_SHEET) return this;
        //?}
        return new TintedParticle(this.level, (SingleQuadParticle) (Object) this, this.sprite, tint);
    }

    @Override
    public void musavacca$copyTo(TintedParticle target) {
        target.copyState(
                this.x, this.y, this.z, this.xo, this.yo, this.zo, this.roll, this.oRoll, this.alpha, this.age, this.lifetime, this.sprite);
        target.setBoundingBox(this.getBoundingBox());
    }

    @Override
    public float musavacca$u0() {
        return this.getU0();
    }

    @Override
    public float musavacca$u1() {
        return this.getU1();
    }

    @Override
    public float musavacca$v0() {
        return this.getV0();
    }

    @Override
    public float musavacca$v1() {
        return this.getV1();
    }

    @Override
    public int musavacca$light(float partialTick) {
        //? if >=26.1 {
        /*return this.getLightCoords(partialTick);
        *///?} else {
        return this.getLightColor(partialTick);
        //?}
    }
}

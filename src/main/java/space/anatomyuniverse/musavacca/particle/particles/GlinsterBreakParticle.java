package space.anatomyuniverse.musavacca.particle.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
//? if >=1.21.9 {
/*import net.minecraft.client.particle.SingleQuadParticle;
*///?} else {
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
//?}

//? if >=1.21.9 {
/*public final class GlinsterBreakParticle extends SingleQuadParticle {
*///?} else {
public final class GlinsterBreakParticle extends TextureSheetParticle {
//?}
    private final SpriteSet sprites;
    private final int animationOffset;

    public GlinsterBreakParticle(
            ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        //? if >=1.21.9 {
        /*super(level, x, y, z, xd, yd, zd, sprites.first());
        *///?} else {
        super(level, x, y, z, xd, yd, zd);
        //?}
        this.sprites = sprites;
        this.gravity = 1.0F;
        this.quadSize *= 0.85F;
        this.roll = this.oRoll = this.random.nextFloat() * (float) (Math.PI * 2);
        this.animationOffset = this.random.nextInt(this.lifetime / 2 + 1);
        this.updateSprite();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isAlive()) this.updateSprite();
    }

    private void updateSprite() {
        this.setSprite(this.sprites.get(this.age + this.animationOffset, this.lifetime + this.animationOffset));
    }

    //? if >=1.21.9 {
    /*@Override
    public Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
    *///?} else {
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    //?}
}

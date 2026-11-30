package space.anatomyuniverse.musavacca.particle.tinted;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Quaternionf;
import space.anatomyuniverse.musavacca.tint.SpriteTintLayers;

import java.util.Optional;

//? if >=26.1 {
/*import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
*///?} else if >=1.21.9 {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?} else {
import com.mojang.blaze3d.vertex.VertexConsumer;
//?}
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.ParticleLimit;
*///?} else {
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleGroup;
import net.minecraft.world.phys.AABB;
//?}

public final class TintedParticle extends SingleQuadParticle {
    private final SingleQuadParticle original;
    private final Source source;
    private final ParticleTint tint;
    private TextureAtlasSprite paletteSprite;
    private boolean tintFrame;
    private SpriteTintLayers.Tones tones;
    private TextureAtlasSprite[] layers;
    private int[] colors;
    private boolean rendering;
    private float renderU0, renderU1, renderV0, renderV1, renderSize;
    private int renderLight;
    //? if <1.21.9 {
    private TextureAtlasSprite sprite;
    //?}

    public TintedParticle(ClientLevel level, SingleQuadParticle original, TextureAtlasSprite sprite, ParticleTint tint) {
        super(level, 0, 0, 0
                //? if >=1.21.9 {
                /*, sprite
                *///?}
        );
        this.original = original;
        this.source = (Source) original;
        this.source.musavacca$copyTo(this);
        this.tint = tint;
    }

    private void updatePalette() {
        if (paletteSprite == sprite) return;
        paletteSprite = sprite;
        tintFrame = sprite != null && tint.matchesSprite(sprite);
        var data = tintFrame ? SpriteTintLayers.layers(sprite, tint.settings().dynamic()) : null;
        layers = data == null ? null : data.sprites();
        if (layers == null) {
            tones = null;
            colors = null;
        } else if (tones != data.tones()) {
            tones = data.tones();
            colors = SpriteTintLayers.palette(tint.color(), tint.settings(), tones);
            if (colors == null || colors.length != layers.length) tintFrame = false;
        }
    }

    @Override
    public void tick() {
        if (this.original.isAlive()) this.original.tick();
        if (!this.original.isAlive()) {
            super.remove();
            return;
        }
        this.source.musavacca$copyTo(this);
    }

    @Override
    public void remove() {
        super.remove();
        if (this.original.isAlive()) this.original.remove();
    }

    public void copyState(
            double x,
            double y,
            double z,
            double xo,
            double yo,
            double zo,
            float roll,
            float oRoll,
            float alpha,
            int age,
            int lifetime,
            TextureAtlasSprite sprite) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.xo = xo;
        this.yo = yo;
        this.zo = zo;
        this.roll = roll;
        this.oRoll = oRoll;
        this.alpha = alpha;
        this.age = age;
        this.lifetime = lifetime;
        this.sprite = sprite;
    }

    @Override
    public float getQuadSize(float partialTick) {
        return this.rendering ? this.renderSize : this.original.getQuadSize(partialTick);
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return this.original.getFacingCameraMode();
    }

    @Override
    protected float getU0() {
        return this.rendering ? this.renderU0 : this.source.musavacca$u0();
    }

    @Override
    protected float getU1() {
        return this.rendering ? this.renderU1 : this.source.musavacca$u1();
    }

    @Override
    protected float getV0() {
        return this.rendering ? this.renderV0 : this.source.musavacca$v0();
    }

    @Override
    protected float getV1() {
        return this.rendering ? this.renderV1 : this.source.musavacca$v1();
    }

    @Override
    //? if >=1.21.9 {
    /*public void extract(QuadParticleRenderState output, Camera camera, float partialTick) {
        updatePalette();
        if (tintFrame) super.extract(output, camera, partialTick);
        else original.extract(output, camera, partialTick);
    }
    *///?} else {
    public void render(VertexConsumer output, Camera camera, float partialTick) {
        updatePalette();
        if (tintFrame) super.render(output, camera, partialTick);
        else original.render(output, camera, partialTick);
    }
    //?}

    @Override
    //? if >=1.21.9 {
    /*protected void extractRotatedQuad(QuadParticleRenderState output, Quaternionf rotation, float x, float y, float z, float partialTick) {
    *///?} else {
    protected void renderRotatedQuad(VertexConsumer output, Quaternionf rotation, float x, float y, float z, float partialTick) {
    //?}
        float minU = sprite.getU0(), minV = sprite.getV0();
        float width = sprite.getU1() - minU, height = sprite.getV1() - minV;
        float u0 = (source.musavacca$u0() - minU) / width;
        float u1 = (source.musavacca$u1() - minU) / width;
        float v0 = (source.musavacca$v0() - minV) / height;
        float v1 = (source.musavacca$v1() - minV) / height;
        renderSize = original.getQuadSize(partialTick);
        renderLight = source.musavacca$light(partialTick);
        rendering = true;
        try {
            for (int i = 0; i < layers.length; i++) {
                TextureAtlasSprite layer = layers[i];
                if (layer == null) continue;
                renderU0 = layer.getU(u0);
                renderU1 = layer.getU(u1);
                renderV0 = layer.getV(v0);
                renderV1 = layer.getV(v1);
                drawLayer(output, rotation, x, y, z, partialTick, colors[i]);
            }
        } finally {
            rendering = false;
        }
    }

    private void drawLayer(
            //? if >=1.21.9 {
            /*QuadParticleRenderState output,
            *///?} else {
            VertexConsumer output,
            //?}
            Quaternionf rotation, float x, float y, float z, float partialTick, int rgb) {
        setColor(((rgb >>> 16) & 255) / 255.0F, ((rgb >>> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        //? if >=1.21.9 {
        /*super.extractRotatedQuad(output, rotation, x, y, z, partialTick);
        *///?} else {
        super.renderRotatedQuad(output, rotation, x, y, z, partialTick);
        //?}
    }

    @Override
    //? if >=26.1 {
    /*protected int getLightCoords(float partialTick) {
    *///?} else {
    protected int getLightColor(float partialTick) {
    //?}
        return this.rendering ? this.renderLight : this.source.musavacca$light(partialTick);
    }

    //? if >=1.21.9 {
    /*@Override
    protected Layer getLayer() {
        //? if >=26.1 {
        /^return this.sprite.atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS) ? Layer.TRANSLUCENT_TERRAIN : Layer.TRANSLUCENT;
        ^///?} else {
        return this.sprite.atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS) ? Layer.TERRAIN : Layer.TRANSLUCENT;
        //?}
    }

    @Override
    public Optional<ParticleLimit> getParticleLimit() {
        return this.original.getParticleLimit();
    }
    *///?} else {
    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        return this.original.getRenderBoundingBox(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        ParticleRenderType originalType = this.original.getRenderType();
        if (originalType == ParticleRenderType.TERRAIN_SHEET || this.sprite == null || !tint.matchesSprite(this.sprite)) return originalType;
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public Optional<ParticleGroup> getParticleGroup() {
        return this.original.getParticleGroup();
    }
    //?}

    public interface Source {
        Particle musavacca$wrap(ParticleTint tint);

        void musavacca$copyTo(TintedParticle target);

        float musavacca$u0();

        float musavacca$u1();

        float musavacca$v0();

        float musavacca$v1();

        int musavacca$light(float partialTick);
    }
}

package space.anatomyuniverse.musavacca.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import space.anatomyuniverse.musavacca.tint.SpriteTint;

import java.util.Optional;

//? if >=1.21.9 {
/*import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin implements SpriteTint.Source {
    @Unique @Nullable private SpriteTint.Variants musavacca$tints;
    @Unique @Nullable private SpriteTint.Family musavacca$family;
    //? if >=1.21.9 {
    /*@Unique private Optional<AnimationMetadataSection> musavacca$animation = Optional.empty();
    @Unique private List<MetadataSectionType.WithValue<?>> musavacca$metadata = List.of();
    //? if >=1.21.11 {
    /^@Unique private Optional<TextureMetadataSection> musavacca$texture = Optional.empty();
    ^///?}

    @Inject(method =
            //? if >=1.21.11 {
            /^"<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V",
            ^///?} else {
            "<init>(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;)V",
            //?}
            at = @At("RETURN"), require = 1)
    private void musavacca$rememberAnimation(
            //? if >=1.21.11 {
            /^Identifier id,
            ^///?} else {
            ResourceLocation id,
            //?}
            FrameSize size, NativeImage image, Optional<AnimationMetadataSection> animation,
            List<MetadataSectionType.WithValue<?>> metadata,
            //? if >=1.21.11 {
            /^Optional<TextureMetadataSection> texture,
            ^///?}
            CallbackInfo ci) {
        musavacca$animation = animation;
        musavacca$metadata = metadata;
        //? if >=1.21.11 {
        /^musavacca$texture = texture;
        ^///?}
    }
    *///?}

    @Override
    public SpriteContents musavacca$mask(
            //? if >=1.21.11 {
            /*Identifier id,
            *///?} else {
            ResourceLocation id,
            //?}
            NativeImage image) {
        SpriteContents source = (SpriteContents) (Object) this;
        return new SpriteContents(id, new FrameSize(source.width(), source.height()), image,
                //? if >=1.21.11 {
                /*musavacca$animation, musavacca$metadata, musavacca$texture
                *///?} else if >=1.21.9 {
                /*musavacca$animation, musavacca$metadata
                *///?} else {
                source.metadata()
                //?}
        );
    }

    @Override public SpriteTint.Variants musavacca$tints() { return musavacca$tints; }
    @Override public void musavacca$tints(SpriteTint.Variants variants) { musavacca$tints = variants; }
    @Override public SpriteTint.Family musavacca$family() { return musavacca$family; }
    @Override public void musavacca$family(SpriteTint.Family family) { musavacca$family = family; }

    @Override
    public Optional<AnimationMetadataSection> musavacca$animation() {
        //? if >=1.21.9 {
        /*return musavacca$animation;
        *///?} else if >=1.21.4 {
        return ((SpriteContents) (Object) this).metadata().getSection(AnimationMetadataSection.TYPE);
        //?} else {
        /*return ((SpriteContents) (Object) this).metadata().getSection(AnimationMetadataSection.SERIALIZER);
        *///?}
    }
}

package space.anatomyuniverse.musavacca.particle.tinted;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.particle.particles.GlinsterBreakParticle;

//? if <26.3 {
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
//?}

public final class PearlBlockParticles implements IClientBlockExtensions {
    @Nullable
    private static SpriteSet sprites;

    private PearlBlockParticles() {}

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerBlock(new PearlBlockParticles(), ModBlocks.IMBUED_BLOCK.get(), ModBlocks.IMBUED_STAIRS.get(),
                ModBlocks.IMBUED_SLAB.get(), ModBlocks.PEARL_PORTAL.get());
    }

    public static void setSprites(SpriteSet sprites) {
        PearlBlockParticles.sprites = sprites;
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine particles) {
        SpriteSet sprites = PearlBlockParticles.sprites;
        if (!(level instanceof ClientLevel client) || sprites == null || !state.shouldSpawnTerrainParticles()) return true;
        state.getShape(client, pos).forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            double width = Math.min(1.0, maxX - minX);
            double height = Math.min(1.0, maxY - minY);
            double depth = Math.min(1.0, maxZ - minZ);
            int countX = Math.max(2, Mth.ceil(width / 0.25));
            int countY = Math.max(2, Mth.ceil(height / 0.25));
            int countZ = Math.max(2, Mth.ceil(depth / 0.25));

            for (int x = 0; x < countX; x++) {
                for (int y = 0; y < countY; y++) {
                    for (int z = 0; z < countZ; z++) {
                        double fractionX = (x + 0.5) / countX;
                        double fractionY = (y + 0.5) / countY;
                        double fractionZ = (z + 0.5) / countZ;
                        particles.add(new GlinsterBreakParticle(client,
                                pos.getX() + minX + fractionX * width,
                                pos.getY() + minY + fractionY * height,
                                pos.getZ() + minZ + fractionZ * depth,
                                fractionX - 0.5, fractionY - 0.5, fractionZ - 0.5, sprites));
                    }
                }
            }
        });
        return true;
    }

    @Override
    //? if >=26.3 {
    /*public boolean addHitEffects(BlockState state, Level level, BlockPos pos, Direction face, ParticleEngine particles) {
    *///?} else {
    public boolean addHitEffects(BlockState state, Level level, @Nullable HitResult target, ParticleEngine particles) {
        if (!(target instanceof BlockHitResult hit)) return false;
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
    //?}
        SpriteSet sprites = PearlBlockParticles.sprites;
        if (!(level instanceof ClientLevel client) || sprites == null || !state.shouldSpawnTerrainParticles()
                || state.getRenderShape() == RenderShape.INVISIBLE) return true;
        var shape = state.getShape(client, pos);
        if (shape.isEmpty()) return true;
        AABB bounds = shape.bounds();
        RandomSource random = client.getRandom();
        double x = pos.getX() + bounds.minX + 0.1F + random.nextDouble() * (bounds.maxX - bounds.minX - 0.2F);
        double y = pos.getY() + bounds.minY + 0.1F + random.nextDouble() * (bounds.maxY - bounds.minY - 0.2F);
        double z = pos.getZ() + bounds.minZ + 0.1F + random.nextDouble() * (bounds.maxZ - bounds.minZ - 0.2F);
        switch (face) {
            case DOWN -> y = pos.getY() + bounds.minY - 0.1F;
            case UP -> y = pos.getY() + bounds.maxY + 0.1F;
            case NORTH -> z = pos.getZ() + bounds.minZ - 0.1F;
            case SOUTH -> z = pos.getZ() + bounds.maxZ + 0.1F;
            case WEST -> x = pos.getX() + bounds.minX - 0.1F;
            case EAST -> x = pos.getX() + bounds.maxX + 0.1F;
        }
        particles.add(new GlinsterBreakParticle(client, x, y, z, 0.0, 0.0, 0.0, sprites).setPower(0.2F).scale(0.6F));
        return true;
    }
}

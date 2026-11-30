package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalTrapdoorBlock;

public final class MusavaccaPortalTrapdoorHitboxes {
    private static final VoxelShape BOTTOM = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);
    private static final VoxelShape TOP = Block.box(0.0D, 14.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private MusavaccaPortalTrapdoorHitboxes() {}

    public static AABB receptorBox(BlockState state) {
        boolean top = state.getValue(MusavaccaPortalTrapdoorBlock.HALF) == Half.TOP;
        boolean open = state.getValue(MusavaccaPortalTrapdoorBlock.OPEN);
        AABB box;
        if (open) {
            box = new AABB(5.0D / 16.0D, 13.0D / 16.0D, 12.98D / 16.0D,
                    11.0D / 16.0D, 15.0D / 16.0D, 16.02D / 16.0D);
        } else {
            double minY = top ? 12.98D : -0.02D;
            box = new AABB(5.0D / 16.0D, minY / 16.0D, 1.0D / 16.0D,
                    11.0D / 16.0D, (minY + 3.04D) / 16.0D, 3.0D / 16.0D);
        }
        int rotation = switch (state.getValue(MusavaccaPortalTrapdoorBlock.FACING)) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> throw new IllegalArgumentException("Trapdoor facing must be horizontal");
        };
        if (top && open) {
            box = new AABB(box.minX, 1.0D - box.maxY, 1.0D - box.maxZ,
                    box.maxX, 1.0D - box.minY, 1.0D - box.minZ);
            rotation += 2;
        }
        return rotateY(box, rotation % 4);
    }

    public static boolean isReceptor(BlockState state, BlockPos pos, BlockHitResult hit) {
        return receptorBox(state).inflate(1.0E-7D).contains(hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
    }

    public static VoxelShape receptorShape(BlockState state) {
        return Shapes.create(receptorBox(state));
    }

    public static Vec3 receptorCenter(BlockState state) {
        return receptorBox(state).getCenter();
    }

    private static AABB rotateY(AABB box, int turns) {
        return switch (turns) {
            case 1 -> new AABB(1.0D - box.maxZ, box.minY, box.minX, 1.0D - box.minZ, box.maxY, box.maxX);
            case 2 -> new AABB(1.0D - box.maxX, box.minY, 1.0D - box.maxZ, 1.0D - box.minX, box.maxY, 1.0D - box.minZ);
            case 3 -> new AABB(box.minZ, box.minY, 1.0D - box.maxX, box.maxZ, box.maxY, 1.0D - box.minX);
            default -> box;
        };
    }

    public static boolean hasOpenPortal(BlockState state) {
        return state.hasProperty(MusavaccaPortalTrapdoorBlock.PORTAL)
                && state.getValue(MusavaccaPortalTrapdoorBlock.PORTAL)
                && state.hasProperty(MusavaccaPortalTrapdoorBlock.OPEN)
                && state.getValue(MusavaccaPortalTrapdoorBlock.OPEN);
    }

    public static VoxelShape portalPanel(BlockState state) {
        if (!hasOpenPortal(state)) return Shapes.empty();
        return state.getValue(MusavaccaPortalTrapdoorBlock.HALF) == Half.TOP ? TOP : BOTTOM;
    }
}

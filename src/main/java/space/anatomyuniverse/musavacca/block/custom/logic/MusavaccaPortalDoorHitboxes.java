package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;

public final class MusavaccaPortalDoorHitboxes {
    private static final VoxelShape NORTH = Block.box(0.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape EAST = Block.box(0.0D, 0.0D, 0.0D, 2.0D, 16.0D, 16.0D);
    private static final VoxelShape SOUTH = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 2.0D);
    private static final VoxelShape WEST = Block.box(14.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private MusavaccaPortalDoorHitboxes() {}

    public static AABB receptorBox(BlockState state) {
        boolean left = state.getValue(MusavaccaPortalDoorBlock.HINGE) == DoorHingeSide.LEFT;
        boolean open = state.getValue(MusavaccaPortalDoorBlock.OPEN);
        double minZ = left != open ? 11.0D : 1.0D;
        AABB box = new AABB(-0.02D / 16.0D, 15.0D / 16.0D, minZ / 16.0D,
                3.02D / 16.0D, 17.0D / 16.0D, (minZ + 4.0D) / 16.0D);
        int rotation = switch (state.getValue(MusavaccaPortalDoorBlock.FACING)) {
            case NORTH -> 3;
            case EAST -> 0;
            case SOUTH -> 1;
            case WEST -> 2;
            default -> throw new IllegalArgumentException("Door facing must be horizontal");
        };
        if (open) rotation += left ? 1 : -1;
        box = rotateY(box, Math.floorMod(rotation, 4));
        return state.getValue(MusavaccaPortalDoorBlock.HALF) == DoubleBlockHalf.UPPER ? box.move(0.0D, -1.0D, 0.0D) : box;
    }

    public static boolean isReceptor(BlockState state, BlockPos pos, BlockHitResult hit) {
        return receptorBox(state).inflate(1.0E-7D).contains(hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()));
    }

    public static VoxelShape receptorShape(BlockState state) {
        AABB box = receptorBox(state);
        return Shapes.create(new AABB(box.minX, Math.max(0.0D, box.minY), box.minZ,
                box.maxX, Math.min(1.0D, box.maxY), box.maxZ));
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
        return state.hasProperty(MusavaccaPortalDoorBlock.PORTAL)
                && state.getValue(MusavaccaPortalDoorBlock.PORTAL)
                && state.hasProperty(MusavaccaPortalDoorBlock.OPEN)
                && state.getValue(MusavaccaPortalDoorBlock.OPEN);
    }

    public static Direction portalFacing(BlockState state) {
        return state.getValue(MusavaccaPortalDoorBlock.FACING);
    }

    public static VoxelShape portalPanel(BlockState state) {
        if (!hasOpenPortal(state)) return Shapes.empty();
        Direction facing = portalFacing(state);
        return switch (facing) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> Shapes.empty();
        };
    }
}

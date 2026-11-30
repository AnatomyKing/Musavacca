package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalTrapdoorBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoPostBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoTableBlock;
import space.anatomyuniverse.musavacca.gui.voco.VocoCameraStartPayload;

public final class VocoReceptorLogic {
    public static final int UPDATE_FLAGS = Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE;
    public static final int MIN_YAW_DEGREES = -180;
    public static final int MAX_YAW_DEGREES = 180;
    public static final int MIN_PITCH_DEGREES = -90;
    public static final int MAX_PITCH_DEGREES = 90;

    private VocoReceptorLogic() {}

    public enum ReceptorPosition {
        NORTH_EAST(0, -135, 0),
        NORTH_WEST(1, 135, 0),
        SOUTH_EAST(2, -45, 0),
        SOUTH_WEST(3, 45, 0);

        public static final int COUNT = 4;
        private static final ReceptorPosition[] BY_ID = values();
        private final int id;
        private final int defaultYawDegrees;
        private final int defaultPitchDegrees;

        ReceptorPosition(int id, int defaultYawDegrees, int defaultPitchDegrees) {
            this.id = id;
            this.defaultYawDegrees = defaultYawDegrees;
            this.defaultPitchDegrees = defaultPitchDegrees;
        }

        public int id() {
            return this.id;
        }

        public int defaultYawDegrees() {
            return this.defaultYawDegrees;
        }

        public int defaultPitchDegrees() {
            return this.defaultPitchDegrees;
        }

        public static ReceptorPosition byId(int id) {
            return id >= 0 && id < BY_ID.length ? BY_ID[id] : NORTH_EAST;
        }
    }

    public static boolean tryOpenCameraEditor(Level level, BlockPos pos, Player player, ReceptorPosition receptor) {
        if (!player.isShiftKeyDown()) return false;
        if (!isReceptorLit(level, pos, receptor)) return true;
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            VocoCameraStartPayload.open(serverPlayer, ownerPos(level, pos), receptor);
        }
        return true;
    }

    public static boolean isReceptorLit(Level level, BlockPos pos, ReceptorPosition receptor) {
        if (level == null || pos == null || receptor == null) return false;
        BlockState state = level.getBlockState(ownerPos(level, pos));
        if (state.getBlock() instanceof MusavaccaPortalDoorBlock) {
            return receptor == ReceptorPosition.NORTH_EAST && state.getValue(MusavaccaPortalDoorBlock.LIT);
        }
        if (state.getBlock() instanceof MusavaccaPortalTrapdoorBlock) {
            return receptor == ReceptorPosition.NORTH_EAST && state.getValue(MusavaccaPortalTrapdoorBlock.LIT);
        }
        if (state.getBlock() instanceof VocoPostBlock) return state.hasProperty(VocoPostBlock.LIT) && state.getValue(VocoPostBlock.LIT);
        if (state.getBlock() instanceof VocoTableBlock) {
            BooleanProperty litProperty = VocoTableBlock.lightProperty(receptor);
            return state.hasProperty(litProperty) && state.getValue(litProperty);
        }
        return false;
    }

    public static BlockPos ownerPos(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof MusavaccaPortalDoorBlock ? MusavaccaPortalDoorBlock.lowerDoorPos(state, pos) : pos;
    }

    @Nullable
    public static ReceptorPosition singletonReceptor(BlockState state) {
        if (state.getBlock() instanceof VocoPostBlock) return VocoPostBlock.receptorPosition(state);
        return state.getBlock() instanceof MusavaccaPortalDoorBlock || state.getBlock() instanceof MusavaccaPortalTrapdoorBlock
                ? ReceptorPosition.NORTH_EAST : null;
    }

    public static Vec3 receptorCenter(Level level, BlockPos pos, ReceptorPosition receptor) {
        BlockPos owner = ownerPos(level, pos);
        BlockState state = level.getBlockState(owner);
        Vec3 offset;
        if (state.getBlock() instanceof MusavaccaPortalDoorBlock) {
            offset = MusavaccaPortalDoorHitboxes.receptorCenter(state);
        } else if (state.getBlock() instanceof MusavaccaPortalTrapdoorBlock) {
            offset = MusavaccaPortalTrapdoorHitboxes.receptorCenter(state);
        } else if (state.getBlock() instanceof VocoTableBlock) {
            offset = new Vec3(VocoDustRoute.dx(receptor) > 0 ? 0.8125D : 0.1875D, 0.875D,
                    VocoDustRoute.dz(receptor) > 0 ? 0.8125D : 0.1875D);
        } else {
            offset = new Vec3(0.5D, 0.875D, 0.5D);
        }
        return offset.add(owner.getX(), owner.getY(), owner.getZ());
    }

    public static VocoTeleportLogic.Facing receptorFacing(Level level, BlockPos pos, ReceptorPosition receptor) {
        BlockState state = level.getBlockState(ownerPos(level, pos));
        Direction direction;
        if (state.getBlock() instanceof MusavaccaPortalDoorBlock) {
            direction = state.getValue(MusavaccaPortalDoorBlock.FACING);
            if (state.getValue(MusavaccaPortalDoorBlock.OPEN)) {
                direction = state.getValue(MusavaccaPortalDoorBlock.HINGE) == DoorHingeSide.LEFT
                        ? direction.getClockWise() : direction.getCounterClockWise();
            }
        } else if (state.getBlock() instanceof MusavaccaPortalTrapdoorBlock) {
            direction = state.getValue(MusavaccaPortalTrapdoorBlock.FACING);
        } else {
            ReceptorPosition actual = singletonReceptor(state);
            if (actual == null) actual = receptor;
            return new VocoTeleportLogic.Facing(actual.defaultYawDegrees(), actual.defaultPitchDegrees());
        }
        int yaw = switch (direction) {
            case NORTH -> 180;
            case EAST -> -90;
            case SOUTH -> 0;
            case WEST -> 90;
            default -> 0;
        };
        return new VocoTeleportLogic.Facing(yaw, 0);
    }

    public static boolean isCompletelyEmptyHanded(Player player) {
        return player != null && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
    }

    public static PearlSlotIgnition.Slot pearlSlot(
            BooleanProperty litProperty, @Nullable BooleanProperty portalProperty, ReceptorPosition receptor) {
        return PearlSlotIgnition.Slot.of(litProperty, portalProperty, pearlPopOffset(receptor), pearlPopMotion(receptor));
    }

    private static Vec3 pearlPopOffset(ReceptorPosition receptor) {
        return switch (receptor) {
            case NORTH_EAST -> new Vec3(0.8125D, 1.05D, 0.1875D);
            case NORTH_WEST -> new Vec3(0.1875D, 1.05D, 0.1875D);
            case SOUTH_EAST -> new Vec3(0.8125D, 1.05D, 0.8125D);
            case SOUTH_WEST -> new Vec3(0.1875D, 1.05D, 0.8125D);
        };
    }

    private static Vec3 pearlPopMotion(ReceptorPosition receptor) {
        return switch (receptor) {
            case NORTH_EAST -> new Vec3(0.08D, 0.18D, -0.08D);
            case NORTH_WEST -> new Vec3(-0.08D, 0.18D, -0.08D);
            case SOUTH_EAST -> new Vec3(0.08D, 0.18D, 0.08D);
            case SOUTH_WEST -> new Vec3(-0.08D, 0.18D, 0.08D);
        };
    }

    public static void playUiClick(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.35F, 1.25F);
    }

    public static void damageItem(ItemStack stack, Player player, InteractionHand hand) {
        if (player.getAbilities().instabuild) return;
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }

    public static int clampYaw(int yawDegrees) {
        return clamp(yawDegrees, MIN_YAW_DEGREES, MAX_YAW_DEGREES);
    }

    public static int clampPitch(int pitchDegrees) {
        return clamp(pitchDegrees, MIN_PITCH_DEGREES, MAX_PITCH_DEGREES);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

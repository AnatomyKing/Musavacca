package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalDoorBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.MusavaccaPortalTrapdoorBlockEntity;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}
//? if <1.21.5 {
/*import net.minecraft.nbt.Tag;
*///?}

public final class VocoReceptorTarget {
    private boolean enabled;
    private Vec3 target = Vec3.ZERO;
    private String dimension = "";
    private int yaw;
    private int pitch;

    @Nullable
    public static VocoReceptorTarget of(BlockEntity owner) {
        if (owner instanceof MusavaccaPortalDoorBlockEntity door) return door.getReceptorTarget();
        if (owner instanceof MusavaccaPortalTrapdoorBlockEntity trapdoor) return trapdoor.getReceptorTarget();
        return null;
    }

    public void set(BlockEntity owner, Vec3 target, int yaw, int pitch) {
        if (owner == null || !finite(target)) return;
        this.enabled = true;
        this.target = target;
        this.dimension = dimension(owner.getLevel());
        this.yaw = VocoReceptorLogic.clampYaw(yaw);
        this.pitch = VocoReceptorLogic.clampPitch(pitch);
        sync(owner);
    }

    public void reset(BlockEntity owner) {
        this.enabled = false;
        this.target = Vec3.ZERO;
        this.dimension = "";
        this.yaw = 0;
        this.pitch = 0;
        sync(owner);
    }

    public VocoTeleportLogic.EndpointTarget resolve(Level level, VocoTeleportLogic.EndpointTarget fallback) {
        return this.enabled
                ? new VocoTeleportLogic.EndpointTarget(this.target, new VocoTeleportLogic.Facing(this.yaw, this.pitch),
                        this.dimension.isEmpty() ? dimension(level) : this.dimension)
                : fallback;
    }

    //? if >=1.21.6 {
    public void load(ValueInput input) {
    //?} else {
    /*public void load(CompoundTag input) {
    *///?}
        //? if >=1.21.5 {
        this.enabled = input.getBooleanOr("custom_target", false);
        this.target = new Vec3(input.getDoubleOr("target_x", Double.NaN), input.getDoubleOr("target_y", Double.NaN),
                input.getDoubleOr("target_z", Double.NaN));
        this.dimension = input.getStringOr("custom_target_dimension", "");
        this.yaw = VocoReceptorLogic.clampYaw(input.getIntOr("yaw_degrees", 0));
        this.pitch = VocoReceptorLogic.clampPitch(input.getIntOr("pitch_degrees", 0));
        //?} else {
        /*this.enabled = input.contains("custom_target", Tag.TAG_ANY_NUMERIC) && input.getBoolean("custom_target");
        this.target = new Vec3(
                input.contains("target_x", Tag.TAG_ANY_NUMERIC) ? input.getDouble("target_x") : Double.NaN,
                input.contains("target_y", Tag.TAG_ANY_NUMERIC) ? input.getDouble("target_y") : Double.NaN,
                input.contains("target_z", Tag.TAG_ANY_NUMERIC) ? input.getDouble("target_z") : Double.NaN);
        this.dimension = input.contains("custom_target_dimension", Tag.TAG_STRING) ? input.getString("custom_target_dimension") : "";
        this.yaw = VocoReceptorLogic.clampYaw(input.contains("yaw_degrees", Tag.TAG_ANY_NUMERIC) ? input.getInt("yaw_degrees") : 0);
        this.pitch = VocoReceptorLogic.clampPitch(input.contains("pitch_degrees", Tag.TAG_ANY_NUMERIC) ? input.getInt("pitch_degrees") : 0);
        *///?}
        this.enabled &= finite(this.target);
    }

    //? if >=1.21.6 {
    public void save(ValueOutput output) {
    //?} else {
    /*public void save(CompoundTag output) {
    *///?}
        output.putBoolean("custom_target", this.enabled);
        if (!this.enabled) return;
        output.putDouble("target_x", this.target.x);
        output.putDouble("target_y", this.target.y);
        output.putDouble("target_z", this.target.z);
        output.putString("custom_target_dimension", this.dimension);
        output.putInt("yaw_degrees", this.yaw);
        output.putInt("pitch_degrees", this.pitch);
    }

    private static boolean finite(Vec3 target) {
        return target != null && Double.isFinite(target.x) && Double.isFinite(target.y) && Double.isFinite(target.z);
    }

    private static String dimension(Level level) {
        if (level == null) return "";
        //? if >=1.21.11 {
        /*return level.dimension().identifier().toString();
        *///?} else {
        return level.dimension().location().toString();
        //?}
    }

    private static void sync(BlockEntity owner) {
        if (owner == null) return;
        owner.setChanged();
        Level level = owner.getLevel();
        if (level == null) return;
        BlockState state = owner.getBlockState();
        level.sendBlockUpdated(owner.getBlockPos(), state, state, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
    }
}

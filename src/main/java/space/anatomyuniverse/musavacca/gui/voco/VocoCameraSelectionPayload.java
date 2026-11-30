package space.anatomyuniverse.musavacca.gui.voco;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.block.custom.VocoPostBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoTableBlock;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorTarget;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoPostBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public record VocoCameraSelectionPayload(BlockPos pos, int receptorId, float yawDegrees, float pitchDegrees, boolean resetToDefault)
        implements CustomPacketPayload {
    //? if >=1.21.11 {
    /*public static final Type<VocoCameraSelectionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_camera_selection"));
    *///?} else {
    public static final Type<VocoCameraSelectionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "voco_camera_selection"));
    //?}
    public static final StreamCodec<FriendlyByteBuf, VocoCameraSelectionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    VocoCameraSelectionPayload::pos,
                    ByteBufCodecs.VAR_INT,
                    VocoCameraSelectionPayload::receptorId,
                    ByteBufCodecs.FLOAT,
                    VocoCameraSelectionPayload::yawDegrees,
                    ByteBufCodecs.FLOAT,
                    VocoCameraSelectionPayload::pitchDegrees,
                    ByteBufCodecs.BOOL,
                    VocoCameraSelectionPayload::resetToDefault,
                    VocoCameraSelectionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VocoCameraSelectionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (!Float.isFinite(payload.yawDegrees()) || !Float.isFinite(payload.pitchDegrees())) return;
        BlockPos pos = payload.pos();
        if (!player.level().hasChunkAt(pos)) return;
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 100.0D) return;
        if (payload.receptorId() < 0 || payload.receptorId() >= ReceptorPosition.COUNT) return;
        VocoCameraServerSessions.Session session = VocoCameraServerSessions.consume(player, pos, payload.receptorId());
        if (session == null) return;
        BlockState state = player.level().getBlockState(pos);
        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        ReceptorPosition receptor = ReceptorPosition.byId(payload.receptorId());
        int yaw = VocoReceptorLogic.clampYaw(Math.round(Mth.wrapDegrees(payload.yawDegrees())));
        int pitch = VocoReceptorLogic.clampPitch(Math.round(payload.pitchDegrees()));
        VocoReceptorTarget target = VocoReceptorTarget.of(blockEntity);
        if (target != null) {
            if (receptor != ReceptorPosition.NORTH_EAST || !VocoReceptorLogic.isReceptorLit(player.level(), pos, receptor)) return;
            if (payload.resetToDefault()) target.reset(blockEntity);
            else target.set(blockEntity, session.capturedTarget(), yaw, pitch);
        } else if (state.getBlock() instanceof VocoPostBlock) {
            if (!(blockEntity instanceof VocoPostBlockEntity postBe)) return;
            receptor = VocoPostBlock.receptorPosition(state);
            if (receptor.id() != session.receptorId()) return;
            if (!VocoReceptorLogic.isReceptorLit(player.level(), pos, receptor)) return;
            if (payload.resetToDefault()) postBe.resetCustomTarget();
            else postBe.setCustomTarget(session.capturedTarget(), yaw, pitch);
        } else {
            if (!(state.getBlock() instanceof VocoTableBlock) || !(blockEntity instanceof VocoTableBlockEntity tableBe)) return;
            if (!VocoReceptorLogic.isReceptorLit(player.level(), pos, receptor)) return;
            if (payload.resetToDefault()) tableBe.resetCustomTarget(receptor);
            else tableBe.setCustomTarget(receptor, session.capturedTarget(), yaw, pitch);
        }
        VocoReceptorLogic.playUiClick(player.level(), pos);
    }
}

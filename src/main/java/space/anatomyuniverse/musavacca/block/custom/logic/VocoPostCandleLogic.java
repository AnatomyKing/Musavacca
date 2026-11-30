package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import space.anatomyuniverse.musavacca.block.custom.PearlFlameBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoPostBlock;
import space.anatomyuniverse.musavacca.block.entity.custom.PearlCopycatBlockEntity;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoPostBlockEntity;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoTeleportLogic.SyncResult;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

public final class VocoPostCandleLogic {
    private VocoPostCandleLogic() {}

    public static BlockState updateShape(BlockState state, LevelReader levelReader, BlockPos pos, Direction direction) {
        if (direction == Direction.UP && levelReader instanceof Level level && !level.isClientSide())
            return updatePortalStateFromTop(level, pos, state);
        return state;
    }

    public static void refreshPostBelowCandle(Level level, BlockPos candlePos) {
        if (level != null && !level.isClientSide()) {
            refreshPortalAt(level, candlePos.below());
        }
    }

    public static void refreshPortalAt(Level level, BlockPos postPos) {
        if (level == null || level.isClientSide()) return;
        BlockState state = level.getBlockState(postPos);
        if (!(state.getBlock() instanceof VocoPostBlock)) return;
        BlockState updated = updatePortalStateFromTop(level, postPos, state);
        if (updated != state) {
            level.setBlock(postPos, updated, VocoReceptorLogic.UPDATE_FLAGS);
        }
    }

    public static BlockState updatePortalStateFromTop(Level level, BlockPos postPos, BlockState postState) {
        if (!(level.getBlockEntity(postPos) instanceof VocoPostBlockEntity post))
            return applyPortalState(level, postPos, postState, false);
        int hex = candleHex(level, postPos, postState);
        if (hex == MusavaccaTints.NO_TINT) {
            post.clearHexColor();
            return applyPortalState(level, postPos, postState, false);
        }
        post.setHexColor(hex);
        SyncResult result = level instanceof ServerLevel server
                ? VocoTeleportLogic.syncEndpointDetailed(server, postPos, VocoPostBlock.receptorPosition(postState), true, hex)
                : SyncResult.ACTIVE;
        if (result == SyncResult.INACTIVE) post.clearHexColor();
        return applyPortalState(level, postPos, postState, result == SyncResult.ACTIVE);
    }

    private static BlockState applyPortalState(Level level, BlockPos pos, BlockState state, boolean portal) {
        if (!state.hasProperty(VocoPostBlock.PORTAL)) return state;
        boolean wasPortal = state.getValue(VocoPostBlock.PORTAL);
        PearlSlotIgnition.playPortalStateChangeSound(level, pos, wasPortal, portal);
        return state.setValue(VocoPostBlock.PORTAL, portal);
    }

    private static int candleHex(Level level, BlockPos postPos, BlockState postState) {
        if (!postState.hasProperty(VocoPostBlock.LIT) || !postState.getValue(VocoPostBlock.LIT)) {
            return MusavaccaTints.NO_TINT;
        }
        BlockPos candlePos = postPos.above();
        BlockState candleState = level.getBlockState(candlePos);
        if (!(candleState.getBlock() instanceof PearlFlameBlock)
                || !PearlFlameBlock.isLit(candleState)
                || !(level.getBlockEntity(candlePos) instanceof PearlCopycatBlockEntity pearlCandleBe)
                || !pearlCandleBe.hasHexColor()) {
            return MusavaccaTints.NO_TINT;
        }
        return pearlCandleBe.getHexColor();
    }
}

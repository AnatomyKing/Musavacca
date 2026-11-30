package space.anatomyuniverse.musavacca.block.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntities;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints.HexSource;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import space.anatomyuniverse.musavacca.tint.BlockTintData;
//? if >=1.21.5 {
import net.neoforged.neoforge.model.data.ModelData;
//?} else {
/*import net.neoforged.neoforge.client.model.data.ModelData;
*///?}
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueOutput;
//?}

public class HardHexBlockEntity extends BlockEntity implements HexSource {
    public HardHexBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HARD_HEX_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public ModelData getModelData() {
        return new BlockTintData(null, this.getHexColor()).modelData();
    }

    @Override
    public int getHexColor() {
        return MusavaccaTints.DEFAULT_TINT;
    }

    @Override
    //? if >=1.21.6 {
    protected void saveAdditional(ValueOutput output) {
    //?} else {
    /*protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
    *///?}
        //? if >=1.21.6 {
        super.saveAdditional(output);
        //?} else {
        /*super.saveAdditional(output, registries);
        *///?}
        output.putInt(MusavaccaTints.HEX_COLOR_KEY, MusavaccaTints.DEFAULT_TINT);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.DEFAULT_TINT);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        return this.saveWithoutMetadata(provider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

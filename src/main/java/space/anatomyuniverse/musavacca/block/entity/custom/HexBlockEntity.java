package space.anatomyuniverse.musavacca.block.entity.custom;

//? if <1.21.5 {
/*import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
//? if >=1.21.5 {
import net.minecraft.core.component.DataComponentGetter;
//?}
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

public class HexBlockEntity extends BlockEntity implements HexSource {
    private int hexColor = MusavaccaTints.NO_TINT;

    public HexBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.HEX_BLOCK_ENTITY.get(), pos, state);
    }

    protected HexBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ModelData getModelData() {
        return new BlockTintData(null, this.getHexColor()).modelData();
    }

    @Override
    public int getHexColor() {
        return this.hexColor;
    }

    public void setHexColor(int hexColor) {
        int resolved = MusavaccaTints.resolve(hexColor);
        if (this.hexColor == resolved) return;
        this.hexColor = resolved;
        this.setChanged();
        this.syncToClientAndRerender();
    }

    public void clearHexColor() {
        this.setHexColor(MusavaccaTints.NO_TINT);
    }

    public void ensureRandomHexColor() {
        if (!this.hasHexColor()) {
            this.setHexColor(MusavaccaTints.RANDOM_TINT);
        }
    }

    private void syncToClientAndRerender() {
        Level level = this.getLevel();
        if (level == null) return;
        this.requestModelDataUpdate();
        BlockPos pos = this.getBlockPos();
        BlockState state = this.getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
    }

    private void rerenderClientNow() {
        Level level = this.getLevel();
        if (level != null && level.isClientSide()) this.syncToClientAndRerender();
    }

    @Override
    //? if >=1.21.6 {
    protected void loadAdditional(ValueInput input) {
    //?} else {
    /*protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
    *///?}
        //? if >=1.21.6 {
        super.loadAdditional(input);
        //?} else {
        /*super.loadAdditional(input, registries);
        *///?}
        //? if >=1.21.5 {
        this.hexColor = MusavaccaTints.stored(input.getIntOr(MusavaccaTints.HEX_COLOR_KEY, MusavaccaTints.NO_TINT));
        //?} else {
        /*this.hexColor =
                MusavaccaTints.stored(
                        (input.contains(MusavaccaTints.HEX_COLOR_KEY, Tag.TAG_ANY_NUMERIC)
                                ? input.getInt(MusavaccaTints.HEX_COLOR_KEY)
                                : MusavaccaTints.NO_TINT));
        *///?}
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
        if (this.hasHexColor() || this.getType() == ModBlockEntities.HEX_BLOCK_ENTITY.get()) {
            output.putInt(MusavaccaTints.HEX_COLOR_KEY, this.hexColor);
        }
    }

    @Override
    //? if >=1.21.5 {
    protected void applyImplicitComponents(DataComponentGetter input) {
    //?} else {
    /*protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
    *///?}
        super.applyImplicitComponents(input);
        Integer savedHex = input.get(ModDataComponents.HEX_COLOR.get());
        if (savedHex != null) {
            this.hexColor = MusavaccaTints.stored(savedHex);
            this.requestModelDataUpdate();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.hasHexColor() || this.getType() == ModBlockEntities.HEX_BLOCK_ENTITY.get()) {
            components.set(ModDataComponents.HEX_COLOR.get(), this.hexColor);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        return this.saveWithoutMetadata(provider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    //? if >=1.21.6 {
    public void handleUpdateTag(ValueInput input) {
    //?} else {
    /*public void handleUpdateTag(CompoundTag input, HolderLookup.Provider registries) {
    *///?}
        //? if >=1.21.6 {
        super.handleUpdateTag(input);
        //?} else {
        /*super.handleUpdateTag(input, registries);
        *///?}
        this.rerenderClientNow();
    }

    @Override
    //? if >=1.21.6 {
    public void onDataPacket(Connection connection, ValueInput input) {
    //?} else {
    /*public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
    *///?}
        //? if >=1.21.6 {
        super.onDataPacket(connection, input);
        //?} else {
        /*super.onDataPacket(connection, packet, registries);
        *///?}
        this.rerenderClientNow();
    }
}

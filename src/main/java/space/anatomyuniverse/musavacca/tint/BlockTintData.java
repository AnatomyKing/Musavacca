package space.anatomyuniverse.musavacca.tint;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
//? if >=1.21.5 {
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
//?} else {
/*import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
*///?}

import java.util.List;

public record BlockTintData(@Nullable BlockState material, int hex, List<Integer> corners, List<Candle> candles) {
    public static final ModelProperty<BlockTintData> PROPERTY = new ModelProperty<>();
    public static final BlockTintData EMPTY = new BlockTintData(null, MusavaccaTints.NO_TINT);

    public BlockTintData {
        corners = List.copyOf(corners);
        candles = List.copyOf(candles);
    }

    public BlockTintData(@Nullable BlockState material, int hex) {
        this(material, hex, List.of(), List.of());
    }

    public ModelData modelData() {
        return ModelData.builder().with(PROPERTY, this).build();
    }

    public record Candle(BlockState state, int hex, Vec3 offset) {}
}

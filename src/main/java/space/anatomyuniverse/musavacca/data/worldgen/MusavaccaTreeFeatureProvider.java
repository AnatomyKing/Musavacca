package space.anatomyuniverse.musavacca.data.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.GsonHelper;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.worldgen.ModFeatures;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
//? if <1.21.5 {
/*import net.minecraft.nbt.Tag;
*///?}

public final class MusavaccaTreeFeatureProvider implements DataProvider {
    private static final String INPUT_FILE_NAME = "musavaccatree.nbt";
    private static final Path SHARED_TEMPLATE_PATH =
            Path.of("src", "main", "resources", "data", MusaCore.MOD_ID, "structure", INPUT_FILE_NAME);
    private static final Path SHARED_TEMPLATE_PATH_PLURAL =
            Path.of("src", "main", "resources", "data", MusaCore.MOD_ID, "structures", INPUT_FILE_NAME);
    private static final Path VERSION_TEMPLATE_PATH =
            Path.of("versions", MusaCore.MINECRAFT, "src", "main", "resources", "data", MusaCore.MOD_ID, "structure", INPUT_FILE_NAME);
    private static final Path VERSION_TEMPLATE_PATH_PLURAL =
            Path.of("versions", MusaCore.MINECRAFT, "src", "main", "resources", "data", MusaCore.MOD_ID, "structures", INPUT_FILE_NAME);
    private final PackOutput.PathProvider configuredFeaturePathProvider;

    public MusavaccaTreeFeatureProvider(PackOutput output) {
        //? if >=26.3 {
        /*this.configuredFeaturePathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "worldgen/feature");
        *///?} else {
        this.configuredFeaturePathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "worldgen/configured_feature");
        //?}
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        try {
            Path inputPath = findInputNbt();
            MusaCore.LOGGER.info("Using Musavacca tree template NBT: {}", toFriendlyProjectPath(inputPath));
            JsonObject configuredFeature = createConfiguredFeatureJson(inputPath);
            //? if >=1.21.11 {
            /*Path outputPath = this.configuredFeaturePathProvider.json(ModFeatures.MUSAVACCA_TREE.identifier());
            *///?} else {
            Path outputPath = this.configuredFeaturePathProvider.json(ModFeatures.MUSAVACCA_TREE.location());
            //?}
            return DataProvider.saveStable(output, configuredFeature, outputPath);
        } catch (Exception exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    @Override
    public String getName() {
        return "Musavacca Tree Configured Feature From NBT";
    }

    private static Path findInputNbt() throws IOException {
        List<Path> checkedPaths = new ArrayList<>();
        Path start = Path.of("").toAbsolutePath().normalize();
        for (Path base = start; base != null; base = base.getParent()) {
            addCandidate(checkedPaths, base.resolve(SHARED_TEMPLATE_PATH));
            addCandidate(checkedPaths, base.resolve(SHARED_TEMPLATE_PATH_PLURAL));
            addCandidate(checkedPaths, base.resolve(VERSION_TEMPLATE_PATH));
            addCandidate(checkedPaths, base.resolve(VERSION_TEMPLATE_PATH_PLURAL));
        }
        for (Path candidate : checkedPaths) {
            if (Files.isRegularFile(candidate)) return candidate;
        }
        StringBuilder message = new StringBuilder();
        message.append("Could not find ").append(INPUT_FILE_NAME).append(".\n\n");
        message.append("Expected project-relative path:\n");
        message.append("  ").append(SHARED_TEMPLATE_PATH).append("\n\n");
        message.append("Datagen working directory was:\n");
        message.append("  ").append(start).append("\n\n");
        message.append("Checked project-relative candidates:\n");
        for (Path checkedPath : checkedPaths) {
            message.append("  - ").append(toFriendlyProjectPath(checkedPath)).append("\n");
        }
        throw new IOException(message.toString());
    }

    private static void addCandidate(List<Path> checkedPaths, Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        if (!checkedPaths.contains(normalized)) {
            checkedPaths.add(normalized);
        }
    }

    private static String toFriendlyProjectPath(Path path) {
        Path normalizedPath = path.toAbsolutePath().normalize();
        Path start = Path.of("").toAbsolutePath().normalize();
        for (Path base = start; base != null; base = base.getParent()) {
            Path normalizedBase = base.toAbsolutePath().normalize();
            if (normalizedPath.startsWith(normalizedBase)) {
                try {
                    return normalizedBase.relativize(normalizedPath).toString();
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return normalizedPath.toString();
    }

    private static JsonObject createConfiguredFeatureJson(Path inputPath) throws IOException {
        CompoundTag root = NbtIo.readCompressed(inputPath, NbtAccounter.unlimitedHeap());
        ListTag size = getRequiredList(root, "size");
        ListTag palette = getRequiredList(root, "palette");
        ListTag blocks = getRequiredList(root, "blocks");
        if (size.size() != 3) throw new IOException("Invalid structure NBT: expected 'size' list with 3 ints.");
        int sizeX = getRequiredInt(size, 0, "size[0]");
        int sizeZ = getRequiredInt(size, 2, "size[2]");
        int anchorX = sizeX / 2;
        int anchorZ = sizeZ / 2;
        JsonObject configuredFeature = new JsonObject();
        configuredFeature.addProperty("type", MusaCore.MOD_ID + ":musavacca_template_tree");
        List<JsonObject> states = new ArrayList<>(palette.size());
        for (int i = 0; i < palette.size(); i++) {
            states.add(blockStateToJson(NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, palette.get(i))));
        }
        List<JsonObject> outputBlockList = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag blockTag = getRequiredCompound(blocks, i, "blocks[" + i + "]");
            ListTag pos = getRequiredList(blockTag, "pos");
            if (pos.size() != 3) throw new IOException("Invalid structure NBT: expected 'pos' list with 3 ints at blocks[" + i + "].");
            int stateIndex = getRequiredInt(blockTag, "state", "blocks[" + i + "].state");
            if (stateIndex < 0 || stateIndex >= palette.size()) {
                throw new IOException(
                        "Invalid structure NBT: state index "
                                + stateIndex
                                + " is outside palette size "
                                + palette.size()
                                + " at blocks["
                                + i
                                + "].");
            }
            JsonObject state = states.get(stateIndex);
            if ("minecraft:air".equals(state.get("Name").getAsString())) continue;
            int x = getRequiredInt(pos, 0, "blocks[" + i + "].pos[0]") - anchorX;
            int y = getRequiredInt(pos, 1, "blocks[" + i + "].pos[1]");
            int z = getRequiredInt(pos, 2, "blocks[" + i + "].pos[2]") - anchorZ;
            JsonObject outputBlock = new JsonObject();
            JsonArray offset = new JsonArray();
            offset.add(x);
            offset.add(y);
            offset.add(z);
            outputBlock.add("offset", offset);
            outputBlock.add("state", state);
            outputBlockList.add(outputBlock);
        }
        outputBlockList.sort(Comparator
                .comparingInt((JsonObject block) -> block.getAsJsonArray("offset").get(1).getAsInt())
                .thenComparingInt(block -> block.getAsJsonArray("offset").get(0).getAsInt())
                .thenComparingInt(block -> block.getAsJsonArray("offset").get(2).getAsInt()));
        JsonArray outputBlocks = new JsonArray();
        for (JsonObject outputBlock : outputBlockList) {
            outputBlocks.add(outputBlock);
        }
        JsonObject config = new JsonObject();
        config.add("blocks", outputBlocks);
        configuredFeature.add("config", config);
        return configuredFeature;
    }

    private static JsonObject blockStateToJson(JsonElement entry) {
        if (entry.isJsonObject() && entry.getAsJsonObject().size() == 1 && entry.getAsJsonObject().has("")) {
            entry = entry.getAsJsonObject().get("");
        }
        JsonObject state = new JsonObject();
        if (!entry.isJsonObject()) {
            state.addProperty("Name", GsonHelper.convertToString(entry, "block ID"));
            return state;
        }
        JsonObject fields = entry.getAsJsonObject();
        state.addProperty("Name", GsonHelper.getAsString(fields, fields.has("id") ? "id" : "Name"));
        String key = fields.has("properties") ? "properties" : "Properties";
        if (fields.has(key)) {
            JsonObject properties = new JsonObject();
            GsonHelper.getAsJsonObject(fields, key).entrySet().forEach(property ->
                    properties.addProperty(property.getKey(), GsonHelper.convertToString(property.getValue(), property.getKey())));
            state.add("Properties", properties);
        }
        return state;
    }

    private static ListTag getRequiredList(CompoundTag tag, String key) throws IOException {
        //? if >=1.21.5 {
        return tag.getList(key).orElseThrow(() -> new IOException("Invalid structure NBT: missing list tag '" + key + "'."));
        //?} else {
        /*if (!tag.contains(key, Tag.TAG_LIST)) throw new IOException("Invalid structure NBT: missing list tag '" + key + "'.");
        return (ListTag) tag.get(key);
        *///?}
    }

    private static int getRequiredInt(ListTag list, int index, String path) throws IOException {
        //? if >=1.21.5 {
        return list.getInt(index).orElseThrow(() -> new IOException("Invalid structure NBT: missing int at " + path + "."));
        //?} else {
        /*if (index < 0 || index >= list.size() || list.get(index).getId() != Tag.TAG_INT) {
            throw new IOException("Invalid structure NBT: missing int at " + path + ".");
        }
        return list.getInt(index);
        *///?}
    }

    private static int getRequiredInt(CompoundTag tag, String key, String path) throws IOException {
        //? if >=1.21.5 {
        return tag.getInt(key).orElseThrow(() -> new IOException("Invalid structure NBT: missing int tag at " + path + "."));
        //?} else {
        /*if (!tag.contains(key, Tag.TAG_INT)) throw new IOException("Invalid structure NBT: missing int tag at " + path + ".");
        return tag.getInt(key);
        *///?}
    }

    private static CompoundTag getRequiredCompound(ListTag list, int index, String path) throws IOException {
        //? if >=1.21.5 {
        return list.getCompound(index).orElseThrow(() -> new IOException("Invalid structure NBT: missing compound tag at " + path + "."));
        //?} else {
        /*if (index < 0 || index >= list.size() || list.get(index).getId() != Tag.TAG_COMPOUND) {
            throw new IOException("Invalid structure NBT: missing compound tag at " + path + ".");
        }
        return list.getCompound(index);
        *///?}
    }
}

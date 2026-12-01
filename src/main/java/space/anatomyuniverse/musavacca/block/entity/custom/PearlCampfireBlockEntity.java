package space.anatomyuniverse.musavacca.block.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.PearlFlameBlock;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlFlameConversion;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlFlameParticles;
import space.anatomyuniverse.musavacca.block.entity.ModBlockEntities;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.Arrays;

//? if >=1.21.2 {
import net.minecraft.world.item.crafting.RecipePropertySet;
//?}
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
//?}

public final class PearlCampfireBlockEntity extends PearlCopycatBlockEntity {
    private static final int FLOWER_COOKING_TIME = 600;

    private final int[] cookingProgress = new int[4];
    private final int[] cookingTime = new int[4];
    private final RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> campfireRecipes =
            RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);
    private CampfireBlockEntity campfire;

    public PearlCampfireBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEARL_CAMPFIRE_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public BlockState originalState() {
        BlockState state = super.originalState();
        if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) && getLevel() != null)
            state = PearlFlameConversion.withFlag(state, "signal_fire", getLevel().getBlockState(getBlockPos().below()).is(Blocks.HAY_BLOCK));
        return state;
    }

    @Override
    public CampfireBlockEntity originalBlockEntity() {
        BlockState state = campfireState();
        if (campfire == null) campfire = new CampfireBlockEntity(getBlockPos(), state);
        else if (campfire.getBlockState() != state) campfire.setBlockState(state);
        Level level = getLevel();
        if (level != null && campfire.getLevel() != level) campfire.setLevel(level);
        return campfire;
    }

    private BlockState campfireState() {
        BlockState original = originalState();
        Direction facing = original.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? original.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        return Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.FACING, facing)
                .setValue(CampfireBlock.LIT, PearlFlameConversion.value(original, "lit"))
                .setValue(CampfireBlock.WATERLOGGED, PearlFlameConversion.value(original, "waterlogged"))
                .setValue(CampfireBlock.SIGNAL_FIRE, PearlFlameConversion.value(original, "signal_fire"));
    }

    public static void particleTick(Level level, BlockPos pos, BlockState state, PearlCampfireBlockEntity fire) {
        if (!fire.hasHexColor() || !PearlFlameBlock.isLit(state)) return;
        CampfireBlockEntity campfire = fire.originalBlockEntity();
        PearlFlameParticles.run(level, fire.originalState(), fire.getHexColor(),
                () -> CampfireBlockEntity.particleTick(level, pos, campfire.getBlockState(), campfire));
    }

    public static void cookTick(Level level, BlockPos pos, BlockState state, PearlCampfireBlockEntity fire) {
        if (!(level instanceof ServerLevel server) || !PearlFlameBlock.isLit(state) || fire.campfire == null) return;
        var items = fire.originalBlockEntity().getItems();
        boolean changed = false;
        boolean finished = false;
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;
            boolean flower = stack.is(ModBlocks.HEX_BLOCK.get().asItem());
            if (flower && !fire.hasHexColor()) continue;
            changed = true;
            if (++fire.cookingProgress[slot] < fire.cookingTime[slot]) continue;

            ItemStack result;
            if (flower) {
                result = stack.copyWithCount(1);
                result.set(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.stored(fire.getHexColor()));
            } else {
                var input = new SingleRecipeInput(stack);
                result = fire.campfireRecipes.getRecipeFor(input, server)
                        //? if >=26.1 {
                        /*.map(recipe -> recipe.value().assemble(input))
                        *///?} else {
                        .map(recipe -> recipe.value().assemble(input, server.registryAccess()))
                        //?}
                        .orElse(stack);
            }
            if (!result.isItemEnabled(server.enabledFeatures())) continue;
            items.set(slot, ItemStack.EMPTY);
            fire.cookingProgress[slot] = 0;
            fire.cookingTime[slot] = 0;
            Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), result);
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
            finished = true;
        }
        if (changed) fire.setChanged();
        if (finished) fire.markChangedAndSync();
    }

    public InteractionResult placeCampfireFood(Player player, ItemStack stack) {
        Level level = getLevel();
        if (level == null || stack.isEmpty() || !PearlFlameBlock.isLit(getBlockState())) return InteractionResult.PASS;
        CampfireBlockEntity campfire = originalBlockEntity();
        var items = campfire.getItems();
        int slot = 0;
        while (slot < items.size() && !items.get(slot).isEmpty()) slot++;
        if (slot == items.size()) return InteractionResult.PASS;
        boolean flower = stack.is(ModBlocks.HEX_BLOCK.get().asItem());
        if (flower && !hasHexColor()) return InteractionResult.PASS;
        if (level.isClientSide()) {
            //? if >=1.21.2 {
            boolean cookable = flower || level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack);
            //?} else {
            /*boolean cookable = flower || campfire.getCookableRecipe(stack).isPresent();
            *///?}
            return cookable ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;
        int duration = FLOWER_COOKING_TIME;
        if (!flower) {
            var recipe = campfireRecipes.getRecipeFor(new SingleRecipeInput(stack), server);
            if (recipe.isEmpty()) return InteractionResult.PASS;
            //? if >=1.21.2 {
            duration = recipe.get().value().cookingTime();
            //?} else {
            /*duration = recipe.get().value().getCookingTime();
            *///?}
        }
        items.set(slot, stack.consumeAndReturn(1, player));
        cookingProgress[slot] = 0;
        cookingTime[slot] = duration;
        server.gameEvent(GameEvent.BLOCK_CHANGE, getBlockPos(), GameEvent.Context.of(player, getBlockState()));
        player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
        markChangedAndSync();
        return InteractionResult.SUCCESS;
    }

    private CompoundTag saveCampfireData(HolderLookup.Provider registries) {
        CompoundTag data = originalBlockEntity().saveWithoutMetadata(registries);
        data.putIntArray("CookingTimes", cookingProgress.clone());
        data.putIntArray("CookingTotalTimes", cookingTime.clone());
        return data;
    }

    private static void copyTimes(int[] source, int[] target) {
        Arrays.fill(target, 0);
        System.arraycopy(source, 0, target, 0, Math.min(source.length, target.length));
    }

    private void loadCookingTimes(CompoundTag data) {
        //? if >=1.21.5 {
        copyTimes(data.getIntArray("CookingTimes").orElseGet(() -> new int[0]), cookingProgress);
        copyTimes(data.getIntArray("CookingTotalTimes").orElseGet(() -> new int[0]), cookingTime);
        //?} else {
        /*copyTimes(data.getIntArray("CookingTimes"), cookingProgress);
        copyTimes(data.getIntArray("CookingTotalTimes"), cookingTime);
        *///?}
    }

    public static void loadCampfireData(CampfireBlockEntity target, CompoundTag data, Level level) {
        //? if >=1.21.6 {
        target.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
        //?} else {
        /*target.loadWithComponents(data, level.registryAccess());
        *///?}
    }

    public static boolean canImport(CampfireBlockEntity source, CompoundTag data, Level level) {
        if (source.getClass() == CampfireBlockEntity.class) return true;
        var vanilla = new CampfireBlockEntity(source.getBlockPos(), Blocks.CAMPFIRE.defaultBlockState());
        vanilla.setLevel(level);
        loadCampfireData(vanilla, data, level);
        return ItemStack.listMatches(source.getItems(), vanilla.getItems())
                && data.equals(vanilla.saveWithoutMetadata(level.registryAccess()));
    }

    public void importCampfireData(CompoundTag data) {
        Level level = getLevel();
        if (level == null) return;
        loadCampfireData(originalBlockEntity(), data, level);
        loadCookingTimes(data);
        markChangedAndSync();
    }

    public void dropCampfireFood() {
        if (!(getLevel() instanceof ServerLevel server) || campfire == null) return;
        Containers.dropContents(server, getBlockPos(), campfire.getItems());
        campfire.clearContent();
        Arrays.fill(cookingProgress, 0);
        Arrays.fill(cookingTime, 0);
    }

    @Override
    public boolean restoreOriginal(Level level, BlockState original) {
        CampfireBlockEntity campfire = originalBlockEntity();
        CompoundTag data = saveCampfireData(level.registryAccess());
        campfire.clearContent();
        if (!level.setBlock(getBlockPos(), original, Block.UPDATE_ALL)) {
            loadCampfireData(campfire, data, level);
            loadCookingTimes(data);
            return false;
        }
        if (level.getBlockEntity(getBlockPos()) instanceof CampfireBlockEntity restored) {
            loadCampfireData(restored, data, level);
            if (level instanceof ServerLevel server) {
                var items = restored.getItems();
                for (int slot = 0; slot < items.size(); slot++) {
                    ItemStack stack = items.get(slot);
                    if (!stack.is(ModBlocks.HEX_BLOCK.get().asItem())) continue;
                    items.set(slot, ItemStack.EMPTY);
                    Containers.dropItemStack(server, getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), stack);
                }
            }
            restored.setChanged();
            level.sendBlockUpdated(getBlockPos(), original, original, Block.UPDATE_CLIENTS);
        } else if (level instanceof ServerLevel server) {
            loadCampfireData(campfire, data, level);
            Containers.dropContents(server, getBlockPos(), campfire.getItems());
            campfire.clearContent();
        }
        return true;
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropCampfireFood();
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    @Override
    //? if >=1.21.6 {
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.campfire = null;
        Arrays.fill(cookingProgress, 0);
        Arrays.fill(cookingTime, 0);
        input.child("Campfire").ifPresent(data -> {
            originalBlockEntity().loadWithComponents(data);
            copyTimes(data.getIntArray("CookingTimes").orElseGet(() -> new int[0]), cookingProgress);
            copyTimes(data.getIntArray("CookingTotalTimes").orElseGet(() -> new int[0]), cookingTime);
        });
    }
    //?} else {
    /*protected void loadAdditional(CompoundTag input, HolderLookup.Provider provider) {
        super.loadAdditional(input, provider);
        this.campfire = null;
        Arrays.fill(cookingProgress, 0);
        Arrays.fill(cookingTime, 0);
        if (input.get("Campfire") instanceof CompoundTag data) {
            originalBlockEntity().loadWithComponents(data, provider);
            loadCookingTimes(data);
        }
    }
    *///?}

    @Override
    //? if >=1.21.6 {
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (campfire != null) {
            ValueOutput data = output.child("Campfire");
            campfire.saveWithoutMetadata(data);
            data.putIntArray("CookingTimes", cookingProgress.clone());
            data.putIntArray("CookingTotalTimes", cookingTime.clone());
        }
    }
    //?} else {
    /*protected void saveAdditional(CompoundTag output, HolderLookup.Provider provider) {
        super.saveAdditional(output, provider);
        if (campfire != null) output.put("Campfire", saveCampfireData(provider));
    }
    *///?}
}

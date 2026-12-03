package space.anatomyuniverse.musavacca.entity.mob.bananacow;

//? if <1.21.5 {
/*import net.minecraft.nbt.Tag;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.event.EventHooks;
//? if >=26.3 {
/*import net.minecraft.util.Prediction;
*///?}
import org.jetbrains.annotations.NotNull;
import space.anatomyuniverse.musavacca.bar.hunger.BonusHungerEvents;
import space.anatomyuniverse.musavacca.item.ModItems;

import java.util.List;
//? if <1.21.6 {
/*import net.minecraft.nbt.CompoundTag;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.world.entity.animal.cow.Cow;
*///?} else {
import net.minecraft.world.entity.animal.Cow;
//?}
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

public class BananaCow extends Cow implements IShearable {
    public static final int PEEL_STAGE_DEFAULT = 0;
    public static final int PEEL_STAGE_SHEARED = 1;
    public static final int PEEL_STAGE_PEELD = 2;
    public static final int MAX_VISIBLE_EATEN_BITES = 2;
    public static final int MAX_EATEN_BITES_BEFORE_DEATH = 3;
    private static final FoodProperties BITE_FOOD = new FoodProperties.Builder().nutrition(6).saturationModifier(1.2F).build();
    public static final String TAG_PEEL_STAGE = "BananaCowPeelStage";
    private static final String TAG_EATEN_BITES = "BananaCowEatenBites";
    private static final byte EAT_ANIMATION_EVENT = 10;
    private static final float EAT_HEAD_DOWN_ANGLE = Mth.PI / 5.0F;
    private static final EntityDataAccessor<Integer> DATA_PEEL_STAGE =
            SynchedEntityData.defineId(BananaCow.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_EATEN_BITES =
            SynchedEntityData.defineId(BananaCow.class, EntityDataSerializers.INT);
    private BananaCowGrazeGoal eatBlockGoal;
    private int eatAnimationTick;

    public BananaCow(EntityType<? extends BananaCow> type, Level level) {
        super(type, level);
    }

    public static @NotNull AttributeSupplier.Builder createAttributes() {
        AttributeSupplier.Builder builder =
                Cow.createLivingAttributes()
                        .add(Attributes.MAX_HEALTH, 10.0D)
                        .add(Attributes.MOVEMENT_SPEED, 0.25D)
                        .add(Attributes.FOLLOW_RANGE, 16.0D);
        //? if >=1.21.2 {
        builder.add(Attributes.TEMPT_RANGE, 10.0D);
        //?}
        return builder;
    }

    @Override
    protected void defineSynchedData(@NotNull SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PEEL_STAGE, PEEL_STAGE_DEFAULT);
        builder.define(DATA_EATEN_BITES, 0);
    }

    public int getPeelStage() {
        return this.entityData.get(DATA_PEEL_STAGE);
    }

    public void setPeelStage(int peelStage) {
        this.entityData.set(DATA_PEEL_STAGE, Mth.clamp(peelStage, PEEL_STAGE_DEFAULT, PEEL_STAGE_PEELD));
    }

    public int getEatenBites() {
        return this.entityData.get(DATA_EATEN_BITES);
    }

    public void setEatenBites(int eatenBites) {
        this.entityData.set(DATA_EATEN_BITES, Mth.clamp(eatenBites, 0, MAX_EATEN_BITES_BEFORE_DEATH));
    }

    public boolean isBananaSheared() {
        return this.getPeelStage() >= PEEL_STAGE_SHEARED;
    }

    public boolean canBananaCowBeShearedAgain() {
        return this.isAlive() && this.getPeelStage() < PEEL_STAGE_PEELD;
    }

    public boolean canBananaCowBeEaten() {
        return this.isAlive() && this.isBananaSheared() && this.getEatenBites() < MAX_EATEN_BITES_BEFORE_DEATH;
    }

    @Override
    public boolean isShearable(Player player, ItemStack item, Level level, BlockPos pos) {
        return this.canBananaCowBeShearedAgain();
    }

    @Override
    public List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos) {
        if (!this.canBananaCowBeShearedAgain()) return List.of();
        this.setPeelStage(this.getPeelStage() + 1);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        return List.of(new ItemStack(ModItems.BANANA_PELLIS.get()));
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.eatBlockGoal = new BananaCowGrazeGoal(this);
        this.goalSelector.addGoal(5, this.eatBlockGoal);
    }

    @Override
    //? if >=1.21.2 {
    protected void customServerAiStep(@NotNull ServerLevel level) {
    //?} else {
    /*protected void customServerAiStep() {
    *///?}
        this.eatAnimationTick = this.eatBlockGoal.getEatAnimationTick();
        //? if >=1.21.2 {
        super.customServerAiStep(level);
        //?} else {
        /*super.customServerAiStep();
        *///?}
    }

    @Override
    public void aiStep() {
        if (this.level().isClientSide()) {
            this.eatAnimationTick = Math.max(0, this.eatAnimationTick - 1);
        }
        super.aiStep();
    }

    @Override
    public void handleEntityEvent(byte eventId) {
        if (eventId == EAT_ANIMATION_EVENT) {
            this.eatAnimationTick = 40;
            return;
        }
        super.handleEntityEvent(eventId);
    }

    public float getHeadEatPositionScale(float partialTick) {
        if (this.eatAnimationTick <= 0) return 0.0F;
        if (this.eatAnimationTick >= 4 && this.eatAnimationTick <= 36) {
            return 1.0F;
        }
        if (this.eatAnimationTick < 4) return ((float) this.eatAnimationTick - partialTick) / 4.0F;
        return -((float) (this.eatAnimationTick - 40) - partialTick) / 4.0F;
    }

    public float getHeadEatAngleScale(float partialTick) {
        if (this.eatAnimationTick > 4 && this.eatAnimationTick <= 36) {
            float animationProgress = ((float) (this.eatAnimationTick - 4) - partialTick) / 32.0F;
            return EAT_HEAD_DOWN_ANGLE + 0.21991149F * Mth.sin(animationProgress * 28.7F);
        }
        return this.eatAnimationTick > 0 ? EAT_HEAD_DOWN_ANGLE : 0.0F;
    }

    @Override
    public void ate() {
        super.ate();
        if (this.getEatenBites() > 0) {
            this.setEatenBites(this.getEatenBites() - 1);
            return;
        }
        if (this.getPeelStage() > PEEL_STAGE_DEFAULT) {
            this.setPeelStage(this.getPeelStage() - 1);
        }
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BUCKET) && !this.isBaby()) {
            player.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
            ItemStack bananaMilk = ItemUtils.createFilledResult(stack, player, ModItems.BANANA_MILK_BUCKET.get().getDefaultInstance());
            player.setItemInHand(hand, bananaMilk);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && this.canBananaCowBeEaten()) {
            if (player.isUsingItem() || !BonusHungerEvents.canEat(player)) return InteractionResult.PASS;
            if (this.level() instanceof ServerLevel serverLevel && !this.eatBananaCow(serverLevel, player, hand))
                return InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    private boolean eatBananaCow(ServerLevel level, Player player, InteractionHand hand) {
        ItemStack bite = new ItemStack(ModItems.VACACA.get());
        bite.set(DataComponents.FOOD, BITE_FOOD);
        int duration = bite.getUseDuration(player);
        //? if >=1.21.5 {
        if (EventHooks.onItemUseStart(player, bite, hand, duration) <= 0) return false;
        //?} else {
        /*if (EventHooks.onItemUseStart(player, bite, duration) <= 0) return false;
        *///?}
        if (bite.isEmpty() || !bite.has(DataComponents.FOOD)) return false;
        //? if >=1.21.2 {
        if (!bite.has(DataComponents.CONSUMABLE)) return false;
        //?}
        ItemStack consumed = bite.copy();
        ItemStack result = bite.finishUsingItem(level, player);
        if (result.is(ModItems.VACACA)) result = ItemStack.EMPTY;
        result = EventHooks.onItemUseFinish(player, consumed, 0, result);
        if (!result.isEmpty() && !result.is(ModItems.VACACA)) {
            //? if >=26.3 {
            /*player.getInventory().placeItemBackInInventory(result, Prediction.SERVER_ONLY);
            *///?} else {
            player.getInventory().placeItemBackInInventory(result);
            //?}
        }
        int nextBites = Mth.clamp(this.getEatenBites() + 1, 0, MAX_EATEN_BITES_BEFORE_DEATH);
        this.setEatenBites(nextBites);
        float damage = nextBites >= MAX_EATEN_BITES_BEFORE_DEATH ? 1000.0F : 2.0F;
        //? if >=1.21.2 {
        this.hurtServer(level, this.damageSources().playerAttack(player), damage);
        //?} else {
        /*this.hurt(this.damageSources().playerAttack(player), damage);
        *///?}
        return true;
    }

    @Override
    //? if >=1.21.6 {
    protected void addAdditionalSaveData(@NotNull ValueOutput output) {
    //?} else {
    /*public void addAdditionalSaveData(@NotNull CompoundTag output) {
    *///?}
        super.addAdditionalSaveData(output);
        output.putInt(TAG_PEEL_STAGE, this.getPeelStage());
        output.putInt(TAG_EATEN_BITES, this.getEatenBites());
    }

    @Override
    //? if >=1.21.6 {
    protected void readAdditionalSaveData(@NotNull ValueInput input) {
    //?} else {
    /*public void readAdditionalSaveData(@NotNull CompoundTag input) {
    *///?}
        super.readAdditionalSaveData(input);
        //? if >=1.21.5 {
        this.setPeelStage(input.getIntOr(TAG_PEEL_STAGE, PEEL_STAGE_DEFAULT));
        this.setEatenBites(input.getIntOr(TAG_EATEN_BITES, 0));
        //?} else {
        /*this.setPeelStage(input.contains(TAG_PEEL_STAGE, Tag.TAG_ANY_NUMERIC) ? input.getInt(TAG_PEEL_STAGE) : PEEL_STAGE_DEFAULT);
        this.setEatenBites(input.contains(TAG_EATEN_BITES, Tag.TAG_ANY_NUMERIC) ? input.getInt(TAG_EATEN_BITES) : 0);
        *///?}
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    //? if >=26.2 {
    /*@Override
    protected boolean canBeABaby() {
        return false;
    }
    *///?}
    //? if <26.2 {
    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    public void setBaby(boolean isBaby) {}
    //?}
}

package space.anatomyuniverse.musavacca.bar.hunger;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodData;
import net.neoforged.neoforge.network.PacketDistributor;
//? if >=1.21.11 {
/*import net.minecraft.world.level.gamerules.GameRules;
*///?} else {
import net.minecraft.world.level.GameRules;
//?}

public final class BonusHungerData {
    public static final int MAX_FOOD = 20;
    public static final int FOOD_PER_PIECE = 5;
    public static final MapCodec<BonusHungerData> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("capacity", 0).forGetter(data -> data.capacity),
            Codec.INT.optionalFieldOf("food", 0).forGetter(data -> data.food),
            Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(data -> data.saturation),
            Codec.INT.optionalFieldOf("tick_timer", 0).forGetter(data -> data.tickTimer)
    ).apply(instance, BonusHungerData::new));

    private int capacity;
    private int food;
    private float saturation;
    private int tickTimer;
    private int lastBaseFood = -1;
    private float lastBaseSaturation;
    private BonusHungerSyncPayload lastSynced;

    public BonusHungerData() {}

    private BonusHungerData(int capacity, int food, float saturation, int tickTimer) {
        this.capacity = Mth.clamp(capacity, 0, MAX_FOOD) / FOOD_PER_PIECE * FOOD_PER_PIECE;
        this.food = Mth.clamp(food, 0, this.capacity);
        this.saturation = Float.isFinite(saturation) ? Mth.clamp(saturation, 0.0F, this.food) : 0.0F;
        this.tickTimer = Math.max(0, tickTimer);
    }

    void setCapacity(int capacity) {
        if (this.capacity == capacity) return;
        this.capacity = capacity;
        this.food = Math.min(this.food, capacity);
        this.saturation = Math.min(this.saturation, this.food);
        this.tickTimer = 0;
    }

    boolean needsFood() {
        return food < capacity;
    }

    void remember(FoodData base) {
        lastBaseFood = base.getFoodLevel();
        lastBaseSaturation = base.getSaturationLevel();
    }

    void eatOverflow(FoodData base, int nutrition, float saturation) {
        if (lastBaseFood >= 0 && capacity > 0) {
            int overflow = nutrition - Math.max(0, base.getFoodLevel() - lastBaseFood);
            if (overflow > 0) {
                food += Math.min(overflow, capacity - food);
                float unused = saturation - Math.max(0.0F, base.getSaturationLevel() - lastBaseSaturation);
                this.saturation = Mth.clamp(this.saturation + Math.max(0.0F, unused), 0.0F, food);
            }
        }
        remember(base);
    }

    private int spendSaturation(int steps) {
        int covered = Math.min(steps, Mth.ceil(saturation));
        saturation = Math.max(0.0F, saturation - covered);
        return covered;
    }

    void reconcile(FoodData base) {
        if (capacity > 0 && lastBaseFood >= 0) {
            float lostSaturation = lastBaseSaturation - base.getSaturationLevel();
            if (lostSaturation > 0.0F && saturation > 0.0F) {
                int covered = spendSaturation(Mth.ceil(lostSaturation));
                base.setSaturation(Math.min(lastBaseSaturation, base.getSaturationLevel() + covered));
            }
            int lostFood = lastBaseFood - base.getFoodLevel();
            if (lostFood > 0) {
                int covered = spendSaturation(lostFood);
                int spent = Math.min(food, lostFood - covered);
                food -= spent;
                saturation = Math.min(saturation, food);
                if (covered + spent > 0) {
                    base.setFoodLevel(base.getFoodLevel() + covered + spent);
                    base.setSaturation(Math.min(base.getSaturationLevel(), base.getFoodLevel()));
                }
            }
        }
        remember(base);
    }

    void heal(ServerPlayer player) {
        //? if >=1.21.11 {
        /*boolean natural = ((ServerLevel) player.level()).getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
        *///?} else {
        boolean natural = ((ServerLevel) player.level()).getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        //?}
        if (!natural || capacity == 0 || player.getHealth() >= player.getMaxHealth() || food * 10 < capacity * 9) {
            tickTimer = 0;
            return;
        }
        boolean saturated = food >= capacity && saturation > 0.0F;
        if (++tickTimer < (saturated ? FoodConstants.HEALTH_TICK_COUNT_SATURATED : FoodConstants.HEALTH_TICK_COUNT)) return;
        float exhaustion = 6.0F * capacity / MAX_FOOD;
        if (saturated) exhaustion = Math.min(saturation, exhaustion);
        player.heal(exhaustion / 6.0F);
        player.causeFoodExhaustion(exhaustion);
        tickTimer = 0;
    }

    void sync(ServerPlayer player, boolean force) {
        if (!force && lastSynced != null && lastSynced.capacity() == capacity && lastSynced.food() == food
                && Float.compare(lastSynced.saturation(), saturation) == 0) return;
        lastSynced = new BonusHungerSyncPayload(capacity, food, saturation);
        PacketDistributor.sendToPlayer(player, lastSynced);
    }
}

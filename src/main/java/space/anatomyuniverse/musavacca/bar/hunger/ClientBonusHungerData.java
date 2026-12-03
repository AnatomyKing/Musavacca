package space.anatomyuniverse.musavacca.bar.hunger;

import net.minecraft.util.Mth;

public final class ClientBonusHungerData {
    private static int capacity;
    private static int food;
    private static float saturation;

    private ClientBonusHungerData() {}

    public static void set(BonusHungerSyncPayload payload) {
        capacity = Mth.clamp(payload.capacity(), 0, BonusHungerData.MAX_FOOD);
        food = Mth.clamp(payload.food(), 0, capacity);
        saturation = Float.isFinite(payload.saturation()) ? Mth.clamp(payload.saturation(), 0.0F, food) : 0.0F;
    }

    public static void reset() {
        capacity = food = 0;
        saturation = 0.0F;
    }

    public static int getCapacity() { return capacity; }
    public static int getFood() { return food; }
    public static float getSaturation() { return saturation; }
    public static boolean isActive() { return capacity > 0; }
    public static boolean needsFood() { return food < capacity; }
}

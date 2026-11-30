package space.anatomyuniverse.musavacca.economy;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import space.anatomyuniverse.musavacca.bar.balance.BalanceApi;

import java.util.function.BooleanSupplier;

public final class TeleportEconomy {
    public enum Result { SUCCESS, FAILED, INSUFFICIENT_BALANCE }

    private TeleportEconomy() {}

    public static boolean tryTeleport(ServerPlayer player, int cost, BooleanSupplier teleport) {
        return tryTeleportResult(player, cost, teleport) == Result.SUCCESS;
    }

    public static Result tryTeleportResult(ServerPlayer player, int cost, BooleanSupplier teleport) {
        if (player == null || teleport == null) return Result.FAILED;
        int safeCost = Math.max(0, cost);
        if (safeCost > 0 && !BalanceApi.deductBalance(player, safeCost)) {
            BalanceApi.warnInsufficient(player, safeCost);
            return Result.INSUFFICIENT_BALANCE;
        }
        boolean success = false;
        try {
            success = teleport.getAsBoolean();
            return success ? Result.SUCCESS : Result.FAILED;
        } finally {
            if (!success && safeCost > 0) BalanceApi.addBalance(player, safeCost);
        }
    }

    public static boolean canAfford(ServerPlayer player, int cost) {
        if (player == null) return false;
        int safeCost = Math.max(0, cost);
        if (safeCost == 0 || BalanceApi.hasBalance(player, safeCost)) return true;
        BalanceApi.warnInsufficient(player, safeCost);
        return false;
    }

    public static boolean tryCharge(Entity entity, int cost) {
        int safeCost = Math.max(0, cost);
        if (safeCost == 0 || !(entity instanceof ServerPlayer player)) return true;
        if (BalanceApi.deductBalance(player, safeCost)) return true;
        BalanceApi.warnInsufficient(player, safeCost);
        return false;
    }
}

package space.anatomyuniverse.musavacca.bar.balance;

public final class ClientBalanceData {
    private static final long WARNING_DURATION_NANOS = 1_800_000_000L;
    private static final long WARNING_REPEAT_GAP_NANOS = 300_000_000L;
    private static int balance = 0;
    private static boolean active = false;
    private static int requiredAmount;
    private static long warningStarted;

    private ClientBalanceData() {}

    public static void set(int newBalance, boolean newActive) {
        balance = Math.max(0, newBalance);
        active = newActive && balance > 0;
    }

    public static int getBalance() {
        return balance;
    }

    public static boolean isActive() {
        return active;
    }

    public static void warn(int amount) {
        if (amount <= 0) return;
        long now = System.nanoTime();
        if (amount == requiredAmount && now - warningStarted < WARNING_DURATION_NANOS + WARNING_REPEAT_GAP_NANOS) return;
        requiredAmount = amount;
        warningStarted = now;
    }

    public static int getWarningAmount() {
        return requiredAmount > 0 && System.nanoTime() - warningStarted < WARNING_DURATION_NANOS ? requiredAmount : 0;
    }

    public static int getWarningAlpha() {
        long elapsed = System.nanoTime() - warningStarted;
        if (requiredAmount <= 0 || elapsed < 0 || elapsed >= WARNING_DURATION_NANOS) return 0;
        double pulse = Math.sin(elapsed * (Math.PI * 3.0 / WARNING_DURATION_NANOS));
        return (int) Math.round(255.0 * pulse * pulse);
    }

    public static void reset() {
        balance = 0;
        active = false;
        requiredAmount = 0;
        warningStarted = 0;
    }
}

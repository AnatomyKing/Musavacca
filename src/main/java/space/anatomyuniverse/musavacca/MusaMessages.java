package space.anatomyuniverse.musavacca;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import space.anatomyuniverse.musavacca.gui.menu.VocoDialerMenu;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;

import java.util.Map;
import java.util.function.BiConsumer;

public final class MusaMessages {
    private static final String PREFIX = "message." + MusaCore.MOD_ID + ".";
    private static final Map<String, String> TRANSLATIONS = Map.of(
            "hex_occupied", "HEX #%s is already in use.",
            "destination_unavailable", "Destination for #%s is unavailable.",
            "arrival_blocked", "No safe arrival space.",
            "sim_required", "SIM card required.",
            "sim_inactive", "SIM card inactive.",
            "sim_owner_required", "Only the registered SIM owner can remove it.");

    private MusaMessages() {}

    public static void hexOccupied(Player player, int hex) {
        send(player, "hex_occupied", HexTeleportDirectory.toHex(hex));
    }

    public static void destinationUnavailable(Player player, int hex) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.containerMenu instanceof VocoDialerMenu menu) {
            menu.markDestinationUnavailable(hex);
            return;
        }
        send(player, "destination_unavailable", HexTeleportDirectory.toHex(hex));
    }

    public static void arrivalBlocked(Player player) {
        send(player, "arrival_blocked");
    }

    public static void simRequired(Player player) {
        send(player, "sim_required");
    }

    public static void simInactive(Player player) {
        send(player, "sim_inactive");
    }

    public static void simOwnerRequired(Player player) {
        send(player, "sim_owner_required");
    }

    public static void addTranslations(BiConsumer<String, String> add) {
        TRANSLATIONS.forEach((key, value) -> add.accept(PREFIX + key, value));
    }

    private static void send(Player player, String key, Object... args) {
        if (player == null) return;
        Component message = Component.translatableWithFallback(PREFIX + key, TRANSLATIONS.get(key), args);
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }
}

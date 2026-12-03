package space.anatomyuniverse.musavacca.gui.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaMessages;
import space.anatomyuniverse.musavacca.block.custom.VocoTableBlock;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
import space.anatomyuniverse.musavacca.economy.EconomyConfig;
import space.anatomyuniverse.musavacca.economy.TeleportEconomy;
import space.anatomyuniverse.musavacca.gui.ModMenuRegistries;
import space.anatomyuniverse.musavacca.gui.menu.payloads.VocoDialerChoicesPayload;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;
import space.anatomyuniverse.musavacca.teleport.HexTeleportResolver;
import space.anatomyuniverse.musavacca.teleport.PearlGlyph;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class VocoDialerMenu extends AbstractContainerMenu {
    public static final int BUTTON_HEX_0 = 0;
    public static final int BUTTON_HEX_F = 15;
    public static final int BUTTON_CLEAR = 100;
    public static final int BUTTON_CHOICE_0 = 101;
    public static final int BUTTON_CHOICE_1 = 102;
    public static final UUID NO_SELECTION = new UUID(0L, 0L);
    @Nullable private final VocoTableBlockEntity table;
    private final int[] nibbles = new int[6];
    private int cursor = 0;
    private int requestSequence = 0;
    private int choiceAddress = -1;
    private UUID choiceToken = NO_SELECTION;
    private final int[] choiceGlyphs = {-1, -1};
    private List<HexTeleportDirectory.Endpoint> choiceEndpoints = List.of();
    private ServerPlayer choiceOwner;
    private boolean choiceSubmitted = false;
    private int unavailableAddress = -1;
    private long unavailableSince;

    public VocoDialerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf ignored) {
        this(containerId, playerInventory);
    }

    public VocoDialerMenu(int containerId, Inventory playerInventory) {
        this(ModMenuRegistries.VOCO_DIALER_MENU.get(), containerId);
    }

    protected VocoDialerMenu(MenuType<?> menuType, int containerId) {
        this(menuType, containerId, null);
    }

    public VocoDialerMenu(int containerId, VocoTableBlockEntity table) {
        this(ModMenuRegistries.VOCO_DIALER_MENU.get(), containerId, table);
    }

    private VocoDialerMenu(MenuType<?> menuType, int containerId, @Nullable VocoTableBlockEntity table) {
        super(menuType, containerId);
        this.table = table;
    }

    public static void open(ServerPlayer player) {
        player.openMenu(
                new SimpleMenuProvider(
                        (containerId, inventory, ignoredPlayer) -> new VocoDialerMenu(containerId, inventory),
                        Component.literal("Voco Dialer")));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!this.stillValid(player)) return false;
        boolean handled = this.handleButton(player, id);
        if (handled && player.level().isClientSide()) this.requestSequence++;
        if (handled && player instanceof ServerPlayer serverPlayer && serverPlayer.containerMenu == this) {
            this.broadcastChanges();
            this.sendChoices(serverPlayer);
        }
        return handled;
    }

    public void handleAction(ServerPlayer player, int id, int sequence, UUID token) {
        if (player.containerMenu != this || !this.stillValid(player) || !isKnownButton(id)) return;
        this.requestSequence = sequence;
        if (isChoiceButton(id)) {
            this.chooseEndpoint(player, id - BUTTON_CHOICE_0, token);
            if (player.containerMenu == this) this.sendChoices(player);
        } else this.clickMenuButton(player, id);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        ServerPlayer player = this.choiceOwner;
        if (player == null || player.containerMenu != this || this.choiceEndpoints.isEmpty()) return;
        if (!this.isOfferCurrent(player)) {
            this.cancelChangedCall(player);
            this.sendChoices(player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.table == null || this.table.getLevel() == player.level()
                && Container.stillValidBlockEntity(this.table, player) && this.table.getBlockState().getValue(VocoTableBlock.ROTARY_DIALERS);
    }

    public static boolean isKnownButton(int id) {
        return id >= BUTTON_HEX_0 && id <= BUTTON_HEX_F || id == BUTTON_CLEAR || isAddressButton(id) || isChoiceButton(id);
    }

    public static int buttonForAddress(int address) {
        return 0x100 + HexTeleportDirectory.normalizeHex(address);
    }

    public static boolean isAddressButton(int id) {
        return id >= 0x100 && id <= 0x100 + 0xFFFFFF;
    }

    public static boolean isChoiceButton(int id) {
        return id == BUTTON_CHOICE_0 || id == BUTTON_CHOICE_1;
    }

    private boolean handleButton(Player player, int id) {
        if (!isKnownButton(id)) return false;
        if (isChoiceButton(id)) {
            if (!player.level().isClientSide() || !this.canChoose() || this.choiceGlyphs[id - BUTTON_CHOICE_0] < 0) return false;
            this.choiceSubmitted = true;
            return true;
        }
        if (id == BUTTON_CLEAR) clear();
        else if (isAddressButton(id)) callAddress(player, id - 0x100);
        else dial(player, id);
        return true;
    }

    public String getCurrentDialed() {
        if (this.choiceAddress >= 0) return HexTeleportDirectory.toHex(this.choiceAddress);
        if (this.cursor == 0) return null;
        StringBuilder code = new StringBuilder(this.cursor);
        for (int index = 0; index < this.cursor; index++) code.append(Character.toUpperCase(Character.forDigit(this.nibbles[index], 16)));
        return code.toString();
    }

    private void dial(Player player, int nibble) {
        if (this.hasChoices() || this.cursor >= 6) this.clear();
        this.nibbles[this.cursor++] = clampNibble(nibble);
        if (this.cursor < 6) return;
        int address = this.packNibbles();
        if (this.shouldClearDialedBeforeCall(player)) this.clear();
        this.onAddressDialed(player, address);
    }

    private void callAddress(Player player, int address) {
        this.clear();
        this.setDialedAddress(address);
        if (this.shouldClearDialedBeforeCall(player)) this.clear();
        this.onAddressDialed(player, HexTeleportDirectory.normalizeHex(address));
    }

    private void setDialedAddress(int address) {
        for (int index = 0; index < this.nibbles.length; index++) this.nibbles[index] = address >> (5 - index) * 4 & 0xF;
        this.cursor = this.nibbles.length;
    }

    protected boolean shouldClearDialedBeforeCall(Player player) {
        return true;
    }

    protected void onAddressDialed(Player player, int address) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return;
        List<HexTeleportDirectory.Endpoint> endpoints = callChoices(serverPlayer, address);
        if (endpoints.size() > 1) {
            this.offerChoices(serverPlayer, address, endpoints);
            return;
        }
        TeleportEconomy.Result result = HexTeleportResolver.teleportToHex(serverPlayer, address, this.teleportCost());
        if (result != TeleportEconomy.Result.INSUFFICIENT_BALANCE && this.unavailableAddress < 0) serverPlayer.closeContainer();
    }

    private static List<HexTeleportDirectory.Endpoint> callChoices(ServerPlayer player, int address) {
        return HexTeleportResolver.getCallEndpoints(player, address).stream()
                .filter(endpoint -> PearlGlyph.byId(endpoint.glyph()) != null)
                .limit(2)
                .toList();
    }

    private void offerChoices(ServerPlayer player, int address, List<HexTeleportDirectory.Endpoint> endpoints) {
        this.clearChoices();
        if (endpoints.isEmpty()) return;
        this.choiceOwner = player;
        this.choiceAddress = HexTeleportDirectory.normalizeHex(address);
        this.choiceToken = UUID.randomUUID();
        this.choiceEndpoints = List.copyOf(endpoints);
        for (int index = 0; index < endpoints.size(); index++) this.choiceGlyphs[index] = endpoints.get(index).glyph();
    }

    private void chooseEndpoint(ServerPlayer player, int index, UUID token) {
        if (!this.choiceToken.equals(token) || index < 0 || index >= this.choiceEndpoints.size()) return;
        HexTeleportDirectory.Endpoint endpoint = this.choiceEndpoints.get(index);
        int address = this.choiceAddress;
        List<HexTeleportDirectory.Endpoint> current = callChoices(player, address);
        if (!current.containsAll(this.choiceEndpoints) || !this.isOfferCurrent(player)) {
            this.cancelChangedCall(player);
            return;
        }
        TeleportEconomy.Result result =
                HexTeleportResolver.teleportToEndpoint(player, endpoint.endpointId(), address, endpoint.glyph(), this.teleportCost());
        if (this.unavailableAddress >= 0) return;
        if (result == TeleportEconomy.Result.SUCCESS) {
            this.clear();
            player.closeContainer();
        } else if (result == TeleportEconomy.Result.FAILED || !this.isOfferCurrent(player)) this.cancelChangedCall(player);
    }

    private boolean isOfferCurrent(ServerPlayer player) {
        var server = player.level().getServer();
        if (server == null) return false;
        HexTeleportDirectory directory = HexTeleportDirectory.get(server);
        for (HexTeleportDirectory.Endpoint endpoint : this.choiceEndpoints) {
            if (endpoint != directory.getEndpoint(endpoint.endpointId()).orElse(null)) return false;
        }
        return true;
    }

    private void cancelChangedCall(ServerPlayer player) {
        MusaMessages.destinationUnavailable(player, this.choiceAddress);
    }

    public void markDestinationUnavailable(int address) {
        int hex = HexTeleportDirectory.normalizeHex(address);
        if (this.unavailableAddress == hex) return;
        boolean glyphs = this.hasChoices() && this.choiceAddress == hex;
        this.markDestinationUnavailable(hex, glyphs ? this.choiceGlyphs[0] : -1, glyphs ? this.choiceGlyphs[1] : -1);
    }

    private void markDestinationUnavailable(int address, int firstGlyph, int secondGlyph) {
        this.clear();
        this.unavailableAddress = HexTeleportDirectory.normalizeHex(address);
        this.setDialedAddress(this.unavailableAddress);
        this.choiceGlyphs[0] = firstGlyph;
        this.choiceGlyphs[1] = secondGlyph;
    }

    public boolean hasFailedGlyphs() {
        return this.unavailableAddress >= 0 && this.choiceGlyphs[0] >= 0;
    }

    public long getUnavailableSince() {
        return this.unavailableSince;
    }

    private void sendChoices(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new VocoDialerChoicesPayload(this.containerId, this.requestSequence,
                this.choiceToken, this.unavailableAddress >= 0 ? this.unavailableAddress : this.choiceAddress,
                this.choiceGlyphs[0], this.choiceGlyphs[1]));
    }

    public void applyChoices(VocoDialerChoicesPayload payload) {
        if (payload.containerId() != this.containerId || payload.sequence() != this.requestSequence) return;
        if (NO_SELECTION.equals(payload.token()) && payload.address() >= 0) {
            int first = payload.firstGlyph();
            int second = payload.secondGlyph();
            if (first == -1 ? second != -1 : PearlGlyph.byId(first) == null
                    || second != -1 && (PearlGlyph.byId(second) == null || second == first)) return;
            int address = HexTeleportDirectory.normalizeHex(payload.address());
            if (this.unavailableAddress == address && this.unavailableSince != 0L
                    && this.choiceGlyphs[0] == first && this.choiceGlyphs[1] == second) return;
            this.markDestinationUnavailable(address, first, second);
            this.unavailableSince = System.nanoTime();
            return;
        }
        if (this.hasChoices() && NO_SELECTION.equals(payload.token())) this.clear();
        this.clearChoices();
        if (NO_SELECTION.equals(payload.token()) || payload.address() < 0 || PearlGlyph.byId(payload.firstGlyph()) == null) return;
        int second = payload.secondGlyph();
        if (second != -1 && (PearlGlyph.byId(second) == null || second == payload.firstGlyph())) return;
        this.choiceToken = payload.token();
        this.choiceAddress = HexTeleportDirectory.normalizeHex(payload.address());
        this.choiceGlyphs[0] = payload.firstGlyph();
        this.choiceGlyphs[1] = second;
    }

    public int getRequestSequence() {
        return this.requestSequence;
    }

    public UUID getChoiceToken() {
        return this.choiceToken;
    }

    public int getChoiceGlyph(int index) {
        return index >= 0 && index < this.choiceGlyphs.length ? this.choiceGlyphs[index] : -1;
    }

    public boolean hasChoices() {
        return !NO_SELECTION.equals(this.choiceToken) && this.choiceGlyphs[0] >= 0;
    }

    public boolean canChoose() {
        return this.hasChoices() && !this.choiceSubmitted;
    }

    private void clearChoices() {
        this.choiceAddress = -1;
        this.choiceToken = NO_SELECTION;
        Arrays.fill(this.choiceGlyphs, -1);
        this.choiceEndpoints = List.of();
        this.choiceOwner = null;
        this.choiceSubmitted = false;
    }

    protected int teleportCost() {
        return EconomyConfig.vocoTableTeleportCost();
    }

    public void clear() {
        Arrays.fill(this.nibbles, 0);
        this.cursor = 0;
        this.unavailableAddress = -1;
        this.unavailableSince = 0L;
        this.clearChoices();
    }

    private int packNibbles() {
        int value = 0;
        for (int nibble : this.nibbles) value = value << 4 | nibble & 0xF;
        return HexTeleportDirectory.normalizeHex(value);
    }

    private static int clampNibble(int value) {
        return Math.max(0, Math.min(15, value));
    }
}

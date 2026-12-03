package space.anatomyuniverse.musavacca.bar;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.bar.hunger.BonusHungerData;

import java.util.function.Supplier;

public final class ModAttachments {
    private ModAttachments() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MusaCore.MOD_ID);
    public static final Supplier<AttachmentType<BonusHungerData>> BONUS_HUNGER =
            ATTACHMENT_TYPES.register("bonus_hunger", () -> AttachmentType.builder(BonusHungerData::new)
                    //? if >=1.21.6 {
                    .serialize(BonusHungerData.CODEC)
                    //?} else {
                    /*.serialize(BonusHungerData.CODEC.codec())
                    *///?}
                    .copyOnDeath().build());

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }
}

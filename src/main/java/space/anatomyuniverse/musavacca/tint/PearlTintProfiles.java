package space.anatomyuniverse.musavacca.tint;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Objects;

public final class PearlTintProfiles {
    public static final Settings PORTAL_BLOCK = settings(2.0F, 0.5F, 0.62F, 0.27F, 0.86F, 1.0F);
    public static final Settings PORTAL_GLYPH = settings(0.60F, 0.30F, 0.01F, 0.35F, 0.50F, 1.85F);
    public static final Settings FIRE_BLOCK = settings(1.00F, 0.50F, 0.06F, 0.06F, 1.27F, 1.23F);
    public static final Settings PEARL_CANDLE = settings(1.00F, 0.50F, 0.00F, 0.03F, 0.95F, 1.80F);
    public static final Settings PEARL_CANDLE_CAKE = settings(1.00F, 0.50F, 0.00F, 0.03F, 0.95F, 1.80F);
    public static final Settings PEARL_CAMPFIRE = settings(2.00F, 0.50F, 0.62F, 0.27F, 0.86F, 1.00F);

    public static final Settings IMBUED_BLOCK = settings(1.0F, 0.20F, 0.76F, 0.36F, 1.22F, 1.0F).withAlgorithm(Algorithm.DYNAMIC);

    public enum Algorithm { PROCEDURAL, DYNAMIC }

    private PearlTintProfiles() {}

    public static Settings forFlame(BlockState state) {
        if (state.is(BlockTags.CAMPFIRES)) return PEARL_CAMPFIRE;
        if (state.is(BlockTags.CANDLE_CAKES)) return PEARL_CANDLE_CAKE;
        return PEARL_CANDLE;
    }

    private static Settings settings(
            float coreToTailLightness, float colorJumpiness, float colorAmountTakeOver, float vibrancyDarkening, float layerContrast,
            float grayscaleMultiplier) {
        return new Settings(coreToTailLightness, colorJumpiness, colorAmountTakeOver, vibrancyDarkening, layerContrast, grayscaleMultiplier);
    }

    public record Settings(
            float coreToTailLightness, float colorJumpiness, float colorAmountTakeOver, float vibrancyDarkening, float layerContrast,
            float grayscaleMultiplier, Algorithm algorithm) {
        public Settings(float coreToTailLightness, float colorJumpiness, float colorAmountTakeOver, float vibrancyDarkening, float layerContrast,
                        float grayscaleMultiplier) {
            this(coreToTailLightness, colorJumpiness, colorAmountTakeOver, vibrancyDarkening, layerContrast, grayscaleMultiplier, Algorithm.PROCEDURAL);
        }

        public boolean dynamic() { return algorithm == Algorithm.DYNAMIC; }

        public Settings withAlgorithm(Algorithm algorithm) {
            return new Settings(coreToTailLightness, colorJumpiness, colorAmountTakeOver, vibrancyDarkening, layerContrast, grayscaleMultiplier, algorithm);
        }

        public Settings {
            Objects.requireNonNull(algorithm);
            coreToTailLightness = Math.max(0.0F, coreToTailLightness);
            colorJumpiness = Math.max(0.0F, colorJumpiness);
            colorAmountTakeOver = clamp01(colorAmountTakeOver);
            vibrancyDarkening = clamp01(vibrancyDarkening);
            layerContrast = Math.max(0.0F, layerContrast);
            grayscaleMultiplier = Float.isFinite(grayscaleMultiplier) ? Math.max(0.0F, grayscaleMultiplier) : 1.0F;
        }
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}



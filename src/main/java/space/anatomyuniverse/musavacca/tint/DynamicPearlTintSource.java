package space.anatomyuniverse.musavacca.tint;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public final class DynamicPearlTintSource {
    private DynamicPearlTintSource() {}

    public static final class Texture {
        private final int[] rgb;
        private final double[] weights;
        private final int[] layers;
        private final int layerCount;

        private Texture(Map<Integer, Long> histogram, Map<Integer, Integer> indices, int layerCount) {
            this.rgb = histogram.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
            this.weights = new double[rgb.length];
            this.layers = new int[rgb.length];
            this.layerCount = layerCount;
            double total = histogram.values().stream().mapToDouble(Long::doubleValue).sum();
            for (int i = 0; i < rgb.length; i++) {
                weights[i] = histogram.get(rgb[i]) / total;
                layers[i] = indices.get(rgb[i]);
            }
        }

        int layerCount() { return layerCount; }
    }

    public static Texture texture(Map<Integer, Long> histogram, Map<Integer, Integer> indices, int layers) {
        return new Texture(histogram, indices, layers);
    }

    public static final class Palette {
        private final Map<Texture, int[]> colors;

        private Palette(Map<Texture, int[]> colors) { this.colors = colors; }

        public int[] colors(Texture texture) { return colors.get(texture); }
    }

    static final class HueAnchor {
        private double hue = Double.NaN;

        synchronized double hue(Sample[] samples) {
            if (Double.isNaN(hue)) hue = dominantHue(samples);
            return hue;
        }
    }

    static Palette palette(int color, Map<Texture, Double> faces, HueAnchor sourceHue) {
        Map<Texture, int[]> result = new HashMap<>();
        if (!MusavaccaTints.hasTint(color)) {
            faces.forEach((texture, area) -> {
                int[] colors = new int[texture.layerCount];
                Arrays.fill(colors, MusavaccaTints.rgb(MusavaccaTints.NO_TINT));
                result.put(texture, colors);
            });
            return new Palette(result);
        }
        Map<Integer, Double> histogram = new TreeMap<>();
        faces.forEach((texture, area) -> {
            if (!(area > 0.0) || !Double.isFinite(area)) return;
            for (int i = 0; i < texture.rgb.length; i++)
                histogram.merge(texture.rgb[i], texture.weights[i] * area, Double::sum);
        });
        if (histogram.isEmpty()) return new Palette(result);
        Sample[] samples = histogram.entrySet().stream().map(entry -> sample(entry.getKey(), entry.getValue())).toArray(Sample[]::new);
        int rgb = MusavaccaTints.rgb(color);
        double[][] mapped = recolorSamples(rgb, samples, sourceHue);
        Lab target = toOklab(rgb);
        double dark = smooth((0.51 - target.lightness()) / 0.24);
        DarkRamp[] ramp = dark > 0.0 ? darkRamp(target, samples, sourceHue, dark) : null;
        Map<Integer, Integer> sampleIndices = new HashMap<>();
        for (int i = 0; i < samples.length; i++) sampleIndices.put(samples[i].rgb(), i);
        faces.forEach((texture, area) -> {
            if (area > 0.0 && Double.isFinite(area))
                result.put(texture, texturePalette(texture, mapped, sampleIndices, ramp));
        });
        return new Palette(result);
    }

    private static int[] texturePalette(Texture texture, double[][] mapped, Map<Integer, Integer> indices, DarkRamp[] ramp) {
        double[][] sums = new double[texture.layerCount][3];
        double[] weights = new double[texture.layerCount];
        for (int i = 0; i < texture.rgb.length; i++) {
            int layer = texture.layers[i];
            double weight = texture.weights[i];
            double[] value = mapped[indices.get(texture.rgb[i])];
            weights[layer] += weight;
            for (int channel = 0; channel < 3; channel++) sums[layer][channel] += value[channel] * weight;
        }
        int[] colors = new int[texture.layerCount];
        for (int i = 0; i < colors.length; i++) {
            if (weights[i] > 0.0) colors[i] = toRgb(sums[i][0] / weights[i], sums[i][1] / weights[i], sums[i][2] / weights[i]);
        }
        if (ramp != null) applyDarkRamp(texture, colors, weights, sums, indices, ramp);
        return colors;
    }

    private record DarkRamp(Lab color, double amount) {}

    private static DarkRamp[] darkRamp(Lab target, Sample[] samples, HueAnchor sourceHue, double dark) {
        int n = samples.length;
        double total = 0.0, mean = 0.0, meanSignal = 0.0, meanSaturation = 0.0;
        double[] signal = new double[n], saturation = new double[n], scratch = new double[3];
        for (int i = 0; i < n; i++) {
            Sample s = samples[i];
            double w = s.weight();
            signal[i] = smooth((s.chroma() - 0.01) / 0.03);
            saturation[i] = s.chroma() / Math.max(chromaLimit(s.lightness(), Math.cos(s.hue()), Math.sin(s.hue()), scratch), 1.0e-8);
            total += w;
            mean += s.lightness() * w;
            meanSignal += signal[i] * w;
            meanSaturation += saturation[i] * w;
        }
        mean /= total;
        meanSignal /= total;
        meanSaturation /= total;
        double variance = 0.0, spread = 0.0;
        for (int i = 0; i < n; i++) {
            variance += samples[i].weight() * square(signal[i] - meanSignal);
            spread += samples[i].weight() * square(samples[i].lightness() - mean);
        }
        double protection = smooth(meanSignal / 0.15) * smooth((1.0 - meanSignal) / 0.15)
                * clamp(variance / total / Math.max(meanSignal * (1.0 - meanSignal), 1.0e-8), 0.0, 1.0);
        double gain = clamp(0.31 / (2.4 * Math.sqrt(spread / total) + 0.055), 0.8, 2.65);
        double c = Math.hypot(target.a(), target.b()), h = Math.atan2(target.b(), target.a());
        double relative = clamp(c / Math.max(chromaLimit(target.lightness(), Math.cos(h), Math.sin(h), scratch), 1.0e-8), 0.0, 1.0);
        double pivot = Math.max(target.lightness(), 0.18 + 0.08 * mean) + 0.055 * (mean - 0.5) + 0.025 * relative;
        double anchor = sourceHue.hue(samples);
        DarkRamp[] result = new DarkRamp[n];
        for (int i = 0; i < n; i++) {
            Sample s = samples[i];
            double affinity = 1.0 - protection * (1.0 - signal[i]);
            double delta = (s.lightness() - mean) * gain;
            double room = delta < 0.0 ? Math.max(pivot - 0.025, 0.035) : 0.24 + 0.08 * relative;
            double l = pivot + Math.signum(delta) * room * -Math.expm1(-Math.abs(delta) / room);
            double offset = Math.atan2(Math.sin(s.hue() - anchor), Math.cos(s.hue() - anchor)) * square(s.chroma()) / (square(s.chroma()) + 0.02 * 0.02);
            double hue = h + offset * (0.65 + 0.35 * protection);
            double cos = Math.cos(hue), sin = Math.sin(hue);
            double capacity = chromaLimit(l, cos, sin, scratch);
            double shape = 1.0 - 0.28 * smooth(Math.max(l - pivot, 0.0) / 0.28);
            double mod = clamp(Math.pow((saturation[i] + 0.05) / (meanSaturation + 0.05), 0.21), 0.76, 1.12);
            double chroma = Math.min(capacity * 0.99, capacity * relative * shape * mod * affinity);
            toLinearRgb(l, chroma, cos, sin, scratch);
            double amount = c > 0.0005 ? dark * (0.68 + 0.32 * smooth(mean / 0.6)) * (0.55 + 0.45 * affinity) : dark;
            result[i] = new DarkRamp(toOklab(toRgb(scratch[0], scratch[1], scratch[2])), amount);
        }
        return result;
    }

    private static void applyDarkRamp(Texture texture, int[] colors, double[] weights, double[][] sums,
                                  Map<Integer, Integer> indices, DarkRamp[] ramp) {
        Lab[] base = new Lab[colors.length];
        for (int i = 0; i < colors.length; i++) {
            base[i] = toOklab(colors[i]);
            Arrays.fill(sums[i], 0.0);
        }
        double[] scratch = new double[3];
        for (int i = 0; i < texture.rgb.length; i++) {
            int layer = texture.layers[i];
            DarkRamp r = ramp[indices.get(texture.rgb[i])];
            Lab from = base[layer], to = r.color();
            double l = from.lightness() + (to.lightness() - from.lightness()) * r.amount();
            double a = from.a() + (to.a() - from.a()) * r.amount();
            double b = from.b() + (to.b() - from.b()) * r.amount();
            double h = Math.atan2(b, a), cos = Math.cos(h), sin = Math.sin(h);
            toLinearRgb(l, Math.min(Math.hypot(a, b), chromaLimit(l, cos, sin, scratch)), cos, sin, scratch);
            for (int channel = 0; channel < 3; channel++) sums[layer][channel] += scratch[channel] * texture.weights[i];
        }
        for (int i = 0; i < colors.length; i++) {
            if (weights[i] > 0.0) colors[i] = toRgb(sums[i][0] / weights[i], sums[i][1] / weights[i], sums[i][2] / weights[i]);
        }
    }

    private record Lab(double lightness, double a, double b) {}
    private record Cusp(double lightness, double chroma) {}
    private record Sample(int rgb, double weight, double lightness, double chroma, double hue) {}

    private static Sample sample(int rgb, double weight) {
        Lab lab = toOklab(rgb);
        double c = Math.hypot(lab.a(), lab.b()), h = Math.atan2(lab.b(), lab.a());
        return new Sample(rgb, weight, lab.lightness(), c, h);
    }

    private static double[][] recolorSamples(int color, Sample[] samples, HueAnchor sourceHue) {
        int n = samples.length;
        Lab target = toOklab(color);
        double targetC = Math.hypot(target.a(), target.b());
        double targetH = Math.atan2(target.b(), target.a());
        double maximum = Math.max((color >>> 16) & 255, Math.max((color >>> 8) & 255, color & 255)) / 255.0;
        double exposure = 0.35 + 0.65 * Math.cbrt(srgbToLinear(maximum));
        double[][] result = new double[n][3];
        if (targetC < 0.0005) {
            for (int i = 0; i < n; i++) toLinearRgb(exposure * samples[i].lightness(), 0.0, 1.0, 0.0, result[i]);
            return result;
        }
        double anchor = sourceHue.hue(samples);
        double strength = clamp(targetC / Math.max(gamutCusp(targetH).chroma(), 1.0e-8), 0.0, 1.0);
        double total = 0.0, meanSignal = 0.0, meanSaturation = 0.0, meanL = 0.0, meanL2 = 0.0, hx = 0.0, hy = 0.0;
        double[] signal = new double[n], saturation = new double[n];
        double[] scratch = new double[3];
        for (int i = 0; i < n; i++) {
            Sample sample = samples[i];
            signal[i] = smooth((sample.chroma() - 0.01) / 0.03);
            saturation[i] = sample.chroma() / Math.max(chromaLimit(sample.lightness(), Math.cos(sample.hue()), Math.sin(sample.hue()), scratch), 1.0e-8);
            total += sample.weight();
            meanSignal += signal[i] * sample.weight();
            meanSaturation += saturation[i] * sample.weight();
            meanL += sample.lightness() * sample.weight();
            meanL2 += square(sample.lightness()) * sample.weight();
            hx += signal[i] * sample.weight() * Math.cos(sample.hue());
            hy += signal[i] * sample.weight() * Math.sin(sample.hue());
        }
        meanSignal /= total;
        meanSaturation /= total;
        meanL /= total;
        double spread = Math.sqrt(Math.max(0.0, meanL2 / total - square(meanL)));
        double coherence = clamp(Math.hypot(hx, hy) / Math.max(meanSignal * total, 1e-8), 0.0, 1.0);
        coherence = 1.0 - smooth(meanSignal / 0.15) * (1.0 - coherence);
        double adapt = smooth((meanL - 0.36) / 0.49) * (1.0 - 0.83 * smooth((spread - 0.055) / 0.22)) * (0.25 + 0.75 * coherence);
        double relative = clamp(targetC / Math.max(chromaLimit(target.lightness(), Math.cos(targetH), Math.sin(targetH), scratch), 1e-8), 0.0, 1.0);
        double variance = 0.0;
        for (int i = 0; i < n; i++) variance += samples[i].weight() * square(signal[i] - meanSignal);
        double protection = smooth(meanSignal / 0.15) * smooth((1.0 - meanSignal) / 0.15)
                * clamp(variance / total / Math.max(meanSignal * (1.0 - meanSignal), 1.0e-10), 0.0, 1.0);
        protection *= 1.0 - 0.76 * adapt;
        double[] lightness = new double[n], hue = new double[n], body = new double[n];
        double[] affinity = new double[n], weights = new double[n];
        double rho = 0.75 * exposure;
        double min = 1.0, max = 0.0, bodyL = 0.0, bodyWeight = 0.0;
        for (int i = 0; i < n; i++) {
            Sample sample = samples[i];
            double l = sample.lightness(), c = sample.chroma();
            Cusp sourceCusp = gamutCusp(sample.hue());
            double delta = Math.atan2(Math.sin(sample.hue() - anchor), Math.cos(sample.hue() - anchor));
            hue[i] = targetH + delta * c * c / (c * c + 0.02 * 0.02) * (1.0 - 0.38 * adapt);
            affinity[i] = 1.0 - protection + protection * signal[i];
            body[i] = clamp(Math.min(c / Math.max(sourceCusp.chroma(), 1.0e-8),
                    Math.min(l / Math.max(sourceCusp.lightness(), 1.0e-8), (1.0 - l) / Math.max(1.0 - sourceCusp.lightness(), 1.0e-8))), 0.0, 1.0);
            lightness[i] = exposure * (l + (gamutCusp(hue[i]).lightness() - sourceCusp.lightness()) * body[i] * strength * affinity[i]) - rho * l;
            weights[i] = sample.weight() * (1.0 + 4.0 * protection * (1.0 - affinity[i]));
            double w = sample.weight() * affinity[i];
            bodyL += (lightness[i] + rho * l) * w;
            bodyWeight += w;
            min = Math.min(min, l);
            max = Math.max(max, l);
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, Comparator.<Integer>comparingDouble(i -> samples[i].lightness()).thenComparingInt(i -> samples[i].rgb()));
        double shift = (target.lightness() - bodyL / Math.max(bodyWeight, 1e-8)) * (0.82 * adapt);
        for (int i = 0; i < n; i++) lightness[i] += shift * affinity[i];
        preserveLightnessOrder(lightness, weights, order);
        for (int i = 0; i < n; i++) {
            double l = clamp(lightness[i], -rho * min, exposure - rho * max) + rho * samples[i].lightness();
            double cos = Math.cos(hue[i]), sin = Math.sin(hue[i]);
            double capacity = chromaLimit(l, cos, sin, scratch);
            double modulation = Math.sqrt((saturation[i] + 0.05) / (meanSaturation + 0.05));
            double colorStrength = strength + (relative - strength) * (0.12 + 0.65 * adapt);
            double chroma = Math.min(Math.max((0.90 + 0.08 * adapt) * colorStrength * capacity * modulation, body[i] * targetC) * affinity[i], 0.99 * capacity);
            toLinearRgb(l, chroma, cos, sin, result[i]);
        }
        return result;
    }

    private static double dominantHue(Sample[] samples) {
        int best = 0;
        double largest = -1.0;
        for (int i = 0; i < samples.length; i++) {
            double density = 0.0;
            for (Sample other : samples)
                density += other.weight() * square(other.chroma()) * Math.exp(8.0 * (Math.cos(samples[i].hue() - other.hue()) - 1.0));
            if (density > largest) { largest = density; best = i; }
        }
        double x = 0.0, y = 0.0;
        for (Sample sample : samples) {
            double weight = sample.weight() * square(sample.chroma()) * Math.exp(8.0 * (Math.cos(sample.hue() - samples[best].hue()) - 1.0));
            x += weight * Math.cos(sample.hue());
            y += weight * Math.sin(sample.hue());
        }
        return Math.atan2(y, x);
    }

    private static void preserveLightnessOrder(double[] values, double[] weights, Integer[] order) {
        int n = values.length, count = 0;
        int[] starts = new int[n];
        double[] sums = new double[n], totals = new double[n];
        for (int i = 0; i < n; i++) {
            int index = order[i];
            starts[count] = i;
            sums[count] = values[index] * weights[index];
            totals[count++] = weights[index];
            while (count > 1 && sums[count - 2] / totals[count - 2] > sums[count - 1] / totals[count - 1]) {
                sums[count - 2] += sums[count - 1];
                totals[count - 2] += totals[count - 1];
                count--;
            }
        }
        for (int block = 0; block < count; block++) {
            int end = block + 1 == count ? n : starts[block + 1];
            double value = sums[block] / totals[block];
            for (int i = starts[block]; i < end; i++) values[order[i]] = value;
        }
    }

    private static Cusp gamutCusp(double hue) {
        double cos = Math.cos(hue), sin = Math.sin(hue), low = 0.0, high = 1.0;
        double[] rgb = new double[3];
        for (int i = 0; i < 36; i++) {
            double mid = (low + high) * 0.5;
            toLinearRgb(1.0, mid, cos, sin, rgb);
            if (Math.min(rgb[0], Math.min(rgb[1], rgb[2])) >= -1.0e-12) low = mid;
            else high = mid;
        }
        toLinearRgb(1.0, low, cos, sin, rgb);
        double l = Math.cbrt(1.0 / Math.max(rgb[0], Math.max(rgb[1], rgb[2])));
        return new Cusp(l, l * low);
    }

    private static double chromaLimit(double l, double cos, double sin, double[] rgb) {
        double low = 0.0, high = 0.5;
        for (int i = 0; i < 24; i++) {
            double mid = (low + high) * 0.5;
            toLinearRgb(l, mid, cos, sin, rgb);
            if (Math.min(rgb[0], Math.min(rgb[1], rgb[2])) >= -1.0e-8
                    && Math.max(rgb[0], Math.max(rgb[1], rgb[2])) <= 1.0 + 1.0e-8) low = mid;
            else high = mid;
        }
        return low;
    }

    private static Lab toOklab(int rgb) {
        double r = srgbToLinear(((rgb >>> 16) & 255) / 255.0), g = srgbToLinear(((rgb >>> 8) & 255) / 255.0), b = srgbToLinear((rgb & 255) / 255.0);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new Lab(0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s);
    }

    private static void toLinearRgb(double l, double c, double cos, double sin, double[] rgb) {
        double a = c * cos, b = c * sin;
        double ll = cube(l + 0.3963377774 * a + 0.2158037573 * b);
        double mm = cube(l - 0.1055613458 * a - 0.0638541728 * b);
        double ss = cube(l - 0.0894841775 * a - 1.2914855480 * b);
        rgb[0] = 4.0767416621 * ll - 3.3077115913 * mm + 0.2309699292 * ss;
        rgb[1] = -1.2684380046 * ll + 2.6097574011 * mm - 0.3413193965 * ss;
        rgb[2] = -0.0041960863 * ll - 0.7034186147 * mm + 1.7076147010 * ss;
    }

    private static int toRgb(double r, double g, double b) { return encodeChannel(r) << 16 | encodeChannel(g) << 8 | encodeChannel(b); }

    private static int encodeChannel(double linear) {
        double value = clamp(linear, 0.0, 1.0);
        double srgb = value <= 0.0031308 ? 12.92 * value : 1.055 * Math.pow(value, 1.0 / 2.4) - 0.055;
        return (int) Math.rint(srgb * 255.0);
    }

    private static double srgbToLinear(double value) { return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4); }
    private static double square(double value) { return value * value; }
    private static double cube(double value) { return value * value * value; }
    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private static double smooth(double value) { value = clamp(value, 0.0, 1.0); return value * value * (3.0 - 2.0 * value); }
}

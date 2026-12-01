package com.doncoelho.mysticalclochedseeds.tier;

/** Pure arithmetic for intensive cultivation; independent of the game registries. */
public final class RegularCropCalculator {
    private RegularCropCalculator() {}

    public static int batchMultiplier(int tier, int increasePerTier) {
        if (tier < 0 || tier > 6 || increasePerTier < 1 || increasePerTier > 3) {
            throw new IllegalArgumentException("Invalid farmland tier or batch increase");
        }
        return 1 + tier * increasePerTier;
    }

    public static int growthTime(int baseTime, int tier, int increasePerTier, double efficiencyPerTier) {
        if (baseTime < 1 || !Double.isFinite(efficiencyPerTier)
                || efficiencyPerTier < 0 || efficiencyPerTier > 0.20) {
            throw new IllegalArgumentException("Invalid growth time or efficiency");
        }
        long time = Math.round(baseTime * (double) batchMultiplier(tier, increasePerTier)
                / (1.0 + tier * efficiencyPerTier));
        return Math.toIntExact(Math.max(1L, time));
    }

    /** Preserves expected output, not the original distribution of independent rolls. */
    public static Output expectedOutput(int count, float chance, int batch) {
        if (count < 1 || batch < 1 || !Float.isFinite(chance) || chance < 0 || chance > 1) {
            throw new IllegalArgumentException("Invalid output definition");
        }
        double expected = (double) count * chance * batch;
        int guaranteed = Math.toIntExact((long) Math.floor(expected));
        float extraChance = (float) (expected - guaranteed);
        // Float rounding can turn a fractional chance into a guaranteed drop.
        if (extraChance == 1.0f) {
            guaranteed = Math.addExact(guaranteed, 1);
            extraChance = 0.0f;
        }
        return new Output(guaranteed, extraChance);
    }

    public record Output(int guaranteed, float extraChance) {}
}

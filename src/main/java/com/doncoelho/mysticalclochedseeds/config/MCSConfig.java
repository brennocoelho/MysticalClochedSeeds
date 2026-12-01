package com.doncoelho.mysticalclochedseeds.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MCSConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue BASE_GROWTH_TIME;

    public static final ModConfigSpec.DoubleValue
            SAME_TIER_SEED_CHANCE;

    public static final ModConfigSpec.DoubleValue
            OTHER_TIER_SEED_CHANCE;

    public static final ModConfigSpec.DoubleValue
            FERTILIZED_ESSENCE_CHANCE;

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING;

    public static final ModConfigSpec.BooleanValue OVERRIDE_ESSENCE_DROPS;

    public static final ModConfigSpec.BooleanValue ENABLE_REGULAR_CROPS;
    public static final ModConfigSpec.IntValue BATCH_MULTIPLIER_PER_TIER;
    public static final ModConfigSpec.DoubleValue EFFICIENCY_BONUS_PER_TIER;

    public static final ModConfigSpec.IntValue[] ESSENCE_DROPS_BY_TIER =
            new ModConfigSpec.IntValue[6];



    static {
        ModConfigSpec.Builder builder =
                new ModConfigSpec.Builder();

        builder.push("cloche");

        BASE_GROWTH_TIME = builder
                .comment("Base recipe growth time in ticks.")
                .defineInRange(
                        "baseGrowthTime",
                        1200,
                        1,
                        72000
                );

        SAME_TIER_SEED_CHANCE = builder
                .comment(
                        "Secondary seed chance when crop and " +
                                "farmland tiers match. Range: 0.0 to 1.0."
                )
                .defineInRange(
                        "sameTierSeedChance",
                        0.20,
                        0.0,
                        1.0
                );

        OTHER_TIER_SEED_CHANCE = builder
                .comment(
                        "Secondary seed chance on a different " +
                                "Essence Farmland tier."
                )
                .defineInRange(
                        "otherTierSeedChance",
                        0.10,
                        0.0,
                        1.0
                );

        FERTILIZED_ESSENCE_CHANCE = builder
                .comment(
                        "Chance to produce Fertilized Essence " +
                                "per completed recipe cycle."
                )
                .defineInRange(
                        "fertilizedEssenceChance",
                        0.10,
                        0.0,
                        1.0
                );

        builder.pop(); // cloche


        builder.push("diagnostics");

        DEBUG_LOGGING = builder
                .comment(
                        "Enables automatic recipe diagnostics at server startup",
                        "and datapack reload. Manual /mcsdebug remains available."
                )
                .define("debugLogging", false);


        builder.pop(); // diagnostics


        builder.push("essenceOutputs");

        OVERRIDE_ESSENCE_DROPS = builder
                .comment(
                        "Override essence amounts in MCS Cloche recipes.",
                        "True: use the amounts defined below.",
                        "False: preserve essence amounts loaded from datapacks.",
                        "Seed and Fertilized Essence chances are configured separately."
                )
                .define("overrideEssenceDrops", true);

        for (int tier = 1; tier <= 6; tier++) {
            ESSENCE_DROPS_BY_TIER[tier - 1] = builder
                    .comment("Base essence output for crops of tier " + tier)
                    .defineInRange("tier" + tier, 1, 1, 16);
        }

        builder.pop();

        builder.push("regularCrops");
        ENABLE_REGULAR_CROPS = builder
                .comment("Enable intensive cultivation of supported IE crops on Essence Farmlands.")
                .define("enableEssenceFarmlandCompatibility", true);
        BATCH_MULTIPLIER_PER_TIER = builder
                .comment("Additional original harvests per farmland tier. Batch = 1 + tier * value.")
                .defineInRange("batchMultiplierPerTier", 1, 1, 3);
        EFFICIENCY_BONUS_PER_TIER = builder
                .comment("Linear throughput bonus per tier. Time = original time * batch / (1 + tier * value).")
                .defineInRange("efficiencyBonusPerTier", 0.10, 0.0, 0.20);
        builder.pop();

        SPEC = builder.build();
    }

    private MCSConfig() {
    }
}

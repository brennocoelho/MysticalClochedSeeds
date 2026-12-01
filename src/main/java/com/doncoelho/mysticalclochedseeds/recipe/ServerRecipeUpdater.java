
package com.doncoelho.mysticalclochedseeds.recipe;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import blusunrize.immersiveengineering.api.crafting.StackWithChance;

import com.blakebr0.mysticalagriculture.api.MysticalAgricultureAPI;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.config.ModConfigs;

import com.doncoelho.mysticalclochedseeds.MysticalClochedSeeds;
import com.doncoelho.mysticalclochedseeds.config.MCSConfig;
import com.doncoelho.mysticalclochedseeds.tier.ClocheCalculator;
import com.doncoelho.mysticalclochedseeds.tier.TierHelper;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ServerRecipeUpdater {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String PREFIX = "cloche_";
    private static final String SEPARATOR = "_from_";

    private static final ResourceLocation FERTILIZED_ESSENCE_ID =
            ResourceLocation.fromNamespaceAndPath(
                    "mysticalagriculture",
                    "fertilized_essence"
            );

    private static final ResourceLocation INFERIUM_CROP_ID =
            ResourceLocation.fromNamespaceAndPath(
                    "mysticalagriculture",
                    "inferium"
            );

    private ServerRecipeUpdater() {
    }

    public static void apply(MinecraftServer server) {

        var manager = server.getRecipeManager();

        int baseTime = MCSConfig.BASE_GROWTH_TIME.get();

        boolean overrideEssenceDrops =
                MCSConfig.OVERRIDE_ESSENCE_DROPS.get();

        float sameTierSeedChance =
                MCSConfig.SAME_TIER_SEED_CHANCE.get().floatValue();

        float otherTierSeedChance =
                MCSConfig.OTHER_TIER_SEED_CHANCE.get().floatValue();

        float fertilizedChance =
                MCSConfig.FERTILIZED_ESSENCE_CHANCE.get().floatValue();

        boolean secondarySeedsEnabled =
                ModConfigs.SECONDARY_SEED_DROPS.get();

        Item fertilizedItem = BuiltInRegistries.ITEM
                .getOptional(FERTILIZED_ESSENCE_ID)
                .orElse(Items.AIR);

        // Index loaded crops only once.
        Map<String, Crop> cropsByName = new HashMap<>();

        for (Crop crop : MysticalAgricultureAPI
                .getCropRegistry()
                .getCrops()) {

            if (crop == null
                    || !crop.isEnabled()
                    || crop.getTier() == null
                    || crop.getSeedsItem() == null) {
                continue;
            }

            cropsByName.put(crop.getName(), crop);
        }

        List<RecipeHolder<?>> recipes =
                new ArrayList<>(manager.getRecipes());

        int updated = 0;
        int skipped = 0;

        for (int i = 0; i < recipes.size(); i++) {

            RecipeHolder<?> holder = recipes.get(i);

            if (!holder.id().getNamespace().equals(
                    MysticalClochedSeeds.MODID)) {
                continue;
            }

            if (!(holder.value() instanceof ClocheRecipe original)) {
                continue;
            }

            String path = holder.id().getPath();

            if (!path.startsWith(PREFIX)) {
                continue;
            }

            RecipeInfo info = resolveRecipe(
                    path,
                    cropsByName
            );

            if (info == null
                    || !original.seed.test(
                    new ItemStack(info.crop().getSeedsItem()))) {
                skipped++;
                continue;
            }

            Crop crop = info.crop();

            Item seedItem = crop.getSeedsItem();

            int seedTier = TierHelper.getTierValue(crop.getTier());
            int farmlandTier = info.farmlandTier();

            // Deterministic calculation: never scale an already
            // modified recipe's time.
            int newTime = ClocheCalculator.calculateTime(
                    seedTier,
                    farmlandTier,
                    baseTime
            );

            Item essenceItem = crop.getEssenceItem();

            List<StackWithChance> outputs =
                    new ArrayList<>(original.outputs.size() + 2);

            boolean shouldOverrideEssence =
                    overrideEssenceDrops
                            && essenceItem != null
                            && essenceItem != Items.AIR
                            && seedTier >= 1
                            && seedTier <= MCSConfig.ESSENCE_DROPS_BY_TIER.length;

            // Rebuild the primary essence output when enabled.
            if (shouldOverrideEssence) {

                int baseEssenceAmount =
                        MCSConfig.ESSENCE_DROPS_BY_TIER[seedTier - 1].get();

                if (INFERIUM_CROP_ID.equals(crop.getId())) {

                    ClocheCalculator.InferiumOutput result =
                            ClocheCalculator.calculateInferiumOutput(
                                    seedTier,
                                    farmlandTier,
                                    baseEssenceAmount
                            );

                    outputs.add(new StackWithChance(
                            new ItemStack(essenceItem, result.guaranteed()),
                            1.0f
                    ));

                    if (result.extraChance() > 0.0f) {
                        outputs.add(new StackWithChance(
                                new ItemStack(essenceItem, 1),
                                result.extraChance()
                        ));
                    }

                } else {

                    outputs.add(new StackWithChance(
                            new ItemStack(essenceItem, baseEssenceAmount),
                            1.0f
                    ));
                }
            }

            // Preserve unmanaged outputs from the original recipe.
            for (StackWithChance output : original.outputs) {

                ItemStack stack = output.stack().get();

                if (stack.is(seedItem)) {
                    continue;
                }

                if (fertilizedItem != Items.AIR
                        && stack.is(fertilizedItem)) {
                    continue;
                }

                if (shouldOverrideEssence && stack.is(essenceItem)) {
                    continue;
                }

                outputs.add(output);
            }

            // Tier 6 crops and vanilla farmland must never
            // generate secondary seeds.
            float seedChance = 0.0f;

            if (secondarySeedsEnabled
                    && seedTier != TierHelper.AGRADDITIONS_TIER
                    && farmlandTier != TierHelper.VANILLA_TIER) {

                seedChance = farmlandTier == seedTier
                        ? sameTierSeedChance
                        : otherTierSeedChance;
            }

            if (seedChance > 0.0f) {
                outputs.add(new StackWithChance(
                        new ItemStack(seedItem),
                        seedChance
                ));
            }

            if (fertilizedItem != Items.AIR
                    && fertilizedChance > 0.0f) {

                outputs.add(new StackWithChance(
                        new ItemStack(fertilizedItem),
                        fertilizedChance
                ));
            }

            ClocheRecipe rebuilt = new ClocheRecipe(
                    outputs,
                    original.seed,
                    original.soil,
                    newTime,
                    original.requiredFluid,
                    original.renderFunction
            );

            recipes.set(
                    i,
                    new RecipeHolder<>(holder.id(), rebuilt)
            );

            updated++;
        }

        boolean regularChanged = RegularCropRecipes.rebuild(recipes);
        if (updated > 0 || regularChanged) {
            manager.replaceRecipes(recipes);
        }

        LOGGER.info(
                "[MCS] Recipe balance applied: updated={} | skipped={} | "
                        + "baseTime={} | sameTierSeedChance={} | "
                        + "otherTierSeedChance={} | fertilizedChance={} | "
                        + "secondarySeedsEnabled={}",
                updated,
                skipped,
                baseTime,
                sameTierSeedChance,
                otherTierSeedChance,
                fertilizedChance,
                secondarySeedsEnabled
        );
    }

    private static RecipeInfo resolveRecipe(
            String path,
            Map<String, Crop> cropsByName
    ) {

        int separator = path.lastIndexOf(SEPARATOR);

        if (!path.startsWith(PREFIX)
                || separator <= PREFIX.length()) {
            return null;
        }

        String cropName = path.substring(
                PREFIX.length(),
                separator
        );

        String soilName = path.substring(
                separator + SEPARATOR.length()
        );

        Crop crop = cropsByName.get(cropName);

        if (crop == null) {
            return null;
        }

        int seedTier = TierHelper.getTierValue(crop.getTier());

        int farmlandTier = switch (soilName) {
            case "vanilla" -> 0;
            case "inferium" -> 1;
            case "prudentium" -> 2;
            case "tertium" -> 3;
            case "imperium" -> 4;
            case "supremium" -> 5;
            case "insanium" -> 6;
            default -> -1;
        };

        // Specialized Tier 6 Cruxed Farmland recipes.
        if (farmlandTier < 0
                && seedTier == TierHelper.AGRADDITIONS_TIER
                && soilName.equals(cropName + "_cruxed")) {

            farmlandTier = TierHelper.AGRADDITIONS_TIER;
        }

        if (farmlandTier < 0) {
            return null;
        }

        return new RecipeInfo(crop, farmlandTier);
    }

    private record RecipeInfo(
            Crop crop,
            int farmlandTier
    ) {
    }
}

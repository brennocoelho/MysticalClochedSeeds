package com.doncoelho.mysticalclochedseeds.recipe;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import com.blakebr0.mysticalagriculture.api.MysticalAgricultureAPI;
import com.blakebr0.mysticalagriculture.config.ModConfigs;
import com.doncoelho.mysticalclochedseeds.MysticalClochedSeeds;
import com.doncoelho.mysticalclochedseeds.config.MCSConfig;
import com.doncoelho.mysticalclochedseeds.tier.TierHelper;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Read-only diagnostics over the server's currently loaded Cloche recipes. */
public final class RecipeCatalogDiagnostics {
    private static final Logger LOGGER = LogUtils.getLogger();

    private RecipeCatalogDiagnostics() {}

    public static List<ResourceLocation> recipeIds(MinecraftServer server) {
        return recipes(server).stream().map(RecipeHolder::id).toList();
    }

    public static int dumpSummary(MinecraftServer server) {
        String stage = "MANUAL-RECIPES";
        RecipeDiagnostics.logConfig(stage);
        LOGGER.info("[MCS-DIAG][{}] sameTierSeedChance={} | otherTierSeedChance={} | fertilizedChance={} | secondarySeedsEnabled={}",
                stage, MCSConfig.SAME_TIER_SEED_CHANCE.get(), MCSConfig.OTHER_TIER_SEED_CHANCE.get(),
                MCSConfig.FERTILIZED_ESSENCE_CHANCE.get(), ModConfigs.SECONDARY_SEED_DROPS.get());
        var all = recipes(server);
        var crops = cropSeeds();
        Map<String, Integer> byNamespace = new TreeMap<>();
        Map<Integer, Integer> byTier = new TreeMap<>();
        int mcs = 0, regular = 0, unknown = 0, mixed = 0;
        for (var holder : all) {
            byNamespace.merge(holder.id().getNamespace(), 1, Integer::sum);
            if (!isMcs(holder)) continue;
            mcs++;
            if (RegularCropRecipes.isRegular(holder.id())) {
                regular++;
                continue;
            }
            Set<Integer> tiers = tiers(recipe(holder), crops);
            if (tiers.isEmpty()) unknown++;
            else if (tiers.size() > 1) mixed++;
            else byTier.merge(tiers.iterator().next(), 1, Integer::sum);
        }
        LOGGER.info("[MCS-DIAG][{}] Cloche recipes: total={} | mcs={} | external={}",
                stage, all.size(), mcs, all.size() - mcs);
        byNamespace.forEach((namespace, count) -> LOGGER.info(
                "[MCS-DIAG][{}] Namespace: {} recipes={}", stage, namespace, count));
        for (int tier = 1; tier <= 6; tier++) {
            LOGGER.info("[MCS-DIAG][{}] Crop tier={} | recipes={} | configuredBaseEssence={}",
                    stage, tier, byTier.getOrDefault(tier, 0), MCSConfig.ESSENCE_DROPS_BY_TIER[tier - 1].get());
        }
        LOGGER.info("[MCS-DIAG][{}] Regular crop recipes={}", stage, regular);
        LOGGER.info("[MCS-DIAG][{}] Unclassified recipes={} | multiTierRecipes={}", stage, unknown, mixed);
        return mcs;
    }

    public static boolean dumpOne(MinecraftServer server, ResourceLocation id) {
        String stage = "MANUAL-RECIPE";
        RecipeDiagnostics.logConfig(stage);
        var holder = server.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof ClocheRecipe)) {
            LOGGER.warn("[MCS-DIAG][{}] No Cloche recipe with id {}", stage, id);
            return false;
        }
        dumpRecipe(stage, holder, cropSeeds());
        return true;
    }

    public static int dumpTier(MinecraftServer server, int tier) {
        String stage = "MANUAL-RECIPES-TIER";
        RecipeDiagnostics.logConfig(stage);
        var crops = cropSeeds();
        int count = 0;
        for (var holder : recipes(server)) {
            if (!isMcs(holder) || RegularCropRecipes.isRegular(holder.id())
                    || !tiers(recipe(holder), crops).contains(tier)) continue;
            dumpRecipe(stage, holder, crops);
            count++;
        }
        LOGGER.info("[MCS-DIAG][{}] Crop tier={} | recipesLogged={}", stage, tier, count);
        return count;
    }

    public static int dumpRegular(MinecraftServer server) {
        String stage = "MANUAL-RECIPES-REGULAR";
        RecipeDiagnostics.logConfig(stage);
        var crops = cropSeeds();
        int count = 0;
        for (var holder : recipes(server)) {
            if (!RegularCropRecipes.isRegular(holder.id())) continue;
            dumpRecipe(stage, holder, crops);
            count++;
        }
        LOGGER.info("[MCS-DIAG][{}] Regular recipes logged={}", stage, count);
        return count;
    }

    public static int dumpAll(MinecraftServer server) {
        String stage = "MANUAL-RECIPES-ALL";
        RecipeDiagnostics.logConfig(stage);
        var crops = cropSeeds();
        int count = 0;
        for (var holder : recipes(server)) {
            if (!isMcs(holder)) continue;
            dumpRecipe(stage, holder, crops);
            count++;
        }
        LOGGER.info("[MCS-DIAG][{}] MCS recipes logged={}", stage, count);
        return count;
    }

    /**
     * Finds actual matching example inputs for pairs involving an MCS recipe.
     * Ingredient examples are not a proof of exhaustiveness for custom predicates.
     * Does not mutate the recipe manager or attempt to select a winner.
     */
    public static int dumpConflicts(MinecraftServer server) {
        String stage = "MANUAL-RECIPES-CONFLICTS";
        var all = recipes(server);
        int pairs = 0, mcs = 0, withoutExamples = 0;
        for (var left : all) {
            if (!isMcs(left)) continue;
            mcs++;
            var a = recipe(left);
            var seeds = a.seed.getItems();
            var soils = a.soil.getItems();
            var fluids = a.requiredFluid.getStacks();
            if (seeds.length == 0 || soils.length == 0 || fluids.length == 0) {
                withoutExamples++;
            }
            for (var right : all) {
                if (left.id().equals(right.id())) continue;
                // Test both sets of MCS examples where necessary, but log each pair once.
                boolean bothMcs = isMcs(right);
                if (bothMcs && left.id().compareTo(right.id()) > 0) continue;
                boolean overlap = logOverlap(stage, left, right, seeds, soils, fluids);
                if (!overlap && bothMcs) {
                    var b = recipe(right);
                    overlap = logOverlap(stage, right, left, b.seed.getItems(),
                            b.soil.getItems(), b.requiredFluid.getStacks());
                }
                if (overlap) pairs++;
            }
        }
        LOGGER.info("[MCS-DIAG][{}] MCS recipes scanned={} | totalClocheRecipes={} | overlappingPairs={} | MCSWithoutExamples={}",
                stage, mcs, all.size(), pairs, withoutExamples);
        LOGGER.info("[MCS-DIAG][{}] Checked MCS ingredient examples only; custom predicates may have additional overlaps.", stage);
        return pairs;
    }

    private static boolean logOverlap(String stage, RecipeHolder<?> left, RecipeHolder<?> right,
                                      ItemStack[] seeds, ItemStack[] soils,
                                      net.neoforged.neoforge.fluids.FluidStack[] fluids) {
        var a = recipe(left);
        var b = recipe(right);
        for (var seed : seeds) {
            if (seed.isEmpty() || !a.seed.test(seed) || !b.seed.test(seed)) continue;
            for (var soil : soils) {
                if (soil.isEmpty() || !a.soil.test(soil) || !b.soil.test(soil)) continue;
                for (var fluid : fluids) {
                    if (fluid.isEmpty() || !a.matches(seed, soil, fluid) || !b.matches(seed, soil, fluid)) continue;
                    LOGGER.warn("[MCS-DIAG][{}] Overlap: {} <-> {} | seed={} | soil={} | fluid={}",
                            stage, left.id(), right.id(), seed, soil, fluid);
                    return true;
                }
            }
        }
        return false;
    }

    private static void dumpRecipe(String stage, RecipeHolder<?> holder, List<CropSeed> crops) {
        var recipe = recipe(holder);
        LOGGER.info("[MCS-DIAG][{}] Recipe: id={} | cropTiers={} | declaredTime={} | seed={} | soil={} | fluid={}",
                stage, holder.id(), RegularCropRecipes.isRegular(holder.id()) ? "REGULAR" : tiers(recipe, crops), recipe.time,
                Arrays.toString(recipe.seed.getItems()), Arrays.toString(recipe.soil.getItems()),
                Arrays.toString(recipe.requiredFluid.getStacks()));
        RecipeDiagnostics.logOutputs(stage, recipe);
    }

    private static List<RecipeHolder<?>> recipes(MinecraftServer server) {
        return RecipeDiagnostics.clocheRecipes(server).stream()
                .sorted(Comparator.comparing(holder -> holder.id().toString())).toList();
    }

    private static boolean isMcs(RecipeHolder<?> holder) {
        return MysticalClochedSeeds.MODID.equals(holder.id().getNamespace());
    }

    private static ClocheRecipe recipe(RecipeHolder<?> holder) {
        return (ClocheRecipe) holder.value();
    }

    private static List<CropSeed> cropSeeds() {
        List<CropSeed> result = new ArrayList<>();
        for (var crop : MysticalAgricultureAPI.getCropRegistry().getCrops()) {
            if (crop == null || !crop.isEnabled() || crop.getTier() == null
                    || crop.getSeedsItem() == null || crop.getSeedsItem() == Items.AIR) continue;
            int tier = TierHelper.getTierValue(crop.getTier());
            if (tier >= 1 && tier <= 6) result.add(new CropSeed(new ItemStack(crop.getSeedsItem()), tier));
        }
        return result;
    }

    private static Set<Integer> tiers(ClocheRecipe recipe, List<CropSeed> crops) {
        Set<Integer> tiers = new TreeSet<>();
        for (var crop : crops) {
            if (recipe.seed.test(crop.seed())) tiers.add(crop.tier());
        }
        return tiers;
    }

    private record CropSeed(ItemStack seed, int tier) {}
}

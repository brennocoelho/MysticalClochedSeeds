package com.doncoelho.mysticalclochedseeds.recipe;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import com.blakebr0.mysticalagriculture.api.MysticalAgricultureAPI;
import blusunrize.immersiveengineering.common.blocks.metal.ClocheBlockEntity;

import com.doncoelho.mysticalclochedseeds.MysticalClochedSeeds;
import com.doncoelho.mysticalclochedseeds.config.MCSConfig;
import com.doncoelho.mysticalclochedseeds.crux.CruxedFarmlandBlock;
import com.doncoelho.mysticalclochedseeds.tier.TierHelper;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.slf4j.Logger;

import java.util.List;

public final class RecipeDiagnostics {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final ResourceLocation SAMPLE_ID =
            ResourceLocation.fromNamespaceAndPath(
                    MysticalClochedSeeds.MODID,
                    "cloche_inferium_from_inferium"
            );

    private RecipeDiagnostics() {}

    public static boolean dump(
            MinecraftServer server,
            ServerLevel level,
            BlockPos position,
            String stage
    ) {
        logConfig(stage);

        if (position == null) {
            var manager = server.getRecipeManager();
            long count = manager.getRecipes().stream()
                    .filter(holder -> holder.id().getNamespace().equals(
                            MysticalClochedSeeds.MODID
                    ) && holder.value() instanceof ClocheRecipe)
                    .count();

            LOGGER.info("[MCS-DIAG][{}] Loaded MCS Cloche recipes={}",
                    stage, count);

            var sample = manager.byKey(SAMPLE_ID).orElse(null);
            if (sample != null && sample.value() instanceof ClocheRecipe recipe) {
                LOGGER.info("[MCS-DIAG][{}] Sample: id={} time={} ref={}",
                        stage, sample.id(), recipe.time, ref(recipe));
                logOutputs(stage, recipe);
            }
            return true;
        }

        if (!(level.getBlockEntity(position) instanceof ClocheBlockEntity cloche)) {
            LOGGER.warn("[MCS-DIAG][{}] No Garden Cloche at {}", stage, position);
            return false;
        }

        ClocheBlockEntity master = cloche.master();
        if (master == null || master.isRemoved()) {
            LOGGER.warn("[MCS-DIAG][{}] Could not resolve Cloche master at {}",
                    stage, position);
            return false;
        }

        dumpCloche(master, stage, clocheRecipes(server));
        return true;
    }

    /** Returns -1 if the chunk is not loaded, otherwise the number inspected. */
    public static int dumpChunk(ServerLevel level, ChunkPos pos, String stage) {
        var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) {
            LOGGER.warn("[MCS-DIAG][{}] Chunk {} is not loaded", stage, pos);
            return -1;
        }

        logConfig(stage);
        LOGGER.info("[MCS-DIAG][{}] Dimension={} chunk={}",
                stage, level.dimension().location(), pos);

        // The IE Cloche is vertical; only its master owns the inventory.
        var cloches = chunk.getBlockEntities().values().stream()
                .filter(be -> be instanceof ClocheBlockEntity)
                .map(be -> (ClocheBlockEntity) be)
                .filter(cloche -> !cloche.isRemoved() && !cloche.isDummy())
                .sorted(java.util.Comparator.comparingInt((ClocheBlockEntity c) -> c.getBlockPos().getX())
                        .thenComparingInt(c -> c.getBlockPos().getY())
                        .thenComparingInt(c -> c.getBlockPos().getZ()))
                .toList();

        var recipes = clocheRecipes(level.getServer());
        for (ClocheBlockEntity cloche : cloches) {
            dumpCloche(cloche, stage, recipes);
        }

        LOGGER.info("[MCS-DIAG][{}] Garden Cloches inspected={}", stage, cloches.size());
        return cloches.size();
    }

    static List<RecipeHolder<?>> clocheRecipes(MinecraftServer server) {
        return server.getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof ClocheRecipe)
                .toList();
    }

    static void logConfig(String stage) {
        LOGGER.info("[MCS-DIAG][{}] baseGrowthTime={} | overrideEssenceDrops={}",
                stage, MCSConfig.BASE_GROWTH_TIME.get(), MCSConfig.OVERRIDE_ESSENCE_DROPS.get());
        LOGGER.info("[MCS-DIAG][{}] regularCropsEnabled={} | batchIncrease={} | efficiencyPerTier={}",
                stage, MCSConfig.ENABLE_REGULAR_CROPS.get(), MCSConfig.BATCH_MULTIPLIER_PER_TIER.get(),
                MCSConfig.EFFICIENCY_BONUS_PER_TIER.get());
    }

    private static void dumpCloche(
            ClocheBlockEntity master, String stage, List<RecipeHolder<?>> recipes
    ) {
        var inventory = master.getInventory();
        var seed = inventory.get(ClocheBlockEntity.SLOT_SEED);
        var soil = inventory.get(ClocheBlockEntity.SLOT_SOIL);
        var fluid = master.tank.getFluid();

        // This resolves the supplier and may refresh its hint. It is not a cache peek.
        ClocheRecipe cached = master.cachedRecipe.get();
        var matches = recipes.stream()
                .filter(holder -> ((ClocheRecipe) holder.value()).matches(seed, soil, fluid))
                .toList();
        boolean cachePresentInManager = cached != null && recipes.stream()
                .anyMatch(holder -> holder.value() == cached);
        boolean cacheMatchesInputs = cached != null && cached.matches(seed, soil, fluid);

        LOGGER.info("[MCS-DIAG][{}] Cloche={} seed={} soil={} fluid={}",
                stage, master.getBlockPos(), seed.getItem(), soil.getItem(), fluid);
        boolean regular = matches.stream().anyMatch(holder -> RegularCropRecipes.isRegular(holder.id()));
        logTiers(stage, seed, soil, regular);
        LOGGER.info("[MCS-DIAG][{}] Resolved cache: time={} ref={}",
                stage, cached == null ? "NONE" : cached.getTime(seed, soil), ref(cached));
        LOGGER.info("[MCS-DIAG][{}] Matching recipes={} | cachePresentInManager={} | cacheMatchesInputs={}",
                stage, matches.size(), cachePresentInManager, cacheMatchesInputs);

        if (matches.size() > 1) {
            LOGGER.warn("[MCS-DIAG][{}] Multiple matching Cloche recipes at {}",
                    stage, master.getBlockPos());
        }

        for (RecipeHolder<?> holder : matches) {
            ClocheRecipe recipe = (ClocheRecipe) holder.value();
            LOGGER.info("[MCS-DIAG][{}] Recipe: id={} time={} ref={} cached={}",
                    stage, holder.id(), recipe.getTime(seed, soil), ref(recipe), recipe == cached);
            logOutputs(stage, recipe);
        }

        if (cached != null && matches.stream().noneMatch(holder -> holder.value() == cached)) {
            LOGGER.warn("[MCS-DIAG][{}] Resolved cache is not among the matching recipes; cached outputs:", stage);
            logOutputs(stage, cached);
        }
    }

    static void logOutputs(String stage, ClocheRecipe recipe) {
        // Inspect the definitions, not getOutputs(), which rolls the output chances.
        for (var output : recipe.outputs) {
            ItemStack stack = output.stack().get();
            LOGGER.info("[MCS-DIAG][{}] Output: item={} count={} chance={}",
                    stage, BuiltInRegistries.ITEM.getKey(stack.getItem()),
                    stack.getCount(), output.chance());
        }
    }

    private static void logTiers(String stage, ItemStack seed, ItemStack soil, boolean regular) {
        int cropTier = -1;
        if (!seed.isEmpty()) {
            for (var crop : MysticalAgricultureAPI.getCropRegistry().getCrops()) {
                if (crop != null && crop.isEnabled() && crop.getTier() != null
                        && crop.getSeedsItem() != null && seed.is(crop.getSeedsItem())) {
                    cropTier = TierHelper.getTierValue(crop.getTier());
                    break;
                }
            }
        }

        int farmlandTier = -1;
        if (!soil.isEmpty()) {
            if (soil.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof CruxedFarmlandBlock) {
                farmlandTier = TierHelper.AGRADDITIONS_TIER;
            } else {
                for (int tier : TierHelper.FARMLAND_TIERS) {
                    var soilItem = TierHelper.getSoilItemForTier(tier);
                    if (soilItem != null && soil.is(soilItem)) {
                        farmlandTier = tier;
                        break;
                    }
                }
            }
        }

        String configuredBase = cropTier >= 1 && cropTier <= MCSConfig.ESSENCE_DROPS_BY_TIER.length
                ? String.valueOf(MCSConfig.ESSENCE_DROPS_BY_TIER[cropTier - 1].get())
                : "UNKNOWN";
        LOGGER.info("[MCS-DIAG][{}] Crop tier={} | Farmland tier={} | configuredBaseEssence={}",
                stage, regular ? "REGULAR" : cropTier < 0 ? "UNKNOWN" : cropTier,
                farmlandTier < 0 ? "UNKNOWN" : farmlandTier, regular ? "N/A" : configuredBase);
    }

    private static String ref(Object object) {
        return object == null
                ? "null"
                : Integer.toHexString(System.identityHashCode(object));
    }
}

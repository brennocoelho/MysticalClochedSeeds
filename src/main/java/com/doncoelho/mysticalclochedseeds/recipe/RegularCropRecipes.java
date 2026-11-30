package com.doncoelho.mysticalclochedseeds.recipe;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import com.doncoelho.mysticalclochedseeds.MysticalClochedSeeds;
import com.doncoelho.mysticalclochedseeds.config.MCSConfig;
import com.doncoelho.mysticalclochedseeds.tier.RegularCropCalculator;
import com.doncoelho.mysticalclochedseeds.tier.TierHelper;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Generates regular-crop recipes from the loaded IE originals, not from previous copies. */
public final class RegularCropRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PREFIX = "regular/";
    private static final List<String> CROPS = List.of(
            "wheat", "carrot", "potato", "beetroot", "pumpkin", "melon",
            "torchflower", "pitcher_plant", "hemp");

    private RegularCropRecipes() {}

    public static boolean isRegular(ResourceLocation id) {
        return MysticalClochedSeeds.MODID.equals(id.getNamespace()) && id.getPath().startsWith(PREFIX);
    }

    /** The regular/ path is reserved for generated recipes. Rebuilds are idempotent. */
    public static boolean rebuild(List<RecipeHolder<?>> recipes) {
        boolean removed = recipes.removeIf(holder -> isRegular(holder.id())
                && holder.value() instanceof ClocheRecipe);
        if (!MCSConfig.ENABLE_REGULAR_CROPS.get()) {
            LOGGER.info("[MCS] Intensive cultivation disabled");
            return removed;
        }

        int increase = MCSConfig.BATCH_MULTIPLIER_PER_TIER.get();
        double efficiency = MCSConfig.EFFICIENCY_BONUS_PER_TIER.get();
        Map<ResourceLocation, RecipeHolder<?>> originals = new HashMap<>();
        for (var holder : recipes) originals.put(holder.id(), holder);

        int generated = 0, skipped = 0;
        for (String crop : CROPS) {
            var id = ResourceLocation.fromNamespaceAndPath("immersiveengineering", "cloche/" + crop);
            var holder = originals.get(id);
            if (holder == null || !(holder.value() instanceof ClocheRecipe original)
                    || original.getClass() != ClocheRecipe.class
                    || !original.soil.test(new ItemStack(Items.DIRT))) {
                LOGGER.warn("[MCS] Regular crop source unavailable or incompatible: {}", id);
                skipped++;
                continue;
            }
            for (int tier = 1; tier <= TierHelper.AGRADDITIONS_TIER; tier++) {
                var soil = TierHelper.getSoilItemForTier(tier);
                if (soil == null) continue; // optional Insanium
                if (original.soil.test(new ItemStack(soil))) continue; // already supported by IE source
                var generatedId = ResourceLocation.fromNamespaceAndPath(MysticalClochedSeeds.MODID,
                        PREFIX + crop + "_from_" + TierHelper.farmlandTierName(tier));
                if (originals.containsKey(generatedId)) {
                    LOGGER.warn("[MCS] Regular crop ID already occupied: {}", generatedId);
                    skipped++;
                    continue;
                }
                try {
                    int batch = RegularCropCalculator.batchMultiplier(tier, increase);
                    int time = RegularCropCalculator.growthTime(original.time, tier, increase, efficiency);
                    var outputs = scaleOutputs(original.outputs, batch);
                    var recipe = new ClocheRecipe(outputs, original.seed, Ingredient.of(soil), time,
                            original.requiredFluid, original.renderFunction);
                    recipes.add(new RecipeHolder<>(generatedId, recipe));
                    generated++;
                } catch (IllegalArgumentException | ArithmeticException e) {
                    LOGGER.warn("[MCS] Skipping intensive recipe {}: {}", generatedId, e.getMessage());
                    skipped++;
                }
            }
        }
        LOGGER.info("[MCS] Intensive cultivation: generated={} | skipped={} | batchIncrease={} | efficiencyPerTier={}",
                generated, skipped, increase, efficiency);
        return removed || generated > 0;
    }

    private static List<StackWithChance> scaleOutputs(List<StackWithChance> originals, int batch) {
        List<StackWithChance> result = new ArrayList<>();
        for (var output : originals) {
            ItemStack stack = output.stack().get();
            if (stack.isEmpty()) continue;
            // Preserve the loaded recipe's expectation for each output, including seeds.
            var scaled = RegularCropCalculator.expectedOutput(stack.getCount(), output.chance(), batch);
            if ((long) scaled.guaranteed() + (scaled.extraChance() > 0 ? 1 : 0) > stack.getMaxStackSize()) {
                throw new IllegalArgumentException("Scaled output exceeds maximum stack size: " + stack);
            }
            if (scaled.guaranteed() > 0) {
                result.add(new StackWithChance(stack.copyWithCount(scaled.guaranteed()), 1.0f));
            }
            if (scaled.extraChance() > 0) {
                result.add(new StackWithChance(stack.copyWithCount(1), scaled.extraChance()));
            }
        }
        // IE has four output slots. Reject unsupported custom recipes rather than silently truncate.
        if (result.isEmpty() || result.size() > 4) {
            throw new IllegalArgumentException("Scaled recipe must have 1 to 4 output entries");
        }
        // Avoid an oversized combined output even when multiple entries refer to the same stack.
        for (var entry : result) {
            ItemStack stack = entry.stack().get();
            long count = result.stream().map(o -> o.stack().get())
                    .filter(other -> ItemStack.isSameItemSameComponents(stack, other))
                    .mapToLong(ItemStack::getCount).sum();
            if (count > stack.getMaxStackSize()) {
                throw new IllegalArgumentException("Combined output exceeds maximum stack size: " + stack);
            }
        }
        return List.copyOf(result);
    }
}

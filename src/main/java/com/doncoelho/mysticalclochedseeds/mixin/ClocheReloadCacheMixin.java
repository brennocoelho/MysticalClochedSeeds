
package com.doncoelho.mysticalclochedseeds.mixin;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import blusunrize.immersiveengineering.api.crafting.cache.CachedRecipeList;
import blusunrize.immersiveengineering.common.blocks.metal.ClocheBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Invalidates the Garden Cloche's cached recipe after a datapack
 * or recipe reload.
 *
 * Immersive Engineering 1.21.1 retains matching recipe hints
 * even when the RecipeManager has replaced their instances.
 *
 * This workaround is intended for IE versions where that
 * behavior has not yet been fixed upstream.
 */
@Mixin(value = ClocheBlockEntity.class, remap = false)
public abstract class ClocheReloadCacheMixin {

    @Shadow
    @Final
    @Mutable
    public Supplier<ClocheRecipe> cachedRecipe;

    @Unique
    private int mcs$lastReloadCount = -1;

    @Unique
    private ClocheRecipe mcs$recipeHint;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mcs$installReloadAwareCache(
            BlockEntityType<?> type,
            BlockPos pos,
            BlockState state,
            CallbackInfo ci
    ) {
        this.cachedRecipe = () -> {

            ClocheBlockEntity cloche =
                    (ClocheBlockEntity) (Object) this;

            Level level = cloche.getLevel();

            if (level == null) {
                return null;
            }

            int currentReloadCount =
                    CachedRecipeList.getReloadCount();

            // Discard the previous hint after a recipe reload.
            if (mcs$lastReloadCount != currentReloadCount) {
                mcs$lastReloadCount = currentReloadCount;
                mcs$recipeHint = null;
            }

            var inventory = cloche.getInventory();

            mcs$recipeHint = ClocheRecipe.findRecipe(
                    level,
                    inventory.get(ClocheBlockEntity.SLOT_SEED),
                    inventory.get(ClocheBlockEntity.SLOT_SOIL),
                    cloche.tank.getFluid(),
                    mcs$recipeHint
            );

            return mcs$recipeHint;
        };
    }
}

package com.doncoelho.mysticalclochedseeds.advancement;

import blusunrize.immersiveengineering.api.crafting.ClocheRecipe;
import blusunrize.immersiveengineering.common.gui.ClocheMenu;
import com.doncoelho.mysticalclochedseeds.MysticalClochedSeeds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

/** Observes Cloche input changes while a player has its menu open. */
@EventBusSubscriber(modid = MysticalClochedSeeds.MODID)
public final class ClocheAdvancements {
    private static final ResourceLocation UNDER_GLASS = ResourceLocation.fromNamespaceAndPath(
            MysticalClochedSeeds.MODID, "under_glass");
    // ClocheMenu adds soil first and seed second (menu indices, not inventory indices).
    private static final int SOIL_SLOT = 0;
    private static final int SEED_SLOT = 1;

    private ClocheAdvancements() {}

    @SubscribeEvent
    public static void onContainerOpened(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getContainer() instanceof ClocheMenu menu)) {
            return;
        }
        var advancement = player.serverLevel().getServer().getAdvancements().get(UNDER_GLASS);
        if (advancement == null || player.getAdvancements().getOrStartProgress(advancement).isDone()) {
            return;
        }

        menu.addSlotListener(new ContainerListener() {
            private ItemStack previousSeed = menu.getSlot(SEED_SLOT).getItem().copy();
            private ItemStack previousSoil = menu.getSlot(SOIL_SLOT).getItem().copy();
            private boolean completed;

            @Override
            public void slotChanged(AbstractContainerMenu container, int slot, ItemStack stack) {
                if (completed || (slot != SEED_SLOT && slot != SOIL_SLOT)) {
                    return;
                }
                ItemStack seed = menu.getSlot(SEED_SLOT).getItem();
                ItemStack soil = menu.getSlot(SOIL_SLOT).getItem();
                if (ItemStack.matches(previousSeed, seed) && ItemStack.matches(previousSoil, soil)) {
                    return;
                }
                previousSeed = seed.copy();
                previousSoil = soil.copy();
                if (seed.isEmpty() || soil.isEmpty()) {
                    return;
                }
                // Match only the input combination; water and power are not required
                // for this advancement. Keep IE responsible for recipe selection.
                boolean compatible = ClocheRecipe.RECIPES.getRecipes(player.serverLevel()).stream()
                        .anyMatch(holder -> MysticalClochedSeeds.MODID.equals(holder.id().getNamespace())
                                && holder.value().seed.test(seed) && holder.value().soil.test(soil));
                if (compatible) {
                    var current = player.serverLevel().getServer().getAdvancements().get(UNDER_GLASS);
                    if (current != null) {
                        player.getAdvancements().award(current, "configure_cloche");
                        completed = player.getAdvancements().getOrStartProgress(current).isDone();
                    }
                }
            }

            @Override
            public void dataChanged(AbstractContainerMenu container, int slot, int value) {
                // No action needed for synchronized energy, fluid or progress values.
            }
        });
    }
}

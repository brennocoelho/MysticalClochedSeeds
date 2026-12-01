
package com.doncoelho.mysticalclochedseeds.crux;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class CruxedFarmlandBlock extends FarmBlock {

    public CruxedFarmlandBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    // Prevent farmland from being trampled by entities.
    @Override
    public void fallOn(
            Level level,
            BlockState state,
            BlockPos pos,
            Entity entity,
            float fallDistance
    ) {
        entity.causeFallDamage(
                fallDistance,
                1.0F,
                level.damageSources().fall()
        );
    }

    // Preserve the farmland block when it becomes dry.
    @Override
    public void randomTick(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random
    ) {
        int moisture = state.getValue(MOISTURE);

        if (!hasNearbyWater(level, pos)
                && !level.isRainingAt(pos.above())) {

            if (moisture > 0) {
                level.setBlock(
                        pos,
                        state.setValue(MOISTURE, moisture - 1),
                        2
                );
            }

        } else if (moisture < 7) {
            level.setBlock(
                    pos,
                    state.setValue(MOISTURE, 7),
                    2
            );
        }
    }

    @Override
    protected boolean canSurvive(
            BlockState state,
            LevelReader level,
            BlockPos pos
    ) {
        // Cruxed Farmland must never turn into regular Dirt
        // because of blocks placed above it.
        return true;
    }

    private static boolean hasNearbyWater(
            LevelReader level,
            BlockPos pos
    ) {
        BlockPos start = pos.offset(-4, 0, -4);
        BlockPos end = pos.offset(4, 1, 4);

        for (BlockPos checkPos : BlockPos.betweenClosed(start, end)) {
            if (level.getFluidState(checkPos).is(FluidTags.WATER)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);

        // Tier information
        tooltip.add(
                Component.translatable(
                        "tooltip.mysticalclochedseeds.tier",
                        Component.literal("6")
                                .withStyle(ChatFormatting.DARK_PURPLE)
                ).withStyle(ChatFormatting.GRAY)
        );

        // Farmland specialization
        tooltip.add(
                Component.translatable(
                        this.getDescriptionId() + ".tooltip"
                ).withStyle(
                        ChatFormatting.GRAY,
                        ChatFormatting.ITALIC
                )
        );

        tooltip.add(Component.empty());

        // Expanded information
        if (flag.hasShiftDown()) {
            tooltip.add(
                    Component.translatable(
                            "tooltip.mysticalclochedseeds.crux_replacement"
                    ).withStyle(ChatFormatting.GRAY)
            );

            tooltip.add(
                    Component.translatable(
                            "tooltip.mysticalclochedseeds.farmland_resistance"
                    ).withStyle(ChatFormatting.GRAY)
            );
        } else {
            tooltip.add(
                    Component.translatable(
                            "tooltip.mysticalclochedseeds.hold_shift",
                            Component.literal("Shift")
                                    .withStyle(ChatFormatting.GOLD)
                    ).withStyle(ChatFormatting.DARK_GRAY)
            );
        }
    }
}

package com.doncoelho.mysticalclochedseeds;

import com.doncoelho.mysticalclochedseeds.config.MCSConfig;

import com.doncoelho.mysticalclochedseeds.datagen.DataGenerators;
import com.doncoelho.mysticalclochedseeds.crux.ModBlocks;
import com.doncoelho.mysticalclochedseeds.crux.ModCreativeTabs;
import com.doncoelho.mysticalclochedseeds.recipe.ServerRecipeUpdater;

import com.doncoelho.mysticalclochedseeds.recipe.RecipeDiagnostics;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;

import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(MysticalClochedSeeds.MODID)
public class MysticalClochedSeeds
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "mysticalclochedseeds";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();


    public MysticalClochedSeeds(IEventBus modEventBus, ModContainer modContainer)
    {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in.
        NeoForge.EVENT_BUS.register(this);

        // Register available Cruxed Farmland blocks and items.
        ModBlocks.register(modEventBus);

        // Register the Creative Tab only when at least one
        // Cruxed Farmland is available.
        if (ModBlocks.hasRegisteredFarmlands()) {
            ModCreativeTabs.register(modEventBus);
        }

        // Register data generators
        modEventBus.register(new DataGenerators());

        // Register config
        modContainer.registerConfig(
                ModConfig.Type.COMMON,
                MCSConfig.SPEC
        );
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("Mystical Cloched Seeds: Compat [IE]Garden Cloche <-> Mystical Agriculture loaded.");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        LOGGER.info("Mystical Cloched Seeds: HELLO from server starting");
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {

        var server = event.getServer();

        if (MCSConfig.DEBUG_LOGGING.get()) {
            RecipeDiagnostics.dump(
                    server,
                    server.overworld(),
                    null,
                    "START-BEFORE"
            );
        }

        ServerRecipeUpdater.apply(server);

        if (MCSConfig.DEBUG_LOGGING.get()) {
            RecipeDiagnostics.dump(
                    server,
                    server.overworld(),
                    null,
                    "START-AFTER"
            );
        }
    }


    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("mcsdebug")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            int count = RecipeDiagnostics.dumpChunk(
                                    player.serverLevel(), player.chunkPosition(), "MANUAL-CHUNK"
                            );
                            if (count < 0) {
                                source.sendFailure(Component.literal("[MCS] Chunk is not loaded."));
                                return 0;
                            }
                            source.sendSuccess(() -> Component.literal(
                                    "[MCS] Garden Cloches diagnosed: " + count + ". See server log."
                            ), false);
                            return count;
                        })
                        .then(Commands.literal("recipes").executes(context -> {
                            var source = context.getSource();
                            RecipeDiagnostics.dump(source.getServer(), source.getLevel(), null, "MANUAL");
                            source.sendSuccess(() -> Component.literal(
                                    "[MCS] Recipe diagnostic logged."
                            ), false);
                            return 1;
                        }))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(context -> {
                            var source = context.getSource();
                            var position = BlockPosArgument.getLoadedBlockPos(context, "pos");
                            boolean diagnosed = RecipeDiagnostics.dump(
                                    source.getServer(), source.getLevel(), position, "MANUAL-CLOCHE"
                            );
                            if (!diagnosed) {
                                source.sendFailure(Component.literal("[MCS] No valid Garden Cloche at that position."));
                                return 0;
                            }
                            source.sendSuccess(() -> Component.literal(
                                    "[MCS] Cloche diagnostic logged."
                            ), false);
                            return 1;
                        }))
        );
    }

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {

        // A player joining is not a global recipe reload.
        if (event.getPlayer() != null) {
            return;
        }

        var server = event.getPlayerList().getServer();

        if (MCSConfig.DEBUG_LOGGING.get()) {
            RecipeDiagnostics.dump(
                    server,
                    server.overworld(),
                    null,
                    "RELOAD-BEFORE"
            );
        }

        ServerRecipeUpdater.apply(server);

        if (MCSConfig.DEBUG_LOGGING.get()) {
            RecipeDiagnostics.dump(
                    server,
                    server.overworld(),
                    null,
                    "RELOAD-AFTER"
            );
        }
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            LOGGER.info("Mystical Cloched Seeds: HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
}
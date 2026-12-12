package dev.entropy159.lib;

import dev.entropy159.lib.commands.ConfigCommand;
import dev.entropy159.lib.config.SyncedConfig;
import dev.entropy159.lib.network.EntropyLibNetworking;
import dev.kikugie.fletching_table.fabric.Entrypoint;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Entrypoint
public class EntropyLib implements ModInitializer {
    public static final String MOD_ID = /*$ mod_id*/"entropy-lib";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final String VERSION = /*$ mod_version*/"1.0.0";
    public static final String MINECRAFT = /*$ minecraft*/"26.3";

    public static @Nullable MinecraftServer CURRENT_SERVER = null;

    @Override
    public void onInitialize() {
        EntropyLibNetworking.init();

        ServerPlayerEvents.JOIN.register(SyncedConfig::onJoin);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> CURRENT_SERVER = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CURRENT_SERVER = null);

        CommandRegistrationCallback.EVENT.register(((dispatcher, buildContext, selection) -> {
            ConfigCommand.register(dispatcher);
        }));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

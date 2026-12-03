package dev.entropy159.lib;

import dev.entropy159.lib.config.SyncedConfig;
import dev.entropy159.lib.network.EntropyLibNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EntropyLib implements ModInitializer {
    public static final String MOD_ID = "entropy-lib";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        EntropyLibNetworking.init();

        ServerPlayerEvents.JOIN.register(SyncedConfig::onJoin);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

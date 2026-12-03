package dev.entropy159.lib.client.config;

import dev.entropy159.lib.config.Config;
import dev.entropy159.lib.config.SyncedConfig;

import java.util.HashMap;

public abstract class ClientConfig extends Config {
    private static final HashMap<Class<? extends SyncedConfig>, Runnable> ON_SYNC = new HashMap<>();

    public static void setOnSync(Class<? extends SyncedConfig> configClass, Runnable onSync) {
        ON_SYNC.put(configClass, onSync);
    }

    public static void onSync(Class<? extends SyncedConfig> configClass) {
        ON_SYNC.getOrDefault(configClass, () -> {
        }).run();
    }
}

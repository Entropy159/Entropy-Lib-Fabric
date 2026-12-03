package dev.entropy159.lib.config;

import dev.entropy159.lib.network.s2c.ConfigPacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/// A subclass of {@link Config} that gets synced to the client. Accessible on the client the same way as on the server, through {@link Config#get(Class)}
public abstract class SyncedConfig extends Config {
    public void sync(ServerPlayer player) {
        ServerPlayNetworking.send(player, new ConfigPacket(this));
    }

    public void sync(ServerLevel level) {
        level.players().forEach(this::sync);
    }

    public void sync(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(this::sync);
    }

    public void saveAndSync(MinecraftServer server) {
        trySave();
        sync(server);
    }

    public boolean syncOnJoin() {
        return true;
    }

    public void reload(MinecraftServer server) {
        reload();
        get(this.getClass()).sync(server);
    }

    public static void onJoin(ServerPlayer player) {
        Config.forEach(config -> {
            if (config instanceof SyncedConfig synced && synced.syncOnJoin()) {
                synced.sync(player);
            }
        });
    }

    public static void syncAll(ServerPlayer player) {
        Config.forEach(config -> {
            if (config instanceof SyncedConfig synced) {
                synced.sync(player);
            }
        });
    }
}

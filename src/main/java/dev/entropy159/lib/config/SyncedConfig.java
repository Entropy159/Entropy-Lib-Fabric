package dev.entropy159.lib.config;

import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.network.s2c.ConfigPacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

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

    @Override
    public void afterLoad() {
        super.afterLoad();
        if (EntropyLib.CURRENT_SERVER != null) sync(EntropyLib.CURRENT_SERVER);
    }

    public static void onJoin(ServerPlayer player) {
        syncAll(player, SyncedConfig::syncOnJoin);
    }

    public static void syncAll(ServerPlayer player) {
        syncAll(player, config -> true);
    }

    public static void syncAll(ServerPlayer player, Predicate<SyncedConfig> filter) {
        Config.forEach(config -> {
            if (config instanceof SyncedConfig synced && filter.test(synced)) {
                synced.sync(player);
            }
        });
    }
}

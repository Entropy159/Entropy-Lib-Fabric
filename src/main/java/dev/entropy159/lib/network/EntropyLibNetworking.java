package dev.entropy159.lib.network;

import dev.entropy159.lib.network.s2c.ConfigPacket;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class EntropyLibNetworking {
    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(ConfigPacket.TYPE, ConfigPacket.STREAM_CODEC);
    }
}

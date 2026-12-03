package dev.entropy159.lib.network.s2c;

import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.config.SyncedConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jspecify.annotations.NonNull;

public record ConfigPacket(Class<? extends SyncedConfig> configClass, String config) implements CustomPacketPayload {
    public static final Type<ConfigPacket> TYPE = new Type<>(EntropyLib.id("config_sync"));
    public static final StreamCodec<FriendlyByteBuf, Class<? extends SyncedConfig>> CLASS_STREAM_CODEC = StreamCodec.of((buf, val) -> {
        buf.writeUtf(val.getName());
    }, buf -> {
        String className = buf.readUtf();
        try {
            return Class.forName(className).asSubclass(SyncedConfig.class);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Config class " + className + " does not exist on the client, cannot sync from server! Make sure you have the correct mods and matching versions.");
        }
    });
    public static final StreamCodec<FriendlyByteBuf, ConfigPacket> STREAM_CODEC = StreamCodec.composite(CLASS_STREAM_CODEC, ConfigPacket::configClass, ByteBufCodecs.STRING_UTF8, ConfigPacket::config, ConfigPacket::new);

    public ConfigPacket(SyncedConfig config) {
        this(config.getClass(), config.saveToString());
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

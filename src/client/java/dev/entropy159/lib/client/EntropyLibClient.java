package dev.entropy159.lib.client;

import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.client.commands.ClientConfigCommand;
import dev.entropy159.lib.client.commands.MainClientCommand;
import dev.entropy159.lib.client.config.ClientConfig;
import dev.entropy159.lib.client.render.fbo.FBOManager;
import dev.entropy159.lib.client.render.world.InWorldRenderers;
import dev.entropy159.lib.config.Config;
import dev.entropy159.lib.network.s2c.ConfigPacket;
import dev.kikugie.fletching_table.fabric.Entrypoint;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

@Entrypoint
public class EntropyLibClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FBOManager.init();
        InWorldRenderers.init();

        ClientPlayNetworking.registerGlobalReceiver(ConfigPacket.TYPE, (packet, ctx) -> {
            Config.apply(packet.configClass(), packet.config());
            EntropyLib.LOGGER.info("Synced config {} from server", packet.configClass().getSimpleName());
            ClientConfig.onSync(packet.configClass());
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
            MainClientCommand.register(dispatcher);
            ClientConfigCommand.register(dispatcher);
        });
    }
}
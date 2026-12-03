package dev.entropy159.lib.client.render;

import com.mojang.serialization.MapCodec;
import dev.entropy159.lib.EntropyLib;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.sources.SingleFile;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.NonNull;

import java.io.FileNotFoundException;
import java.util.HashMap;
import java.util.function.Consumer;

/// A helper class to add texture aliases, so that multiple locations can point to the same texture. Only works with atlas sprites and applies on atlas load.
public class TextureAliases {
    private static final HashMap<Identifier, HashMap<Identifier, Identifier>> ALIASES = new HashMap<>();

    /// Adds an alias for a texture. The locations must be in the format "blocks/cobblestone", without "textures/" or ".png" like you might expect.
    public static void addAlias(Identifier atlas, Identifier source, Identifier target) {
        ALIASES.computeIfAbsent(atlas, a -> new HashMap<>()).put(target, source);
    }

    /// Returns whether a given texture has an alias pointing to it.
    public static boolean hasAlias(Identifier atlas, Identifier texture) {
        return ALIASES.getOrDefault(atlas, new HashMap<>()).containsValue(texture);
    }

    /// Returns the source of a given alias.
    public static Identifier getSource(Identifier atlas, Identifier alias) {
        return ALIASES.getOrDefault(atlas, new HashMap<>()).get(alias);
    }

    /// Returns whether a given texture is an alias of another texture.
    public static boolean isAlias(Identifier atlas, Identifier texture) {
        return ALIASES.getOrDefault(atlas, new HashMap<>()).containsKey(texture);
    }

    /// Removes an alias.
    public static Identifier removeAlias(Identifier atlas, Identifier alias) {
        return ALIASES.getOrDefault(atlas, new HashMap<>()).remove(alias);
    }

    /// Called internally to register the aliases.
    public static void addAll(Identifier atlasId, Consumer<SpriteSource> action) {
        ALIASES.getOrDefault(atlasId, new HashMap<>()).forEach((target, source) -> {
            action.accept(new AliasSpriteSource(target, source));
        });
    }

    public static class AliasSpriteSource implements SpriteSource {
        private final Identifier source;
        private final Identifier target;

        public AliasSpriteSource(Identifier target, Identifier source) {
            this.source = source;
            this.target = target;
        }

        @Override
        public void run(@NonNull ResourceManager resourceManager, @NonNull Output output) {
            try {
                output.add(target, resourceManager.getResourceOrThrow(source.withPath(p -> "textures/" + p + ".png")));
            } catch (FileNotFoundException e) {
                EntropyLib.LOGGER.error("Texture alias resource not found! ", e);
            }
        }

        @Override
        public @NonNull MapCodec<? extends SpriteSource> codec() {
            return SingleFile.MAP_CODEC;
        }
    }
}

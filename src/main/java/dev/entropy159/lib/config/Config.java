package dev.entropy159.lib.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.config.adapter.BlockStateAdapter;
import dev.entropy159.lib.config.adapter.ColorAdapter;
import dev.entropy159.lib.config.adapter.IdentifierAdapter;
import dev.entropy159.lib.config.adapter.RecordDefaults;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;

/// Simple GSON-based config system. Handles saving and loading.
/// To make a config, just extend this class and add instance variables; they will be saved and loaded automatically.
/// For variables that don't serialize properly, register a custom type adapter with {@link #addTypeAdapter(Class, TypeAdapter)}
public abstract class Config {
    private static final GsonBuilder GSON = new GsonBuilder()
            .setPrettyPrinting()
            .enableComplexMapKeySerialization()
            .registerTypeAdapterFactory(new RecordDefaults());
    private static final HashMap<Class<? extends Config>, Config> CONFIGS = new HashMap<>();

    /// The name of the configuration file. Do not include the extension
    public abstract String getFileName();

    public Path getFilePath() {
        return FabricLoader.getInstance().getConfigDir().resolve(getFileName() + ".json");
    }

    public boolean trySave() {
        try {
            save();
            return true;
        } catch (IOException e) {
            EntropyLib.LOGGER.error("Error saving config " + getFileName() + "! ", e);
            return false;
        }
    }

    public void save() throws IOException {
        getFilePath().toFile().getParentFile().mkdirs();
        Files.writeString(getFilePath(), saveToString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public String saveToString() {
        return getGson().toJson(this);
    }

    public void reload() {
        apply(load(this));
    }

    public void afterLoad() {
    }

    /// Registers and loads a given config.
    public static <T extends Config> T register(T defaultConfig) {
        if (CONFIGS.values().stream().anyMatch(config -> defaultConfig.getFileName().equals(config.getFileName()))) {
            throw new IllegalArgumentException("Cannot register config, filename " + defaultConfig.getFileName() + " is already taken!");
        }
        var config = load(defaultConfig);
        CONFIGS.put(config.getClass(), config);
        return config;
    }

    public static void apply(Config config) {
        CONFIGS.put(config.getClass(), config);
    }

    public static void apply(Class<? extends Config> configClass, String config) {
        CONFIGS.put(configClass, loadFromString(get(configClass), config));
    }

    @SuppressWarnings("unchecked")
    public static <T extends Config> T get(Class<T> configClass) {
        if (!CONFIGS.containsKey(configClass)) {
            throw new IllegalArgumentException("No config registered for class " + configClass.getName());
        }
        return (T) CONFIGS.get(configClass);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Config> T getOrDefault(Class<? extends Config> configClass, T defaultValue) {
        return (T) CONFIGS.getOrDefault(configClass, defaultValue);
    }

    public static Collection<Config> getAll() {
        return List.copyOf(CONFIGS.values());
    }

    public static void forEach(Consumer<? super Config> action) {
        CONFIGS.values().forEach(action);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Config> T loadFromString(T config, String data) {
        return (T) loadFromString(config.getClass(), data);
    }

    public static <T extends Config> T loadFromString(Class<T> configClass, String data) {
        return getGson().fromJson(data, configClass);
    }

    public static <T extends Config> T load(T defaultConfig) {
        var path = defaultConfig.getFilePath();
        var file = path.toFile();
        var config = defaultConfig;
        if (file.exists()) {
            try {
                config = loadFromString(config, Files.readString(path, StandardCharsets.UTF_8));
            } catch (IOException e) {
                EntropyLib.LOGGER.error("Error loading config " + defaultConfig.getFileName() + "! ", e);
            } catch (JsonSyntaxException e) {
                EntropyLib.LOGGER.error("Error parsing config " + defaultConfig.getFileName() + "! ", e);
            }
        }
        config.trySave();
        config.afterLoad();
        return config;
    }

    protected static Gson getGson() {
        return GSON.create();
    }

    /// Registers a custom type adapter for saving and loading properly.
    public static <T> void addTypeAdapter(Class<T> type, TypeAdapter<T> adapter) {
        GSON.registerTypeAdapter(type, adapter);
    }

    static {
        addTypeAdapter(BlockState.class, new BlockStateAdapter());
        addTypeAdapter(Identifier.class, new IdentifierAdapter());
        addTypeAdapter(Color.class, new ColorAdapter());
    }
}

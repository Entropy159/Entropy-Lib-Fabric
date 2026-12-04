package dev.entropy159.lib.client.render;

import java.util.ArrayList;
import java.util.List;

public class RenderUtils {
    private static final List<Runnable> ON_CREATE = new ArrayList<>();
    private static final List<Runnable> ON_CLOSE = new ArrayList<>();

    /// Add a runnable that gets called when a GameRenderer is created
    public static void addOnCreate(Runnable action) {
        ON_CREATE.add(action);
    }

    /// Add a runnable that gets called when a GameRenderer is closed
    public static void addOnClose(Runnable action) {
        ON_CLOSE.add(action);
    }

    /// Call all of the creation runnables
    public static void create() {
        ON_CREATE.forEach(Runnable::run);
    }

    /// Call all of the closing runnables
    public static void close() {
        ON_CLOSE.forEach(Runnable::run);
    }
}

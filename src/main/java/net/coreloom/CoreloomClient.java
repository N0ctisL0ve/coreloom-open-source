package net.coreloom;

import net.coreloom.gui.CoreloomHud;
import net.coreloom.gui.CoreloomOptionsScreen;
import net.coreloom.memory.Interner;
import net.coreloom.memory.OcclusionCache;
import net.coreloom.render.CullingEngine;
import net.coreloom.render.RenderStats;
import net.coreloom.util.PlayerSnapshot;
import net.coreloom.util.Stats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.atomic.AtomicBoolean;

public final class CoreloomClient implements ClientModInitializer {
    private static final AtomicBoolean STOPPED = new AtomicBoolean();
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.coreloom.options", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.coreloom"));
        ClientTickEvents.END_CLIENT_TICK.register(CoreloomClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onDisconnect());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> shutdown());
        HudRenderCallback.EVENT.register(CoreloomHud::render);
    }

    private static void tick(MinecraftClient mc) {
        if (openKey != null) {
            boolean inWorld = mc.world != null && mc.player != null;
            while (openKey.wasPressed()) {
                if (inWorld) {
                    mc.setScreen(new CoreloomOptionsScreen(mc.currentScreen));
                }
            }
        }
        PlayerSnapshot.update(mc);
        OcclusionCache.tick();
        RenderStats.tick(mc);
    }

    public static void onDisconnect() {
        OcclusionCache.clear();
        CullingEngine.reset();
        PlayerSnapshot.clear();
        RenderStats.reset();
        Interner.trim();
        Stats.resetCounters();
    }

    public static void shutdown() {
        if (!STOPPED.compareAndSet(false, true)) {
            return;
        }
        onDisconnect();
        Coreloom.LOG.info("Coreloom stopped");
    }
}

package com.vladik.visuals.module.impl.world;

import com.vladik.visuals.module.Category;
import com.vladik.visuals.module.Module;
import com.vladik.visuals.module.setting.BooleanSetting;
import com.vladik.visuals.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class StartupSound extends Module implements SimpleSynchronousResourceReloadListener {
    private static final String SOUND_NAMESPACE = "vladikvisuals";
    private static final String SOUND_EVENT = "startup.1";

    // Settings
    private final NumberSetting volume = add(new NumberSetting("Volume", 1.0, 0.0, 2.0, 0.05));
    private final NumberSetting pitch = add(new NumberSetting("Pitch", 1.0, 0.5, 2.0, 0.05));
    private final BooleanSetting playOnWorldLoad = add(new BooleanSetting("Play on World Load", true));
    private final BooleanSetting playOnResourceReload = add(new BooleanSetting("Play on Resource Reload (F3+T)", true));

    // State
    private boolean waitingForWorld = false;
    private int worldJoinDelay = 0;

    public StartupSound() {
        super("Startup Sound", "Відтворює звук при заході в світ/на сервер або перезавантаженні ресурс паків (F3+T)", Category.WORLD);
        setEnabled(true);

        // Event: Player joins a world/server
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (isEnabled() && playOnWorldLoad.isEnabled()) {
                waitingForWorld = true;
                worldJoinDelay = 0;
            }
        });

        // Event: Player leaves world/server - reset state
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            waitingForWorld = false;
            worldJoinDelay = 0;
        });

        // Tick handler for delayed world join sound
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);

        // Event: Resource pack reload (F3+T)
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(this);
    }

    private void onClientTick(MinecraftClient client) {
        if (!isEnabled()) return;

        // Handle delayed world join sound
        if (waitingForWorld && playOnWorldLoad.isEnabled()) {
            if (client.player != null && client.world != null) {
                worldJoinDelay++;
                if (worldJoinDelay >= 10) { // Wait 10 ticks (~0.5s) for sound engine
                    playSound();
                    waitingForWorld = false;
                    worldJoinDelay = 0;
                }
            }
        }
    }

    @Override
    public void reload(ResourceManager manager) {
        if (isEnabled() && playOnResourceReload.isEnabled() && mc.player != null && mc.world != null) {
            playSound();
        }
    }

    @Override
    public Identifier getFabricId() {
        return Identifier.of("vladikvisuals", "startup_sound");
    }

    private void playSound() {
        if (mc.player == null || mc.world == null) return;

        Identifier soundId = Identifier.of(SOUND_NAMESPACE, SOUND_EVENT);
        SoundEvent soundEvent = SoundEvent.of(soundId);

        mc.player.playSound(soundEvent, volume.getFloat(), pitch.getFloat());
    }

    /** Call this manually if needed (e.g., from other modules) */
    public void triggerSound() {
        playSound();
    }
}
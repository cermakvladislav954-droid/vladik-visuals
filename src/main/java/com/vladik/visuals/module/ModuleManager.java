package com.vladik.visuals.module;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.vladik.visuals.anim.AnimationUtil;
import com.vladik.visuals.gui.ClickGuiScreen;
import com.vladik.visuals.gui.HudEditor;
import com.vladik.visuals.module.impl.hud.ArmorHud;
import com.vladik.visuals.module.impl.hud.ArrayListModule;
import com.vladik.visuals.module.impl.hud.Arrows;
import com.vladik.visuals.module.impl.hud.DeathCoordinates;
import com.vladik.visuals.module.impl.hud.GlassHotbar;
import com.vladik.visuals.module.impl.hud.HitMarker;
import com.vladik.visuals.module.impl.hud.HurtVignette;
import com.vladik.visuals.module.impl.hud.InfoHud;
import com.vladik.visuals.module.impl.hud.KeybindsHud;
import com.vladik.visuals.module.impl.hud.Keystrokes;
import com.vladik.visuals.module.impl.hud.NotificationsModule;
import com.vladik.visuals.module.impl.hud.PotionsHud;
import com.vladik.visuals.module.impl.hud.TargetHud;
import com.vladik.visuals.module.impl.hud.Watermark;
import com.vladik.visuals.module.impl.misc.InterfaceModule;
import com.vladik.visuals.module.impl.player.AutoSprint;
import com.vladik.visuals.module.impl.player.ChinaHat;
import com.vladik.visuals.module.impl.player.CustomHand;
import com.vladik.visuals.module.impl.player.Fullbright;
import com.vladik.visuals.module.impl.player.Trails;
import com.vladik.visuals.module.impl.player.Zoom;
import com.vladik.visuals.module.impl.world.ChatEventMarkers;
import com.vladik.visuals.module.impl.world.DamageNumbers;
import com.vladik.visuals.module.impl.world.HitSounds;
import com.vladik.visuals.module.impl.world.HitParticles;
import com.vladik.visuals.module.impl.world.ItemEsp;
import com.vladik.visuals.module.impl.world.JumpCircles;
import com.vladik.visuals.module.impl.world.PlayerEsp;
import com.vladik.visuals.module.impl.world.StartupSound;
import com.vladik.visuals.module.impl.world.TargetEsp;
import com.vladik.visuals.module.impl.world.WorldParticles;
import com.vladik.visuals.render.NVGRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import com.vladik.visuals.module.impl.misc.ElytraSwap;
import com.vladik.visuals.module.impl.misc.Swap;
import com.vladik.visuals.module.impl.player.NoHurtCam;
import com.vladik.visuals.module.impl.misc.Optimization;
import com.vladik.visuals.module.impl.player.LowFire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final Map<Integer, Boolean> keyStates = new HashMap<>();
    private boolean prevRightShift;
    private boolean suppressOpen;

    /** Викликається при закритті меню: не відкривати його знову, поки RShift затиснутий. */
    public void suppressOpen() {
        suppressOpen = true;
    }

    public void init() {
        // HUD
        register(new InterfaceModule());
        register(new NotificationsModule());
        register(new Watermark());
        register(new GlassHotbar());
        register(new ArrayListModule());
        register(new TargetHud());
        register(new ArmorHud());
        register(new Keystrokes());
        register(new PotionsHud());
        register(new KeybindsHud());
        register(new InfoHud());
        register(new Arrows());
        register(new HitMarker());
        register(new HurtVignette());
        register(new DeathCoordinates());

        // World
        register(new TargetEsp());
        register(new PlayerEsp());
        register(new ItemEsp());
        register(new DamageNumbers());
        register(new HitParticles());
        register(new JumpCircles());
        register(new ChatEventMarkers());
        register(new HitSounds());
        register(new StartupSound());
        register(new WorldParticles());

        // Player
        register(new Trails());
        register(new ChinaHat());
        register(new AutoSprint());
        register(new CustomHand());
        register(new LowFire());
        register(new Zoom());
        register(new Fullbright());

        // Misc
        register(new Swap());
        register(new ElytraSwap());
        register(new NoHurtCam());
        register(new Optimization());
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of("vladikvisuals", "hud"),
                (context, tickCounter) -> onRender2D(context)
        );
    }

    private void register(Module module) {
        modules.add(module);
    }

    private void onTick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long handle = mc.getWindow().getHandle();
        boolean canPress = mc.currentScreen == null;

        // Відкриття ClickGUI на Right Shift
        boolean rs = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (suppressOpen) {
            if (!rs) suppressOpen = false;
        } else if (rs && !prevRightShift && canPress && mc.world != null) {
            mc.setScreen(new ClickGuiScreen(this));
        }
        prevRightShift = rs;

        for (Module module : modules) {
            int key = module.getKey();
            if (key != GLFW.GLFW_KEY_UNKNOWN) {
                boolean down = GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
                boolean was = keyStates.getOrDefault(key, false);
                if (down && !was && canPress) {
                    module.onKeyPress();
                }
                keyStates.put(key, down);
            }
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }

    private static boolean visible(Module m) {
        return m.isEnabled() || m.toggleAnimation.get() > 0.01;
    }

    private void onRender2D(DrawContext context) {
        AnimationUtil.tick();

        // 1) NanoVG: один кадр на всі модулі
        boolean anyNvg = false;
        for (Module module : modules) {
            if (module.usesNVG() && visible(module)) {
                anyNvg = true;
                break;
            }
        }
        if (anyNvg) {
            MinecraftClient mc = MinecraftClient.getInstance();
            Framebuffer fb = mc.getFramebuffer();
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "VladikVisuals NanoVG",
                    fb.getColorAttachmentView(), OptionalInt.empty(),
                    fb.getDepthAttachmentView(), OptionalDouble.empty())) {
                if (NVGRenderer.begin()) {
                    try {
                        for (Module module : modules) {
                            if (module.usesNVG() && visible(module)) module.onRenderNVG();
                        }
                    } finally {
                        NVGRenderer.end();
                    }
                }
            }
        }

        // 2) звичайний DrawContext: іконки предметів та інше, що малюється поверх NanoVG
        for (Module module : modules) {
            if (visible(module)) module.onRender2D(context);
        }

        HudEditor.render(context, modules);
    }

    public List<Module> getModules() { return modules; }

    public List<Module> getByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module m : modules) {
            if (m.getCategory() == category) result.add(m);
        }
        return result;
    }

    public Module getByName(String name) {
        for (Module m : modules) {
            if (m.getName().equalsIgnoreCase(name)) return m;
        }
        return null;
    }
}
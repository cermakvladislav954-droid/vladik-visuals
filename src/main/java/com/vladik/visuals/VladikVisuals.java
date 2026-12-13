package com.vladik.visuals;

import com.vladik.visuals.config.ConfigManager;
import com.vladik.visuals.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VladikVisuals implements ClientModInitializer {
	public static final String MOD_ID = "vladikvisuals";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static VladikVisuals instance;
	private ModuleManager moduleManager;

	@Override
	public void onInitializeClient() {
		instance = this;

		// вбудований фіолетовий пак для кнопок/інвентаря (вмикається з модуля Interface)
		FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container -> {
			boolean ok = ResourceLoader.registerBuiltinPack(
					Identifier.of(MOD_ID, "purple"), container,
					Text.literal("Vladik Purple UI"), PackActivationType.NORMAL);
			LOGGER.info("Purple UI pack зареєстровано: {}", ok);
		});

		moduleManager = new ModuleManager();
		moduleManager.init();

		// старт: усе вимкнено, потім автозавантаження останнього активного конфігу
		ConfigManager.init(moduleManager);
		LOGGER.info("VladikVisuals завантажено, модулів: {}, активний конфіг: '{}'",
				moduleManager.getModules().size(), ConfigManager.active);

		// при виході зберігаємо активний конфіг і стан
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			ConfigManager.autoSave(moduleManager);
			ConfigManager.saveState();
		});
	}

	public static VladikVisuals getInstance() { return instance; }
	public ModuleManager getModuleManager() { return moduleManager; }
}
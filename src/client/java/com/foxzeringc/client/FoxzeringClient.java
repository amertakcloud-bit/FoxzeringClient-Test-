package com.foxzeringc.client;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.foxzeringc.client.config.ConfigManager;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.module.hud.HudRenderer;
import com.foxzeringc.client.module.qol.QolRegistry;
import com.foxzeringc.client.module.qol.ZoomModule;
import com.foxzeringc.client.ui.screen.HudEditorScreen;
import com.foxzeringc.client.ui.screen.FoxzeringSettingsScreen;
import com.foxzeringc.client.ui.theme.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FoxzeringClient implements ClientModInitializer {

    public static final String MOD_ID = "foxzering-client";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(id("general"));

    private static ModuleManager moduleManager;
    private static ConfigManager configManager;

    private static KeyMapping settingsGuiKey;
    private static KeyMapping hudEditorKey;
    private static KeyMapping zoomKey;
    private static KeyMapping toggleSprintKey;
    private static KeyMapping profileSwitchKey;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing Foxzering Client...");

        Theme.setActive(Theme.OBSIDIAN);
        moduleManager = new ModuleManager();
        HudRenderer.registerModules(moduleManager);
        QolRegistry.registerModules(moduleManager);
        configManager = new ConfigManager(moduleManager);
        configManager.load();

        registerKeyBindings();
        HudRenderer.registerRenderCallback();

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveConfigSafely());
        Runtime.getRuntime().addShutdownHook(new Thread(FoxzeringClient::saveConfigSafely, "Foxzering-Config-Shutdown"));

        LOGGER.info("Foxzering Client initialized (active profile: '{}', theme: '{}').",
                configManager.getActiveProfile(), Theme.getActive().name());
    }

    private static void registerKeyBindings() {
        settingsGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.foxzering-client.settings_gui",
                InputConstants.Type.KEYBOARD,
                Keys.KEY_RIGHT_SHIFT,
                KEY_CATEGORY
        ));
        hudEditorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.foxzering-client.hud_editor",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                KEY_CATEGORY
        ));
        zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.foxzering-client.zoom",
                InputConstants.Type.KEYBOARD,
                Keys.KEY_C,
                KEY_CATEGORY
        ));
        toggleSprintKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.foxzering-client.toggle_sprint",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                KEY_CATEGORY
        ));
        profileSwitchKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.foxzering-client.profile_switch",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                KEY_CATEGORY
        ));
    }

    private void onClientTick(Minecraft client) {
        if (moduleManager != null) {
            moduleManager.tickAll(client);
        }

        while (settingsGuiKey != null && settingsGuiKey.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new FoxzeringSettingsScreen());
            }
        }

        while (hudEditorKey != null && hudEditorKey.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new HudEditorScreen());
            }
        }

        while (toggleSprintKey != null && toggleSprintKey.consumeClick()) {
            if (moduleManager != null) {
                moduleManager.getById("toggle_sprint").ifPresent(Module::toggle);
            }
        }

        ZoomModule.handleZoomKey(client, zoomKey);

        while (profileSwitchKey != null && profileSwitchKey.consumeClick()) {
            if (configManager != null) {
                String nextProfile = configManager.cycleProfile();
                LOGGER.info("Switched Foxzering profile to '{}'", nextProfile);
            }
        }
    }

    private static void saveConfigSafely() {
        if (configManager != null) {
            try {
                configManager.save();
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to save Foxzering config on shutdown: {}", e.getMessage());
            }
        }
    }

    public static ModuleManager getModuleManager() {
        return moduleManager;
    }

    public static ConfigManager getConfigManager() {
        return configManager;
    }

    public static KeyMapping getSettingsGuiKey() {
        return settingsGuiKey;
    }

    public static KeyMapping getHudEditorKey() {
        return hudEditorKey;
    }

    public static KeyMapping getZoomKey() {
        return zoomKey;
    }

    public static KeyMapping getToggleSprintKey() {
        return toggleSprintKey;
    }

    public static KeyMapping getProfileSwitchKey() {
        return profileSwitchKey;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

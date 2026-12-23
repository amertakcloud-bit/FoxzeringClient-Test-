package com.foxzering;

import com.mojang.blaze3d.platform.InputConstants;
import com.foxzering.config.ConfigManager;
import com.foxzering.module.Module;
import com.foxzering.module.ModuleManager;
import com.foxzering.module.hud.HudRenderer;
import com.foxzering.module.qol.QolRegistry;
import com.foxzering.module.qol.ZoomModule;
import com.foxzering.ui.screen.HudEditorScreen;
import com.foxzering.ui.screen.FoxzeringSettingsScreen;
import com.foxzering.ui.theme.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FoxzeringClient implements ClientModInitializer {

    public static final String MOD_ID = "foxzeringclient";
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
        settingsGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.foxzeringclient.settings_gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KEY_CATEGORY
        ));
        hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.foxzeringclient.hud_editor",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KEY_CATEGORY
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.foxzeringclient.zoom",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                KEY_CATEGORY
        ));
        toggleSprintKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.foxzeringclient.toggle_sprint",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KEY_CATEGORY
        ));
        profileSwitchKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.foxzeringclient.profile_switch",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KEY_CATEGORY
        ));
    }

    private void onClientTick(Minecraft client) {
        if (moduleManager != null) {
            moduleManager.tickAll(client);
        }

        while (settingsGuiKey != null && settingsGuiKey.consumeClick()) {
            if (client.screen == null) {
                client.setScreen(new FoxzeringSettingsScreen());
            }
        }

        while (hudEditorKey != null && hudEditorKey.consumeClick()) {
            if (client.screen == null) {
                client.setScreen(new HudEditorScreen());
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

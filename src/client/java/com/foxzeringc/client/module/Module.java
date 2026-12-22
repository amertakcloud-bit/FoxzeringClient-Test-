package com.foxzeringc.client.module;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class Module {

    public enum Category {
        HUD("HUD"),
        VISUALS("Visuals"),
        QOL("QoL"),
        APPEARANCE("Appearance");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled;
    private int keyCode = InputConstants.UNKNOWN.getValue();
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Setting<?>> unmodifiableSettings = Collections.unmodifiableList(settings);

    protected Module(String id, String name, String description, Category category) {
        this.id = Objects.requireNonNull(id, "Module id must not be null");
        this.name = Objects.requireNonNull(name, "Module name must not be null");
        this.description = description != null ? description : "";
        this.category = Objects.requireNonNull(category, "Module category must not be null");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public int getKeyCode() {
        return keyCode;
    }

    public void setKeyCode(int keyCode) {
        this.keyCode = keyCode;
    }

    public List<Setting<?>> getSettings() {
        return unmodifiableSettings;
    }

    public Optional<Setting<?>> getSettingById(String settingId) {
        if (settingId == null) {
            return Optional.empty();
        }
        for (int i = 0; i < settings.size(); i++) {
            Setting<?> setting = settings.get(i);
            if (setting.getId().equals(settingId)) {
                return Optional.of(setting);
            }
        }
        return Optional.empty();
    }

    protected <S extends Setting<?>> S registerSetting(S setting) {
        Objects.requireNonNull(setting, "Setting must not be null");
        settings.add(setting);
        return setting;
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void tick(Minecraft client) {
    }
}

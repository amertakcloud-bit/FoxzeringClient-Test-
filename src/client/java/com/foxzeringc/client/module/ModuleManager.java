package com.foxzeringc.client.module;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class ModuleManager {

    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Collection<Module> unmodifiableModules = Collections.unmodifiableCollection(modules.values());
    private final List<HudModule> hudModules = new ArrayList<>();
    private final List<HudModule> unmodifiableHudModules = Collections.unmodifiableList(hudModules);

    public void register(Module module) {
        Objects.requireNonNull(module, "Module must not be null");
        String id = module.getId();
        if (modules.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate module id: " + id);
        }
        modules.put(id, module);
        if (module instanceof HudModule hudModule) {
            hudModules.add(hudModule);
        }
    }

    public Optional<Module> getById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(modules.get(id));
    }

    public Module getByIdOrNull(String id) {
        return id == null ? null : modules.get(id);
    }

    public Collection<Module> getAll() {
        return unmodifiableModules;
    }

    public List<Module> getByCategory(Module.Category category) {
        Objects.requireNonNull(category, "Category must not be null");
        List<Module> result = new ArrayList<>();
        for (Module module : modules.values()) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    public List<HudModule> getHudModules() {
        return unmodifiableHudModules;
    }

    public void tickAll(Minecraft client) {
        for (Module module : modules.values()) {
            if (module.isEnabled()) {
                module.tick(client);
            }
        }
    }

    public void onKeyPress(int keyCode) {
        if (keyCode == InputConstants.UNKNOWN.getValue()) {
            return;
        }
        for (Module module : modules.values()) {
            if (module.getKeyCode() == keyCode) {
                module.toggle();
            }
        }
    }
}

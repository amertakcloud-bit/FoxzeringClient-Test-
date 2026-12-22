package com.foxzeringc.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ConfigManager {

    public static final String DEFAULT_PROFILE = "default";
    private static final int SCHEMA_VERSION = 1;
    private static final Pattern SAFE_PROFILE_NAME = Pattern.compile("^[a-zA-Z0-9_-]{1,48}$");
    private static final DateTimeFormatter CORRUPT_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private static final Logger LOGGER = LoggerFactory.getLogger("foxzering-client");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ModuleManager moduleManager;
    private final Path baseDir;
    private final Path profilesDir;
    private final Path metaFile;

    private String activeProfile = DEFAULT_PROFILE;

    public ConfigManager(ModuleManager moduleManager) {
        this(moduleManager, Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("foxzering-client"));
    }

    public ConfigManager(ModuleManager moduleManager, Path baseDir) {
        this.moduleManager = Objects.requireNonNull(moduleManager, "ModuleManager must not be null");
        this.baseDir = Objects.requireNonNull(baseDir, "Config base directory must not be null");
        this.profilesDir = baseDir.resolve("profiles");
        this.metaFile = baseDir.resolve("meta.json");
    }

    public Path getBaseDir() {
        return baseDir;
    }

    public Path getProfilesDir() {
        return profilesDir;
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    public void load() {
        ensureDirectories();
        loadMeta();
        if (!loadProfile(activeProfile)) {
            LOGGER.info("Creating default configuration for profile '{}'", activeProfile);
            save();
        }
    }

    public void save() {
        saveProfile(activeProfile);
    }

    public boolean loadProfile(String profileName) {
        String normalized = normalizeProfileName(profileName);
        Path target = resolveProfilePath(normalized);
        activeProfile = normalized;
        saveMeta();

        if (!Files.exists(target)) {
            resetToDefaults();
            return false;
        }

        try {
            String raw = Files.readString(target, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonObject()) {
                throw new JsonParseException("Root config element must be a JSON object");
            }
            applyJson(parsed.getAsJsonObject());
            return true;
        } catch (JsonParseException | IOException e) {
            recoverCorruptFile(target, e);
            resetToDefaults();
            saveProfile(normalized);
            return true;
        }
    }

    public void saveProfile(String profileName) {
        String normalized = normalizeProfileName(profileName);
        Path target = resolveProfilePath(normalized);
        JsonObject root = serializeToJson();
        writeAtomic(target, GSON.toJson(root));
        saveMeta();
    }

    public void switchProfile(String profileName) {
        String normalized = normalizeProfileName(profileName);
        if (normalized.equals(activeProfile)) {
            return;
        }
        save();
        if (!loadProfile(normalized)) {
            saveProfile(normalized);
        }
    }

    public String cycleProfile() {
        List<String> profiles = listProfiles();
        if (profiles.size() <= 1) {
            return activeProfile;
        }
        int idx = profiles.indexOf(activeProfile);
        String next = profiles.get((idx + 1) % profiles.size());
        switchProfile(next);
        return next;
    }

    public boolean deleteProfile(String profileName) {
        String normalized = normalizeProfileName(profileName);
        if (DEFAULT_PROFILE.equals(normalized)) {
            return false;
        }
        Path target = resolveProfilePath(normalized);
        try {
            boolean deleted = Files.deleteIfExists(target);
            if (deleted && normalized.equals(activeProfile)) {
                loadProfile(DEFAULT_PROFILE);
            }
            return deleted;
        } catch (IOException e) {
            LOGGER.warn("Failed to delete profile '{}': {}", normalized, e.getMessage());
            return false;
        }
    }

    public List<String> listProfiles() {
        List<String> result = new ArrayList<>();
        result.add(DEFAULT_PROFILE);
        if (Files.isDirectory(profilesDir)) {
            try (Stream<Path> stream = Files.list(profilesDir)) {
                List<String> extras = stream
                        .filter(Files::isRegularFile)
                        .map(p -> p.getFileName().toString())
                        .filter(name -> name.endsWith(".json"))
                        .map(name -> name.substring(0, name.length() - 5))
                        .filter(name -> !DEFAULT_PROFILE.equals(name) && SAFE_PROFILE_NAME.matcher(name).matches())
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList();
                result.addAll(extras);
            } catch (IOException e) {
                LOGGER.warn("Failed to list profiles in {}: {}", profilesDir, e.getMessage());
            }
        }
        return Collections.unmodifiableList(result);
    }

    public String exportToJsonString() {
        return GSON.toJson(serializeToJson());
    }

    public boolean importFromJsonString(String json) {
        if (json == null || json.isBlank()) {
            return false;
        }
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                return false;
            }
            applyJson(parsed.getAsJsonObject());
            save();
            return true;
        } catch (JsonParseException e) {
            LOGGER.warn("Failed to import JSON config string: {}", e.getMessage());
            return false;
        }
    }

    public void exportToFile(Path destination) throws IOException {
        Objects.requireNonNull(destination, "Destination path must not be null");
        writeAtomic(destination, exportToJsonString());
    }

    public boolean importFromFile(Path source) {
        if (source == null || !Files.isRegularFile(source)) {
            return false;
        }
        try {
            String raw = Files.readString(source, StandardCharsets.UTF_8);
            return importFromJsonString(raw);
        } catch (IOException e) {
            LOGGER.warn("Failed to read import file {}: {}", source, e.getMessage());
            return false;
        }
    }

    public String exportToBase64() {
        byte[] utf8 = exportToJsonString().getBytes(StandardCharsets.UTF_8);
        return Base64.getEncoder().encodeToString(utf8);
    }

    public boolean importFromBase64(String base64) {
        if (base64 == null || base64.isBlank()) {
            return false;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(base64.trim());
            String json = new String(decoded, StandardCharsets.UTF_8);
            return importFromJsonString(json);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Failed to decode Base64 config string: {}", e.getMessage());
            return false;
        }
    }

    private JsonObject serializeToJson() {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("theme", Theme.getActive().id());

        JsonObject modulesObj = new JsonObject();
        for (Module module : moduleManager.getAll()) {
            JsonObject modObj = new JsonObject();
            modObj.addProperty("enabled", module.isEnabled());
            modObj.addProperty("keyCode", module.getKeyCode());

            JsonObject settingsObj = new JsonObject();
            for (Setting<?> setting : module.getSettings()) {
                JsonElement encoded = encodeSettingValue(setting);
                if (encoded != null) {
                    settingsObj.add(setting.getId(), encoded);
                }
            }
            modObj.add("settings", settingsObj);
            modulesObj.add(module.getId(), modObj);
        }
        root.add("modules", modulesObj);
        return root;
    }

    private void applyJson(JsonObject root) {
        resetToDefaults();

        if (root.has("theme") && root.get("theme").isJsonPrimitive()) {
            Theme.setActiveById(root.get("theme").getAsString());
        }

        if (!root.has("modules") || !root.get("modules").isJsonObject()) {
            return;
        }

        JsonObject modulesObj = root.getAsJsonObject("modules");
        for (Module module : moduleManager.getAll()) {
            JsonElement modElem = modulesObj.get(module.getId());
            if (modElem == null || !modElem.isJsonObject()) {
                continue;
            }
            JsonObject modObj = modElem.getAsJsonObject();

            if (modObj.has("keyCode") && modObj.get("keyCode").isJsonPrimitive()) {
                try {
                    module.setKeyCode(modObj.get("keyCode").getAsInt());
                } catch (NumberFormatException ignored) {
                }
            }

            if (modObj.has("settings") && modObj.get("settings").isJsonObject()) {
                JsonObject settingsObj = modObj.getAsJsonObject("settings");
                for (Setting<?> setting : module.getSettings()) {
                    JsonElement valElem = settingsObj.get(setting.getId());
                    if (valElem != null) {
                        decodeSettingValue(setting, valElem);
                    }
                }
            }

            if (modObj.has("enabled") && modObj.get("enabled").isJsonPrimitive()) {
                module.setEnabled(modObj.get("enabled").getAsBoolean());
            }
        }
    }

    private void resetToDefaults() {
        Theme.setActive(Theme.OBSIDIAN);
        for (Module module : moduleManager.getAll()) {
            module.setEnabled(false);
            module.setKeyCode(-1);
            for (Setting<?> setting : module.getSettings()) {
                setting.reset();
            }
        }
    }

    private static JsonElement encodeSettingValue(Setting<?> setting) {
        Object val = setting.getValue();
        if (setting instanceof Setting.BoolSetting) {
            return new JsonPrimitive((Boolean) val);
        } else if (setting instanceof Setting.IntSetting
                || setting instanceof Setting.ColorSetting
                || setting instanceof Setting.KeybindSetting) {
            return new JsonPrimitive((Integer) val);
        } else if (setting instanceof Setting.DoubleSetting) {
            return new JsonPrimitive((Double) val);
        } else if (setting instanceof Setting.EnumSetting<?> enumSetting) {
            return new JsonPrimitive(enumSetting.getValue().name());
        }
        return null;
    }

    private static void decodeSettingValue(Setting<?> setting, JsonElement element) {
        if (!element.isJsonPrimitive()) {
            return;
        }
        JsonPrimitive prim = element.getAsJsonPrimitive();
        try {
            if (setting instanceof Setting.BoolSetting boolSetting && prim.isBoolean()) {
                boolSetting.setValue(prim.getAsBoolean());
            } else if (setting instanceof Setting.IntSetting intSetting && prim.isNumber()) {
                intSetting.setValue(prim.getAsInt());
            } else if (setting instanceof Setting.DoubleSetting doubleSetting && prim.isNumber()) {
                doubleSetting.setValue(prim.getAsDouble());
            } else if (setting instanceof Setting.ColorSetting colorSetting) {
                if (prim.isNumber()) {
                    colorSetting.setValue(prim.getAsInt());
                } else if (prim.isString()) {
                    colorSetting.setValue(parseHexColor(prim.getAsString(), colorSetting.getDefaultValue()));
                }
            } else if (setting instanceof Setting.KeybindSetting keybindSetting && prim.isNumber()) {
                keybindSetting.setValue(prim.getAsInt());
            } else if (setting instanceof Setting.EnumSetting<?> enumSetting && prim.isString()) {
                enumSetting.setFromName(prim.getAsString());
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Invalid value for setting '{}': {}", setting.getId(), e.getMessage());
        }
    }

    private static int parseHexColor(String text, int fallback) {
        try {
            String clean = text.startsWith("#") ? text.substring(1) : text;
            return (int) Long.parseLong(clean, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void ensureDirectories() {
        try {
            Files.createDirectories(baseDir);
            Files.createDirectories(profilesDir);
        } catch (IOException e) {
            LOGGER.warn("Failed to create config directories under {}: {}", baseDir, e.getMessage());
        }
    }

    private void loadMeta() {
        if (!Files.exists(metaFile)) {
            activeProfile = DEFAULT_PROFILE;
            return;
        }
        try {
            String raw = Files.readString(metaFile, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (parsed.isJsonObject()) {
                JsonObject obj = parsed.getAsJsonObject();
                if (obj.has("activeProfile") && obj.get("activeProfile").isJsonPrimitive()) {
                    activeProfile = normalizeProfileName(obj.get("activeProfile").getAsString());
                    return;
                }
            }
        } catch (JsonParseException | IOException e) {
            recoverCorruptFile(metaFile, e);
        }
        activeProfile = DEFAULT_PROFILE;
    }

    private void saveMeta() {
        JsonObject meta = new JsonObject();
        meta.addProperty("activeProfile", activeProfile);
        writeAtomic(metaFile, GSON.toJson(meta));
    }

    private Path resolveProfilePath(String normalizedName) {
        if (DEFAULT_PROFILE.equals(normalizedName)) {
            return baseDir.resolve("default.json");
        }
        return profilesDir.resolve(normalizedName + ".json");
    }

    private static String normalizeProfileName(String name) {
        if (name == null || name.isBlank()) {
            return DEFAULT_PROFILE;
        }
        String trimmed = name.trim();
        if (SAFE_PROFILE_NAME.matcher(trimmed).matches()) {
            return trimmed;
        }
        return DEFAULT_PROFILE;
    }

    private void writeAtomic(Path target, String content) {
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException | UnsupportedOperationException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to write config file {}: {}", target, e.getMessage());
        } finally {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
            }
        }
    }

    private void recoverCorruptFile(Path target, Exception cause) {
        String timestamp = CORRUPT_TIMESTAMP.format(Instant.now());
        Path backup = target.resolveSibling(target.getFileName().toString() + ".corrupt." + timestamp);
        try {
            Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Corrupted config {} backed up to {} ({}). Falling back to safe defaults.",
                    target.getFileName(), backup.getFileName(), cause.getMessage());
        } catch (IOException copyErr) {
            LOGGER.warn("Corrupted config {} could not be backed up ({}). Falling back to safe defaults.",
                    target.getFileName(), cause.getMessage());
        }
    }
}

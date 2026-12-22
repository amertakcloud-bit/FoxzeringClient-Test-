# Spec: Foxzering Client (Minecraft 1.21.11 Fabric PvP Utility Mod)

## Objective
Build **Foxzering Client**, a complete, production-grade, client-side PvP utility mod for Minecraft Java Edition **1.21.11** (Fabric Loader, Java 21). It provides a native-feeling, high-DPI, anti-aliased **Foxzering Obsidian** UI (custom Main Menu, Right Shift Settings GUI, Interactive HUD Editor), **12 configurable HUD modules**, **Quality-of-Life modules** (Toggle Sprint, Smooth Zoom, Custom Crosshair, Screenshot Manager, HUD Visibility Profiles, Theme Presets), and atomic local JSON configuration—with zero per-frame HUD render allocations, full Sodium/Iris OpenGL state safety, and strict fair-play compliance (no combat automation, aim assist, reach/hitbox modification, auto-clickers, or anti-cheat bypasses).

## Tech Stack
- **Minecraft:** `1.21.11`
- **Mappings:** `loom.officialMojangMappings()` (Official Mojang Mappings, per `build.gradle`)
- **Mod Loader:** Fabric Loader `0.20.1` (`>=0.20.1`)
- **Fabric API:** `0.141.6+1.21.11`
- **Build System:** Gradle (`net.fabricmc.fabric-loom-remap` `1.19-SNAPSHOT`), Java `21`
- **UI & Vector Rendering:** LWJGL NanoVG (`org.lwjgl:lwjgl-nanovg` + natives) with bundled TTF fonts (**Inter** & **JetBrains Mono**)
- **Serialization:** Gson (bundled with Minecraft/Fabric) for atomic JSON config & profile import/export

## Commands
All commands run from `foxzering-client-client-template-1.21.11/`:
```powershell
# Build & verify compilation + packaging
.\gradlew.bat build

# Launch Minecraft client for live runtime verification
.\gradlew.bat runClient

# Clean build artifacts
.\gradlew.bat clean
```

## Project Structure
Converting the generated template to a client-only mod (`"environment": "client"`, `modid: "foxzering-client"`):
```text
foxzering-client-client-template-1.21.11/
├── build.gradle
├── gradle.properties
├── SPEC.md
└── src/
    └── main/
        ├── java/com/foxzering-client/
        │   ├── FoxzeringClient.java          # ClientModInitializer entrypoint
        │   ├── config/                      # ConfigManager (atomic .tmp -> replace), ProfileManager
        │   ├── module/                      # Module, HudModule, Setting<T>, ModuleManager
        │   │   ├── hud/                     # 12 HUD modules (FPS, CPS, Ping, Keystrokes, Armor, Potions, Coords, Direction, SessionTimer, Clock, ItemDurability, Crosshair)
        │   │   └── qol/                     # ToggleSprint, Zoom, ScreenshotManager
        │   ├── ui/
        │   │   ├── render/                  # UiRenderer (NanoVG/SDF), FontManager (Inter + JetBrains Mono), AnimationUtil
        │   │   ├── theme/                   # Theme tokens (Foxzering Obsidian, Carbon Slate, High-Contrast)
        │   │   └── screen/                  # FoxzeringTitleScreen, FoxzeringSettingsScreen, HudEditorScreen, ScreenshotManagerScreen
        │   └── mixin/                       # Mixin classes (TitleScreen, InGameHud, Mouse/Keyboard, GameRenderer/FOV)
        └── resources/
            ├── fabric.mod.json              # environment: "client", id: "foxzering-client", entrypoint: com.foxzeringc.client.FoxzeringClient
            ├── foxzering-client.mixins.json         # Client mixin configuration
            └── assets/foxzering-client/
                ├── icon.png                 # Original 128x128 Foxzering icon
                └── fonts/                   # Inter & JetBrains Mono TTFs
```

## Code Style
- **Mojang Mappings** (`net.minecraft.client.Minecraft`, `net.minecraft.client.gui.GuiGraphics`, `com.mojang.blaze3d.platform.Window`, etc.).
- **Zero per-frame allocations** in HUD `render()` loops: pre-allocate `StringBuilder` / cached strings, update formatted text only on value change or throttled tick intervals.
- **OpenGL state hygiene:** Always save/restore blend, scissor, depth, and active shader/VAO state around custom NanoVG/SDF rendering so Sodium and Iris remain unaffected.
- Example module pattern:
```java
public final class FpsModule extends HudModule {
    private int lastFps = -1;
    private String cachedText = "0 FPS";

    public FpsModule() {
        super("fps", "FPS Counter", "Displays smoothed frames per second.", Category.HUD);
    }

    @Override
    public void tick(Minecraft client) {
        int fps = client.getFps();
        if (fps != lastFps) {
            lastFps = fps;
            cachedText = fps + " FPS";
        }
    }
}
```

## Testing Strategy
- **Compile & Package Gate:** `.\gradlew.bat build` must pass with zero errors after every phase.
- **Live Client Verification Gate:** `.\gradlew.bat runClient` must launch cleanly to the custom `FoxzeringTitleScreen`, enter a singleplayer world without exceptions, and verify every UI/HUD/QoL interaction, GUI scale (1x–4x, Auto), and windowed/fullscreen toggle.
- **Config Resilience:** Test corrupted JSON recovery (backup + safe default fallback) and atomic `.tmp` replacement.

## Boundaries
- **Always:** Run `.\gradlew.bat build` and `.\gradlew.bat runClient` before advancing phases; restore GL/blend/scissor state; keep all code client-side and fair-play compliant.
- **Ask first:** Adding external Maven dependencies beyond NanoVG/LWJGL or Gson; changing `minecraft_version`, `loader_version`, or `fabric_api_version` in `gradle.properties`.
- **Never:** Invent deprecated/non-existent 1.21.11 APIs; leave stubbed/placeholder buttons; include any combat automation, aim assist, reach/hitbox mods, auto-clickers, or telemetry/network calls.

## Success Criteria
1. `fabric.mod.json` is client-only (`id: "foxzering-client"`, entrypoint `com.foxzeringc.client.FoxzeringClient`, mixin `foxzering-client.mixins.json`) with an original 128x128 `assets/foxzering-client/icon.png`.
2. Smooth, anti-aliased **Foxzering Obsidian** UI rendered via NanoVG/SDF with bundled **Inter** + **JetBrains Mono** TTF fonts, flat colors (zero gradients/blur/glow), and `dt`-based animations.
3. Custom `TitleScreen` replacement preserving all vanilla entrypoints (Singleplayer, Multiplayer, Foxzering Settings, Minecraft Settings, Quit).
4. All **12 HUD modules** functional with normalized `0.0–1.0` coordinates, scale `0.5x–2.5x`, and zero per-frame allocations.
5. Interactive `HudEditorScreen` with drag-and-drop, corner resize handles, 8px grid snapping, and center/edge alignment guides.
6. Right-Shift `FoxzeringSettingsScreen` with 180px sidebar, fuzzy search, 2–3 column card grid, custom widgets (toggles, sliders with numeric badge, HSV/Hex picker, keybind recorder with conflict detection), tooltips, and kinetic scrolling.
7. QoL modules (Toggle Sprint, Smooth Zoom, Screenshot Manager, HUD Profiles, Theme Presets) + atomic JSON `ConfigManager` with profile import/export.
8. Verified clean build (`.\gradlew.bat build`), live client launch (`.\gradlew.bat runClient`), and complete documentation (`README.md`, installation guide, feature docs, server-rule notes, factual testing report).

## Approved Decisions
1. **UI & Vector Rendering:** Use **LWJGL NanoVG** (`org.lwjgl:lwjgl-nanovg` + platform natives) for crisp vector shapes, 1px borders, scissor clipping, and anti-aliased TTF text rendering.
2. **Gradle Source Layout:** Use a single `src/main` source set without `loom.splitEnvironmentSourceSets()` since Foxzering Client is strictly client-side (`"environment": "client"`).
3. **Font Assets:** Bundle **Inter** (Regular, Medium, SemiBold) and **JetBrains Mono** (Regular, Medium) TTFs (SIL OFL) under `src/main/resources/assets/foxzering-client/fonts/`.

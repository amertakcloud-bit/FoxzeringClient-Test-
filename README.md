# Foxzering Client

**Foxzering Client** (`foxzering-client`, v1.0.0) is a clean, high-DPI, fair-play client-side PvP and quality-of-life utility mod for **Minecraft 1.21.11** (Fabric).

Built on **LWJGL NanoVG** with bundled **Inter** and **JetBrains Mono** TrueType fonts, Foxzering renders crisp, 1px-aligned flat vector interfaces that stay sharp across all Minecraft GUI scales without gradients, blur, or glow.

---

## Foxzering Obsidian Design Highlights

- **Flat Vector Canvas**: `#101510` canvas, `#1B211B` surfaces, `#303830` 1px borders, and `#A3E635` electric lime accents (`Theme.OBSIDIAN`).
- **Additional Built-in Themes**: **Carbon Slate** (`carbon_slate`, `#38BDF8` sky-blue accent) and **High-Contrast** (`high_contrast`, `#000000` / `#FFFFFF` / `#A3E635`).
- **DPI-Independent NanoVG Rendering**: Renders in physical framebuffer coordinates with full OpenGL state save/restore (`UiRenderer`) for Sodium and Iris compatibility.
- **Zero Per-Frame HUD Allocations**: HUD modules cache formatted strings and reuse primitive ring buffers/`StringBuilder`s to eliminate GC pressure during combat.

---

## Quick Start

1. Install **Java 21+**, **Minecraft 1.21.11**, **Fabric Loader >= 0.20.1**, and **Fabric API 0.141.6+1.21.11**.
2. Build from source (`.\gradlew.bat build` on Windows) or place `foxzering-client-1.0.0.jar` into your `.minecraft/mods/` folder.
3. Launch Minecraft 1.21.11 with Fabric Loader.
4. Press **`Right Shift`** in-game (or click **Foxzering Settings** on the custom title screen) to configure modules, themes, and profiles.

---

## Keybinds

All keybinds are registered under the `Foxzering` (`key.categories.foxzering-client.general`) category in Minecraft's Controls menu:

| Action | Keybind ID | Default Key | Notes |
| --- | --- | --- | --- |
| Open Settings GUI | `key.foxzering-client.settings_gui` | `Right Shift` | Opens `FoxzeringSettingsScreen` when no screen is open |
| Open HUD Editor | `key.foxzering-client.hud_editor` | Unbound (`GLFW_KEY_UNKNOWN`) | Opens `HudEditorScreen` (also accessible from Settings) |
| Smooth Zoom | `key.foxzering-client.zoom` | `C` | Hold or Toggle mode; scroll wheel adjusts magnification |
| Toggle Sprint | `key.foxzering-client.toggle_sprint` | Unbound (`GLFW_KEY_UNKNOWN`) | Toggles `ToggleSprintModule` on/off |
| Cycle Profile | `key.foxzering-client.profile_switch` | Unbound (`GLFW_KEY_UNKNOWN`) | Cycles through saved profiles in alphabetical order |

---

## Module Summary

### HUD Modules (12)

| Module | ID | Default Position `(x, y)` | Summary |
| --- | --- | --- | --- |
| **FPS** | `fps` | `(0.02, 0.02)` | Average FPS with optional 1% low FPS (`show_one_percent_low`) |
| **CPS** | `cps` | `(0.02, 0.07)` | Left & optional right mouse clicks/sec via 256-entry ring buffer |
| **Session Timer** | `session_timer` | `(0.02, 0.10)` | Elapsed time since joining a world/server, with pause & `HH:MM:SS` option |
| **Ping** | `ping` | `(0.02, 0.12)` | Live server latency in `ms` (or `Local` in singleplayer) |
| **Keystrokes** | `keystrokes` | `(0.02, 0.20)` | Animated WASD, LMB/RMB (with optional CPS), and Spacebar overlay |
| **Potion Effects** | `potion` | `(0.02, 0.35)` | Active status effects with Roman/numeric amplifiers and timers |
| **Coordinates** | `coordinates` | `(0.02, 0.45)` | X/Y/Z block coords, biome name, and Overworld/Nether conversion |
| **Armor** | `armor` | `(0.02, 0.70)` | Head/Chest/Legs/Feet durability (% or numeric) with low-durability highlight |
| **Direction** | `direction` | `(0.45, 0.02)` | Cardinal/intercardinal facing (`N`/`NE`/etc.) and optional yaw angle |
| **Clock** | `clock` | `(0.98, 0.02)` | Local system time or in-game world time in 24h or 12h AM/PM format |
| **Item Durability** | `item_durability` | `(0.98, 0.70)` | Mainhand & offhand item durability (% or numeric) with low warning |
| **Crosshair** | `crosshair` | `(0.50, 0.50)` | Custom flat crosshair (`Plus`, `Dot`, `Circle`, `T-Shape`) + hit/cooldown feedback |

### Quality of Life (QoL) Modules (2) & Screens (4)

- **Toggle Sprint (`toggle_sprint`)**: Holds standard client sprint input (`keySprint`) while in-world without sneaking; optional `[Sprinting (Toggled)]` HUD badge.
- **Smooth Zoom (`zoom`)**: Smooth `dt`-interpolated camera zoom (`HOLD` or `TOGGLE`), scroll-wheel magnification adjustment, and proportional mouse sensitivity scaling. Enabled by default.
- **Custom Title Screen (`FoxzeringTitleScreen`)**: Minimal `#101510` NanoVG canvas with animated geometric grid, version badge, and quick access to Singleplayer, Multiplayer, Foxzering Settings, Minecraft Settings, Language, Accessibility, Realms, Screenshots, and Quit.
- **Settings GUI (`FoxzeringSettingsScreen`)**: Sidebar navigation (`All Modules`, `HUD`, `Visuals`, `Quality of Life`, `Appearance`, `Profiles`, `Settings`), search bar, module detail editor, theme switcher, and Base64/JSON profile management.
- **HUD Editor (`HudEditorScreen`)**: Drag-and-drop positioning, 6x6 corner scale handles (`0.5x`–`2.5x`), 8px snap-to-grid, 4px alignment guides, and right-click context menu.
- **Screenshot Manager (`ScreenshotManagerScreen`)**: Thumbnail gallery of `screenshots/` with kinetic scrolling, full preview, clipboard copy, confirmed delete, and folder shortcut.

---

## Fair-Play Statement

Foxzering Client is strictly **fair-play and server-safe**. It contains **zero** combat automation, aim assist, reach or hitbox modifications, auto-clickers, movement exploits, or anti-cheat bypasses. All inputs use standard Minecraft client controls (`keySprint`, `Camera` FOV, `MouseHandler` sensitivity scaling, read-only HUD telemetry). See [docs/SERVER_RULES.md](docs/SERVER_RULES.md) for full details.

---

## Documentation

- [Installation & Building from Source](docs/INSTALLATION.md)
- [Features & Module Reference](docs/FEATURES.md)
- [Fair-Play & Server Compatibility](docs/SERVER_RULES.md)
- [Phase 5 Build & Runtime Testing Report](docs/TESTING_REPORT.md)

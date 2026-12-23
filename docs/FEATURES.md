# Foxzering Client Features & Module Reference

All HUD modules inherit shared styling and layout settings from `HudModule`:

| Shared HUD Setting | ID | Type / Range | Default | Description |
| --- | --- | --- | --- | --- |
| **Scale** | `scale` | Double (`0.5` – `2.5`, step `0.05`) | `1.0` | Element scale multiplier |
| **Text Color** | `text_color` | Color (ARGB) | `0xFFF5F5F5` | Foreground text color |
| **Background Color** | `background_color` | Color (ARGB) | `0xFF1B211B` | HUD box fill color |
| **Background Opacity** | `background_opacity` | Double (`0.0` – `1.0`, step `0.05`) | `0.75` | HUD box fill opacity |
| **Show Border** | `show_border` | Boolean | `true` | Draw 1px flat border around HUD box |
| **Padding** | `padding` | Int (`0` – `16`, step `1`) | `4` | Inner padding in pixels |

---

## HUD Modules (12)

### 1. FPS (`fps`)
- **Default Position**: `(0.02, 0.02)`
- **Behavior**: Reads `Minecraft.getInstance().getFps()` every `0.25s` and optionally computes 1% low FPS from a 120-sample frame-time ring buffer (`frameTimes`).
- **Module Settings**:
  - `show_one_percent_low` (**Show 1% Low**, Boolean, default `false`): Displays `1% <low>` alongside average FPS.

### 2. CPS (`cps`)
- **Default Position**: `(0.02, 0.07)`
- **Behavior**: Records raw left and right mouse presses from `MouseHandlerMixin.onButton` (only when `client.screen == null`) into fixed 256-entry `long[]` nanosecond ring buffers.
- **Module Settings**:
  - `show_rmb` (**Show RMB**, Boolean, default `true`): Displays `CPS: <LMB> | <RMB>` when enabled, or `CPS: <LMB>` when disabled.

### 3. Session Timer (`session_timer`)
- **Default Position**: `(0.02, 0.10)`
- **Behavior**: Tracks elapsed play time since joining a world/server (`client.level != null`), resetting on world join. Supports pausing and exposes `resetTimer()`.
- **Module Settings**:
  - `paused` (**Paused**, Boolean, default `false`): Pauses elapsed time accumulation.
  - `show_hours` (**Always Show Hours**, Boolean, default `false`): Formats time as `HH:MM:SS` even under 1 hour.

### 4. Ping (`ping`)
- **Default Position**: `(0.02, 0.12)`
- **Behavior**: Polls `PlayerInfo.getLatency()` every `0.5s` on multiplayer servers (`<latency> ms`), or displays `Local` in singleplayer (`-- ms` if unavailable).
- **Module Settings**: Uses shared `HudModule` settings only.

### 5. Keystrokes (`keystrokes`)
- **Default Position**: `(0.02, 0.20)`
- **Behavior**: Renders `W`, `A`, `S`, `D`, optional `LMB`/`RMB` (with live CPS), and optional `SPACE` bar with `75ms` smooth `dt`-based press/release fade animations.
- **Module Settings**:
  - `show_cps` (**Show CPS**, Boolean, default `true`): Shows live CPS inside `LMB` and `RMB` keys.
  - `show_mouse` (**Show Mouse Buttons**, Boolean, default `true`): Shows `LMB` and `RMB` keys.
  - `show_space` (**Show Spacebar**, Boolean, default `true`): Shows the `SPACE` bar key.

### 6. Potion Effects (`potion`)
- **Default Position**: `(0.02, 0.35)`
- **Behavior**: Displays up to 16 active `MobEffectInstance` entries with effect color, amplifier, and remaining duration (`MM:SS` or `INF`). Caches strings per-second.
- **Module Settings**:
  - `mode` (**Mode**, Enum: `COMPACT` / `DETAILED`, default `DETAILED`): Single-column vs. split name/time layout.
  - `roman_numerals` (**Roman Numerals**, Boolean, default `true`): Renders amplifiers `I`–`X` (or numeric above 10).

### 7. Coordinates (`coordinates`)
- **Default Position**: `(0.02, 0.45)`
- **Behavior**: Displays floored player `X`, `Y`, `Z` block coordinates, current biome name, and optional Nether/Overworld coordinate conversion (`* 8` or `floorDiv(8)`).
- **Module Settings**:
  - `show_biome` (**Show Biome**, Boolean, default `true`): Shows `Biome: <Name>`.
  - `nether_conversion` (**Nether Conversion**, Boolean, default `false`): Shows equivalent Overworld/Nether X/Z coordinates.

### 8. Armor (`armor`)
- **Default Position**: `(0.02, 0.70)`
- **Behavior**: Displays durability for `HEAD` (`HELM`), `CHEST` (`CHST`), `LEGS` (`LEGS`), and `FEET` (`BOOT`). Highlights low-durability pieces in `#EF4444` red.
- **Module Settings**:
  - `mode` (**Mode**, Enum: `PERCENTAGE` / `NUMERIC`, default `PERCENTAGE`): Percentage or `remaining/max`.
  - `low_threshold` (**Low Threshold (%)**, Int `5`–`50` step `5`, default `25`): Red highlight threshold.
  - `show_empty_slots` (**Show Empty Slots**, Boolean, default `false`): Shows `---` for empty/non-damageable slots.

### 9. Direction (`direction`)
- **Default Position**: `(0.45, 0.02)`
- **Behavior**: Displays 8-way cardinal/intercardinal direction (`S`, `SW`, `W`, `NW`, `N`, `NE`, `E`, `SE`) derived from player yaw.
- **Module Settings**:
  - `show_yaw` (**Show Yaw**, Boolean, default `true`): Appends numeric yaw angle in degrees.

### 10. Clock (`clock`)
- **Default Position**: `(0.98, 0.02)`
- **Behavior**: Displays either local system time or in-game world time (`getDayTime()`), updating only when the minute changes.
- **Module Settings**:
  - `source` (**Source**, Enum: `SYSTEM` / `WORLD`, default `SYSTEM`): System clock or Minecraft world clock.
  - `format_24h` (**24-Hour Format**, Boolean, default `true`): 24-hour (`HH:MM`) or 12-hour (`HH:MM AM/PM`).

### 11. Item Durability (`item_durability`)
- **Default Position**: `(0.98, 0.70)`
- **Behavior**: Displays durability of the held mainhand item and optional offhand item when damageable, with low-durability red (`#EF4444`) highlighting.
- **Module Settings**:
  - `mode` (**Mode**, Enum: `NUMERIC` / `PERCENTAGE`, default `NUMERIC`): `remaining/max` or percentage.
  - `show_offhand` (**Show Offhand**, Boolean, default `true`): Includes damageable offhand items.
  - `show_item_name` (**Show Item Name**, Boolean, default `true`): Prefixes durability with item hover name.
  - `low_threshold` (**Low Threshold (%)**, Int `5`–`50` step `5`, default `20`): Red highlight threshold.

### 12. Crosshair (`crosshair`)
- **Default Position**: `(0.50, 0.50)`
- **Behavior**: Replaces the vanilla crosshair (via `GuiMixin.renderCrosshair`) with a flat-design NanoVG crosshair.
- **Module Settings**:
  - `style` (**Style**, Enum: `PLUS` / `DOT` / `CIRCLE` / `T_SHAPE`, default `PLUS`): Crosshair geometry.
  - `gap` (**Gap**, Double `0.0`–`16.0` step `0.5`, default `3.0`): Center gap in pixels.
  - `thickness` (**Thickness**, Double `1.0`–`6.0` step `0.5`, default `2.0`): Stroke thickness in pixels.
  - `length` (**Length**, Double `2.0`–`20.0` step `0.5`, default `6.0`): Arm length or circle radius.
  - `outline` (**Outline**, Boolean, default `true`): 1px dark outline (`0xCC000000`).
  - `color` (**Color**, Color ARGB, default `0xFFF5F5F5`): Base crosshair color.
  - `dynamic_indicator` (**Dynamic Hit/Cooldown**, Boolean, default `true`): Highlights with theme accent when targeting an entity and shows attack cooldown bar + gap expansion.

---

## Quality of Life (QoL) Modules (2)

### Toggle Sprint (`toggle_sprint`)
- **Behavior**: Holds `client.options.keySprint` when in-world, no screen is open, and the player is not sneaking (`!isShiftKeyDown()`). Releases sprint on disable or when out of world.
- **Settings**:
  - `show_hud_indicator` (**Show HUD Indicator**, Boolean, default `true`): Renders `[Sprinting (Toggled)]` at bottom-left (`(12, screenH - boxH - 12)`).
  - `persist_across_worlds` (**Persist Across Worlds**, Boolean, default `true`): Keeps Toggle Sprint active when leaving or switching worlds.

### Smooth Zoom (`zoom`)
- **Default State**: Enabled (`true`), bound to `C` (`GLFW_KEY_C`).
- **Behavior**: Hooks `GameRendererMixin.getFov` and `MouseHandlerMixin` (`onScroll`, `turnPlayer`) to provide smooth `dt`-interpolated FOV zoom, scroll-wheel magnification (`5.0`° minimum FOV, `3.0`° step), and proportional mouse sensitivity scaling.
- **Settings**:
  - `mode` (**Mode**, Enum: `HOLD` / `TOGGLE`, default `HOLD`): Hold key or press to toggle.
  - `target_fov` (**Target FOV**, Double `10.0`–`60.0` step `1.0`, default `30.0`): Target FOV while zoomed.
  - `smooth_zoom` (**Smooth Zoom**, Boolean, default `true`): Smoothly interpolates FOV transitions.
  - `smooth_speed` (**Smooth Speed**, Double `1.0`–`30.0` step `0.5`, default `12.0`): Interpolation speed.
  - `scroll_to_zoom` (**Scroll to Zoom**, Boolean, default `true`): Adjust zoom magnification with scroll wheel.
  - `scale_sensitivity` (**Scale Sensitivity**, Boolean, default `true`): Scales mouse sensitivity proportionally to zoom level.

---

## Screens & Customization

### Foxzering Title Screen (`FoxzeringTitleScreen`)
Replaces the vanilla `TitleScreen` via `MinecraftMixin.setScreen`. Features a `#101510` canvas with a subtle animated geometric grid, `FOXZERING` branding, `1.0.0 • MC 1.21.11` badge, primary actions (**Singleplayer**, **Multiplayer**, **Foxzering Settings**, **Minecraft Settings**, **Quit Game**), and secondary pills (**Language**, **Accessibility**, **Realms**, **Screenshots**).

### Settings GUI (`FoxzeringSettingsScreen`)
Opened with **`Right Shift`** (default) or from the Title Screen:
- **Sidebar Tabs**: `All Modules`, `HUD`, `Visuals`, `Quality of Life`, `Appearance`, `Profiles`, `Settings`.
- **Search & Module Detail**: Live search filtering across module names/descriptions; click a card to configure settings (`ToggleWidget`, `SliderWidget`, `EnumCycleWidget`, `ColorPickerWidget`, `KeybindWidget`).
- **Appearance**: Switch between **Foxzering Obsidian** (`obsidian`), **Carbon Slate** (`carbon_slate`), and **High-Contrast** (`high_contrast`).
- **Profiles**: Create, switch, delete (non-default), and **Export B64** / **Import B64** profiles via clipboard (also supports JSON string and file import/export in `ConfigManager`).
- **Settings**: Quick buttons for **Open HUD Editor**, **Open Config Folder**, and **Open Screenshot Manager**.

### HUD Editor (`HudEditorScreen`)
- Drag-and-drop any of the 12 HUD modules with normalized `(0.0`–`1.0)` coordinates.
- 6x6 corner handles for resizing scale (`0.5x`–`2.5x`).
- Toggleable `8px` snap-to-grid and `4px` center/edge alignment guide lines.
- Right-click context menu to toggle module visibility or reset position.
- Top toolbar for **Reset All**, **Grid**, **Profile** cycling, and **Save & Close**.

### Screenshot Manager (`ScreenshotManagerScreen`)
- Scans `screenshots/` newest-first and loads thumbnails asynchronously (`MAX_UPLOADS_PER_FRAME = 3`) via `NativeImage` + `DynamicTexture` + NanoVG image handles (freed in `removed()`).
- Kinetic-scrolling grid view and full-size preview mode with **Copy to Clipboard**, two-step **Delete** confirmation, **Open Folder**, and **Back**.

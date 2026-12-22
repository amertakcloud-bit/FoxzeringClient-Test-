# Installation & Building from Source

## Prerequisites

The following exact versions are defined in `gradle.properties` and `src/main/resources/fabric.mod.json`:

| Requirement | Version |
| --- | --- |
| **Minecraft** | `1.21.11` |
| **Fabric Loader** | `>= 0.20.1` |
| **Fabric API** | `0.141.6+1.21.11` |
| **Java** | `21` or newer (`JavaVersion.VERSION_21`) |

> **Note:** `build.gradle` bundles `org.lwjgl:lwjgl-nanovg:3.3.3` (and `natives-windows` for Windows) directly inside the built mod JAR via `include`, so no external NanoVG download is required.

---

## Building from Source

1. Clone or open the repository root (`foxzering-client-client-template-1.21.11/`).
2. Run the Gradle build using the included wrapper:

   **Windows (PowerShell / CMD):**
   ```powershell
   .\gradlew.bat build
   ```

   **macOS / Linux:**
   ```bash
   ./gradlew build
   ```

3. Once the build succeeds, the compiled mod JARs are output to `build/libs/`:
   - `foxzering-client-1.0.0.jar` (main remapped mod JAR to install)
   - `foxzering-client-1.0.0-sources.jar` (sources archive)

To launch a development test client directly from Gradle:
```powershell
.\gradlew.bat runClient
```

---

## Installing the Built JAR

1. Install **Fabric Loader (`>= 0.20.1`)** for **Minecraft `1.21.11`** using the official Fabric Installer.
2. Download **Fabric API (`0.141.6+1.21.11`)** and place it in your `.minecraft/mods/` directory.
3. Copy `build/libs/foxzering-client-1.0.0.jar` into `.minecraft/mods/`.
4. Launch Minecraft `1.21.11` with the Fabric profile.

---

## Configuration Directory

Foxzering Client stores all configuration files under:

```text
<minecraft-game-dir>/config/foxzering-client/
├── meta.json             # Tracks the currently active profile name
├── default.json          # Default profile configuration
└── profiles/
    └── <name>.json       # Additional named profiles (alphanumeric, '-', '_', max 48 chars)
```

### Persistence & Recovery Behavior (`ConfigManager`)

- **Atomic Writes**: Configurations are written to a `.tmp` file first and moved atomically (`ATOMIC_MOVE` / `REPLACE_EXISTING`) to prevent partial writes on crash.
- **Shutdown Saving**: Config is automatically saved on `ClientLifecycleEvents.CLIENT_STOPPING` and via a JVM shutdown hook (`Foxzering-Config-Shutdown`).
- **Corruption Recovery**: If a JSON file fails to parse, Foxzering backs it up as `<filename>.corrupt.<yyyyMMdd-HHmmss>` (UTC) and restores safe defaults.
- **Schema**: Config files include `"schemaVersion": 1`, `"theme"`, and per-module `"enabled"`, `"keyCode"`, and `"settings"` objects.

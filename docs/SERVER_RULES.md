# Fair-Play & Server Compatibility

## Fair-Play Compliance Statement

Foxzering Client is designed strictly as a **legitimate, fair-play client-side utility mod** for Minecraft `1.21.11`.

Foxzering Client contains **zero**:
- Combat automation (no KillAura, TriggerBot, AimAssist, or AutoSoup/AutoTotem)
- Reach, hitbox, or knockback modifications
- Auto-clickers, macro click generators, or artificial CPS boosting
- Movement exploits (no Fly, Speed, Step, Jesus, Scaffold, or Bhop)
- Packet manipulation, blink, or anti-cheat bypasses
- X-Ray, ESP, Tracers, or player/entity wallhacks

### How Modules Interact with Minecraft

| Component | Mechanism | Server-Safe? |
| --- | --- | --- |
| **HUD Modules (12)** | Read-only client telemetry (FPS, raw mouse click timestamps, player coordinates/biome/yaw, armor/item durability, potion effects, ping from `PlayerInfo`, system/world time, custom NanoVG crosshair). | Yes — purely visual client overlays. |
| **Toggle Sprint** | Sets standard `Minecraft.getInstance().options.keySprint.setDown(...)` while in-world and not sneaking. | Yes — equivalent to holding the vanilla sprint key. |
| **Smooth Zoom** | Adjusts local camera FOV in `GameRendererMixin.getFov` and scales local mouse sensitivity in `MouseHandlerMixin.turnPlayer`. | Yes — purely client-side camera/input scaling. |
| **Screenshot Manager** | Reads/manages local PNG files in `screenshots/`. | Yes — local filesystem only. |

---

## Server Compatibility Notes

- **Vanilla, Paper, Purpur, Fabric, & Spigot Servers**: Fully compatible; requires no server-side mod installation (`"environment": "client"` in `fabric.mod.json`).
- **Competitive PvP Networks**: Designed to comply with standard PvP server rules (HUD overlays, Toggle Sprint, and Optifine-style Zoom). Always verify specific server rules if a network restricts Toggle Sprint or custom crosshairs.
- **Sodium & Iris Shaders**: `UiRenderer` saves and restores OpenGL state (VAO, shader program, array/element/pixel-unpack buffers, active texture, 2D texture binding, blend func/state, cull face, depth test, stencil test, scissor test, viewport, scissor box, and color mask) around every NanoVG frame for clean compatibility with Sodium and Iris.

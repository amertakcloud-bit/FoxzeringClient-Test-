# Porting status: 1.21.11 -> 26.3 (NOT compiled, does not work yet)

Done: rebrand, template build setup, mod icon, part of the API renames.

Remaining (needs a real Gradle build against 26.3):
1. ui/render/UiRenderer + FontManager: NanoVG uses OpenGL classes that moved to com.mojang.renderpearl.
   26.x GUI is deferred (extract, then render), so NanoVG drawing must be queued and flushed after the GUI renders.
   NanoVG also requires the OpenGL backend, not Vulkan.
2. Input: remaining GLFW calls -> InputConstants / SDL3 (keybind widget, screens, mouse buttons are 1-based).
3. Mixins: setScreen moved to Gui; crosshair rendering and GameRenderer FOV targets must be re-checked.
4. Screens/HUD: remaining method signature changes reported by the compiler.
5. Check lwjgl_version in gradle.properties.

Build: ./gradlew build (JDK 25)

# NovaClient — Studio

Windows-first standalone launcher and visual configuration preview for the NovaClient Minecraft Java 26.4.1 project.

![Nova Studio desktop preview showing the simulated arena and effect controls](docs/studio-preview.jpg)

## Run

Requirements: JDK 25 and Gradle 8.14+ (use a Gradle version that supports your installed JDK).

```powershell
gradle run
```

## Visual studio

- Original dark interface with four selectable accent palettes (Amethyst, Glacier, Ember, Mint), animated switches, module categories and search.
- Interactive synthetic arena with configurable ESP frame styles, tracers, brightness, name tags, animated hit rings and sparks, ambient particles, crosshair, target health card, module list, keystrokes and session statistics.
- Change a preview module's switch and settings to see the result immediately. Use **Motion** to freeze decorative animations and **Interface & HUD settings** to configure the overlay.
- Existing combat, player and movement configuration entries are retained, but explicitly labeled **CONFIG ONLY**. The preview does not hook Minecraft, inspect player data, send input or enable in-game cheats.
- Validated decimal sliders, options and switches, automatic local persistence, per-module reset, full-profile reset, import and export under **Profiles**.

Local settings are stored in `~/.novaclient/config.properties`. Exporting a profile writes a portable properties file; importing replaces the current local configuration after confirmation.

## Opt-in JVM attachment (0.2.0)

The installed Windows launcher includes an **Inject** button. It discovers local Java processes with the vanilla Minecraft main class, and loads only its own manifest-declared NovaClient Java agent.

For a local Minecraft Java instance that you own, explicitly allow attachment in its JVM options:

```
-Dnovaclient.allowAttach=true -XX:+EnableDynamicAgentLoading
```

Restart the game with those parameters, open the NovaClient launcher and choose **Inject** → **Refresh** → select the Minecraft PID → **Inject**. The agent validates the target and opt-in again and displays a separate Nova Studio preview window running in the game JVM. It does not modify game classes, inject native code, read game data, render overlays inside Minecraft, or implement in-game modules. The agent remains loaded until the game exits. Its attached preview uses a separate local profile.

The target must have a compatible Java 25 JVM and allow local JVM attachment. Do not use this on servers without permission; no protection bypass is included. Only the vanilla main entry point is supported.

## Verification

```powershell
gradle smokeTest attachSmokeTest
```

The dependency-free headless smoke test covers configuration validation, fractional settings, saving/loading, resets and verifies that changing a preview module changes the rendered image.

The Windows EXE workflow builds the branch and runs both tests before packaging. The attach test uses a synthetic spawned JVM, verifies the explicit opt-in requirement and validates successful agent initialization in headless mode.

## Scope

This is a desktop UI, opt-in JVM agent and synthetic renderer, not a Minecraft modification with game hooks. Game integration remains a separate milestone. It does not bypass authentication or distribute Mojang game files. If game integration is added later, use it only in single-player worlds or on servers where you have permission.

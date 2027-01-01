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

## Verification

```powershell
gradle check
```

The dependency-free headless smoke test covers configuration validation, fractional settings, saving/loading, resets and verifies that changing a preview module changes the rendered image.

The Windows EXE workflow still packages the desktop application on pushes to `main`.

## Scope

This is a desktop UI and synthetic renderer, not a Minecraft mod or game client. Game integration remains a separate milestone. It does not bypass authentication or distribute Mojang game files. If game integration is added later, use it only in single-player worlds or on servers where you have permission.

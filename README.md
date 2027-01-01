# NovaClient 26.4.1 — starter project

Windows-first standalone launcher/UI prototype for Minecraft Java 26.4.1.

## Requirements
- JDK 25
- Gradle 8.14+ (or use the Gradle wrapper generated locally)

## Run
```powershell
gradle run
```

## Current scope
This first milestone is the standalone desktop shell:
- dark, resizable client window
- category navigation
- module toggles and searchable module list
- per-module settings panel
- JSON-like local preferences stored in `~/.novaclient/config.properties`

The game integration is intentionally not represented as complete: the modules in this milestone are UI/configuration entries, not working in-game cheats. The next milestone is the Minecraft 26.4.1 client integration and render/input hooks. Use only in single-player worlds or servers where you have permission.

## Version notes
Minecraft Java 26.4.1 is an official release. It requires Java 25. The game itself must be obtained through the official Minecraft Launcher and a valid account; this project does not bypass authentication or distribute Mojang game files.

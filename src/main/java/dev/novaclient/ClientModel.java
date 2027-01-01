package dev.novaclient;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Settings for the standalone configuration/preview shell; no game hooks. */
final class ClientModel {
    enum Kind { NUMBER, CHOICE, SWITCH }
    record Setting(String id, String label, Kind kind, String defaultValue,
                   double min, double max, double step, String unit, List<String> options) {
        static Setting number(String id, String label, double lo, double hi, double step, double value, String unit) {
            return new Setting(id, label, Kind.NUMBER, Double.toString(value), lo, hi, step, unit, List.of());
        }
        static Setting choice(String id, String label, String value, String... options) {
            return new Setting(id, label, Kind.CHOICE, value, 0, 0, 0, "", List.of(options));
        }
        static Setting toggle(String id, String label, boolean value) {
            return new Setting(id, label, Kind.SWITCH, Boolean.toString(value), 0, 0, 0, "", List.of());
        }
        String normalize(String value) {
            if (value == null) return defaultValue;
            return switch (kind) {
                case SWITCH -> value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")
                        ? Boolean.toString(Boolean.parseBoolean(value)) : defaultValue;
                case CHOICE -> options.contains(value) ? value : defaultValue;
                case NUMBER -> {
                    double n;
                    try { n = Double.parseDouble(value); } catch (NumberFormatException ex) { yield defaultValue; }
                    if (!Double.isFinite(n)) yield defaultValue;
                    n = Math.max(min, Math.min(max, n));
                    n = Math.max(min, Math.min(max, min + Math.round((n - min) / step) * step));
                    yield Double.toString(n);
                }
            };
        }
        String display(String value) {
            if (kind != Kind.NUMBER) return value;
            double n = Double.parseDouble(value);
            return (step < 1 ? String.format(Locale.ROOT, "%.1f", n) : String.format(Locale.ROOT, "%.0f", n)) + unit;
        }
    }

    record Module(String name, String category, String description, boolean visual, boolean defaultEnabled,
                  List<Setting> settings) {
        String id() { return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"); }
        Setting setting(String key) {
            return settings.stream().filter(s -> s.id().equals(key)).findFirst().orElseThrow();
        }
    }

    static final List<String> CATEGORIES = List.of("All", "Combat", "Visuals", "Movement", "Player", "Interface", "Misc");
    static final List<String> THEMES = List.of("Amethyst", "Glacier", "Ember", "Mint");
    final List<Module> modules = new ArrayList<>();
    private final Properties values = new Properties();
    final Path path;

    ClientModel(Path path) {
        this.path = path;
        add("KillAura", "Combat", "Target selection and attack timing profile.", false, false,
                num("range", "Attack range", 3, 6, .1, 4.2, " blocks"), num("speed", "Aim speed", 1, 100, 1, 65, "%"),
                choice("rotation", "Rotation", "Smooth", "Smooth", "Instant", "Silent"),
                choice("priority", "Target priority", "Distance", "Distance", "Health", "Angle"),
                choice("targets", "Targets", "Players", "Players", "Players + mobs", "All entities"));
        add("AimAssist", "Combat", "Aim assistance preferences and target filters.", false, false,
                num("range", "Range", 3, 6, .1, 4.2, " blocks"), num("speed", "Aim speed", 1, 100, 1, 65, "%"),
                num("fov", "Field of view", 15, 180, 5, 65, "°"), choice("targets", "Targets", "Players", "Players", "Players + mobs", "All entities"));
        add("AutoClicker", "Combat", "Click timing configuration.", false, false,
                choice("button", "Mouse button", "Left", "Left", "Right", "Both"), num("cps", "Clicks per second", 1, 20, 1, 9, " CPS"));
        add("Criticals", "Combat", "Critical-hit behavior preferences.", false, false, choice("mode", "Mode", "Default", "Default", "Custom"));
        add("X-Ray", "Visuals", "Ore palette and visibility configuration only.", false, false,
                choice("preset", "Preset", "Balanced", "Balanced", "Ores only", "Custom"), sw("diamond", "Diamond", true), sw("debris", "Ancient debris", true),
                sw("emerald", "Emerald", true), sw("gold", "Gold", true), sw("iron", "Iron", true), sw("redstone", "Redstone", true));
        add("ESP", "Visuals", "Draw a configurable frame on the preview dummy.", true, false,
                choice("style", "Outline style", "Corners", "Corners", "Box", "Glow"), num("opacity", "Opacity", 10, 100, 5, 85, "%"),
                num("width", "Line width", 1, 4, .5, 1.5, " px"));
        add("Tracers", "Visuals", "Connect the center of the demo arena to its dummy.", true, false,
                choice("origin", "Line origin", "Bottom", "Bottom", "Center"), num("opacity", "Opacity", 10, 100, 5, 70, "%"),
                num("width", "Line width", 1, 4, .5, 1.5, " px"));
        add("FullBright", "Visuals", "Adjust brightness in the preview scene.", true, false,
                num("brightness", "Brightness", 10, 100, 5, 60, "%"));
        add("NameTags", "Visuals", "Labels above the simulated training dummy.", true, true,
                sw("health", "Show health", true), sw("distance", "Show distance", true));
        add("HitEffects", "Visuals", "Pulse rings and sparks in the demo arena.", true, true,
                choice("effect", "Effect", "Nova", "Nova", "Sparks", "Pulse"), num("intensity", "Intensity", 10, 100, 5, 70, "%"),
                num("speed", "Pulse speed", 20, 200, 10, 100, "%"), num("radius", "Burst radius", 30, 95, 5, 70, " px"),
                num("sparks", "Spark count", 6, 30, 2, 16, ""), choice("color", "Palette", "Theme", "Theme", "White", "Warm"));
        add("Particles", "Visuals", "Animated ambient particles in the preview.", true, true,
                num("density", "Density", 10, 100, 5, 45, "%"), num("speed", "Drift speed", 10, 100, 5, 40, "%"));
        add("Sprint", "Movement", "Sprint preference.", false, false, choice("mode", "Mode", "Default", "Default", "Custom"));
        add("NoFall", "Movement", "Fall-damage preference.", false, false, choice("mode", "Mode", "Default", "Default", "Custom"));
        add("AutoTool", "Player", "Tool selection preferences.", false, false, choice("mode", "Mode", "Default", "Default", "Custom"));
        add("HUD", "Interface", "Overlay layout and active preview module list.", true, true,
                sw("watermark", "Watermark", true), sw("modules", "Active modules", true),
                choice("position", "List side", "Right", "Right", "Left"), num("opacity", "Overlay opacity", 20, 100, 5, 90, "%"));
        add("TargetHUD", "Interface", "Simulated target card with health indicator.", true, true,
                choice("style", "Health style", "Gradient", "Gradient", "Solid", "Segments"), num("opacity", "Card opacity", 20, 100, 5, 95, "%"));
        add("Crosshair", "Interface", "Custom reticle for the preview.", true, false,
                num("size", "Arm length", 3, 16, 1, 7, " px"), num("gap", "Center gap", 1, 10, 1, 4, " px"),
                sw("dot", "Center dot", true), choice("color", "Color", "Accent", "Accent", "White"));
        add("Keystrokes", "Interface", "Demonstration movement-key overlay.", true, true,
                sw("mouse", "Show mouse buttons", true), num("opacity", "Opacity", 20, 100, 5, 85, "%"));
        add("SessionStats", "Interface", "Elapsed preview time and configured module count.", true, false,
                sw("time", "Elapsed preview time", true), sw("count", "Enabled entries", true));
        add("Config Manager", "Misc", "Import, export and reset local profiles.", false, false);
    }

    private static Setting num(String id, String label, double min, double max, double step, double value, String unit) {
        return Setting.number(id, label, min, max, step, value, unit);
    }
    private static Setting choice(String id, String label, String value, String... options) {
        return Setting.choice(id, label, value, options);
    }
    private static Setting sw(String id, String label, boolean value) { return Setting.toggle(id, label, value); }

    private void add(String name, String category, String description, boolean visual, boolean enabled, Setting... settings) {
        modules.add(new Module(name, category, description, visual, enabled, List.of(settings)));
    }

    Module module(String name) { return modules.stream().filter(m -> m.name().equals(name)).findFirst().orElseThrow(); }
    boolean isEnabled(Module m) { return Boolean.parseBoolean(values.getProperty("enabled." + m.id(), Boolean.toString(m.defaultEnabled()))); }
    boolean isEnabled(String name) { return isEnabled(module(name)); }
    void toggle(Module m, boolean enabled) { values.setProperty("enabled." + m.id(), Boolean.toString(enabled)); }
    String value(Module m, Setting s) { return s.normalize(values.getProperty("setting." + m.id() + "." + s.id())); }
    void set(Module m, Setting s, String v) { values.setProperty("setting." + m.id() + "." + s.id(), s.normalize(v)); }
    String value(String module, String setting) { Module m = module(module); return value(m, m.setting(setting)); }
    boolean on(String module, String setting) { return Boolean.parseBoolean(value(module, setting)); }
    double number(String module, String setting) { return Double.parseDouble(value(module, setting)); }
    String theme() { String t = values.getProperty("appearance.theme", THEMES.getFirst()); return THEMES.contains(t) ? t : THEMES.getFirst(); }
    void theme(String theme) { if (THEMES.contains(theme)) values.setProperty("appearance.theme", theme); }
    boolean motion() { return Boolean.parseBoolean(values.getProperty("appearance.motion", "true")); }
    void motion(boolean enabled) { values.setProperty("appearance.motion", Boolean.toString(enabled)); }
    long enabledCount() { return modules.stream().filter(m -> !m.name().equals("Config Manager")).filter(this::isEnabled).count(); }
    void reset(Module m) {
        values.remove("enabled." + m.id());
        for (Setting s : m.settings()) values.remove("setting." + m.id() + "." + s.id());
    }
    void reset() { values.clear(); }

    void load() throws IOException { if (Files.exists(path)) read(path); }
    void read(Path source) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(source)) { p.load(in); }
        catch (IllegalArgumentException ex) { throw new IOException("Malformed profile", ex); }
        Properties clean = new Properties();
        for (Module m : modules) {
            String key = "enabled." + m.id();
            String b = p.getProperty(key);
            if ("true".equalsIgnoreCase(b) || "false".equalsIgnoreCase(b)) clean.setProperty(key, b.toLowerCase(Locale.ROOT));
            for (Setting s : m.settings()) {
                key = "setting." + m.id() + "." + s.id();
                if (p.containsKey(key)) clean.setProperty(key, s.normalize(p.getProperty(key)));
            }
        }
        String theme = p.getProperty("appearance.theme");
        if (THEMES.contains(theme == null ? "" : theme)) clean.setProperty("appearance.theme", theme);
        String motion = p.getProperty("appearance.motion");
        if ("true".equalsIgnoreCase(motion) || "false".equalsIgnoreCase(motion)) clean.setProperty("appearance.motion", motion.toLowerCase(Locale.ROOT));
        values.clear();
        values.putAll(clean);
    }
    void save() throws IOException { write(path); }
    void write(Path destination) throws IOException {
        destination = destination.toAbsolutePath();
        Path parent = destination.getParent();
        Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, ".nova-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temp)) { values.store(out, "NovaClient desktop preview"); }
            try { Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}

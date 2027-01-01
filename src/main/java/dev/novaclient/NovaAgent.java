package dev.novaclient;

import java.awt.GraphicsEnvironment;
import java.lang.instrument.Instrumentation;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

/** Opt-in agent for a locally owned Minecraft Java JVM. No bytecode transformation or game hooks. */
public final class NovaAgent {
    static final String OPT_IN = "novaclient.allowAttach";
    static final String STATUS = "novaclient.agent.status";
    static final String MINECRAFT_MAIN = "net.minecraft.client.main.Main";
    private static volatile boolean started;

    private NovaAgent() {}

    static boolean minecraftCommand(String command) {
        return command != null && (command.equals(MINECRAFT_MAIN) || command.startsWith(MINECRAFT_MAIN + " "));
    }

    public static synchronized void agentmain(String ignored, Instrumentation instrumentation) {
        if (!minecraftCommand(System.getProperty("sun.java.command")) ||
                !Boolean.getBoolean(OPT_IN) ||
                !ManagementFactory.getRuntimeMXBean().getInputArguments().contains("-XX:+EnableDynamicAgentLoading")) {
            throw new IllegalStateException("NovaClient requires an explicitly opted-in local Minecraft JVM.");
        }
        if (started) return;
        started = true;
        System.setProperty(STATUS, "starting");
        if (GraphicsEnvironment.isHeadless()) {
            System.setProperty(STATUS, "attached-headless");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                Path profile = Path.of(System.getProperty("user.home"), ".novaclient", "attached-config.properties");
                new Launcher(profile, true).show();
                System.setProperty(STATUS, "attached-preview");
            } catch (RuntimeException | LinkageError error) {
                System.setProperty(STATUS, "preview-failed");
            }
        });
    }
}

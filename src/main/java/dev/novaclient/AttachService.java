package dev.novaclient;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.jar.JarFile;

/** Only loads this application's own manifest-declared agent, into a consenting local JVM. */
final class AttachService {
    record Candidate(String pid) {
        @Override public String toString() { return "Minecraft Java  ·  PID " + pid; }
    }

    List<Candidate> candidates() {
        List<Candidate> candidates = new ArrayList<>();
        for (VirtualMachineDescriptor descriptor : VirtualMachine.list()) {
            // Do not display or retain the JVM command-line arguments (may contain login data).
            if (NovaAgent.minecraftCommand(descriptor.displayName())) candidates.add(new Candidate(descriptor.id()));
        }
        return List.copyOf(candidates);
    }

    String attach(Candidate candidate) throws Exception {
        Path jar;
        try {
            jar = Path.of(AttachService.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (Exception ex) {
            throw new IOException("Cannot locate the installed NovaClient JAR.", ex);
        }
        if (!Files.isRegularFile(jar)) throw new IOException("Run the installed application, not the IDE classes directory.");
        try (JarFile self = new JarFile(jar.toFile())) {
            if (self.getManifest() == null ||
                !NovaAgent.class.getName().equals(self.getManifest().getMainAttributes().getValue("Agent-Class"))) {
                throw new IOException("The installed JAR has no NovaClient agent manifest.");
            }
        }

        // Re-discover the selected process immediately before attaching.
        if (!candidates().contains(candidate)) throw new IOException("The selected Minecraft process is no longer available.");
        VirtualMachine vm = VirtualMachine.attach(candidate.pid());
        try {
            Properties properties = vm.getSystemProperties();
            if (!NovaAgent.minecraftCommand(properties.getProperty("sun.java.command"))) {
                throw new IOException("Selected process is not the supported Minecraft Java entry point.");
            }
            if (!"true".equals(properties.getProperty(NovaAgent.OPT_IN))) {
                throw new IOException("Target has not opted in to NovaClient attachment. Restart with the documented JVM arguments.");
            }
            String previous = properties.getProperty(NovaAgent.STATUS, "");
            if ("attached-preview".equals(previous) || "attached-headless".equals(previous)) return "Already attached: " + previous;
            if ("preview-failed".equals(previous)) throw new IOException("Agent already loaded but its preview failed; restart the game.");
            if (!"starting".equals(previous)) vm.loadAgent(jar.toAbsolutePath().toString());
            for (int attempt = 0; attempt < 30; attempt++) {
                String status = vm.getSystemProperties().getProperty(NovaAgent.STATUS, "");
                if ("attached-preview".equals(status) || "attached-headless".equals(status)) return status;
                if ("preview-failed".equals(status)) throw new IOException("Agent loaded, but the preview window failed to open.");
                Thread.sleep(200);
            }
            throw new IOException("Agent did not confirm preview readiness within six seconds.");
        } finally {
            vm.detach();
        }
    }
}

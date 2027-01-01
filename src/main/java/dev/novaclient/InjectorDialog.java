package dev.novaclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Non-blocking, explicit process picker. Never attaches automatically. */
final class InjectorDialog extends JDialog {
    private final AttachService service = new AttachService();
    private final DefaultListModel<AttachService.Candidate> candidates = new DefaultListModel<>();
    private final JList<AttachService.Candidate> list = new JList<>(candidates);
    private final JTextArea log = new JTextArea(5, 37);
    private final JButton refresh = new JButton("Refresh");
    private final JButton inject = new JButton("Inject");
    private boolean busy;

    InjectorDialog(Window owner) {
        super(owner, "NovaClient  /  JVM Attach", ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Palette.SURFACE); panel.setBorder(new EmptyBorder(18,18,18,18));
        JLabel label = new JLabel("<html><b>Select a running Minecraft Java process</b><br>Only a JVM explicitly configured to allow NovaClient can be attached.<br>The agent opens a preview window; it does not render inside the game.</html>");
        label.setForeground(Palette.TEXT);
        panel.add(label, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(Palette.FIELD); list.setForeground(Palette.TEXT);
        list.setSelectionBackground(Palette.of("Amethyst").accent()); list.setSelectionForeground(Palette.BG);
        JPanel center = new JPanel(new BorderLayout(0,9)); center.setOpaque(false);
        JScrollPane processes = new JScrollPane(list); processes.setPreferredSize(new Dimension(490,130));
        center.add(processes, BorderLayout.CENTER);
        log.setEditable(false); log.setLineWrap(true); log.setWrapStyleWord(true);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        log.setBackground(Palette.BG); log.setForeground(Palette.MUTED);
        log.setBorder(new EmptyBorder(7,7,7,7));
        center.add(new JScrollPane(log), BorderLayout.SOUTH);
        panel.add(center, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT)); buttons.setOpaque(false);
        buttons.add(refresh); buttons.add(inject); panel.add(buttons, BorderLayout.SOUTH);
        refresh.addActionListener(e -> scan()); inject.addActionListener(e -> attach());
        list.addListSelectionListener(e -> updateButtons());
        setContentPane(panel); pack(); setLocationRelativeTo(owner);
        scan();
    }

    private void updateButtons() { refresh.setEnabled(!busy); inject.setEnabled(!busy && list.getSelectedValue() != null); }
    private void append(String text) { log.append(text + "\n"); log.setCaretPosition(log.getDocument().getLength()); }
    private void scan() {
        busy=true; updateButtons(); append("Searching for local Minecraft JVMs…");
        new SwingWorker<List<AttachService.Candidate>,Void>() {
            protected List<AttachService.Candidate> doInBackground() { return service.candidates(); }
            protected void done() {
                try { candidates.clear(); for (var c : get()) candidates.addElement(c);
                    append(candidates.isEmpty() ? "No supported Minecraft JVM found." : candidates.size()+" process(es) found. Select one.");
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); append("Scan interrupted."); }
                catch (ExecutionException ex) { append("Scan failed: " + safeError(ex.getCause())); }
                finally { busy=false; updateButtons(); }
            }
        }.execute();
    }

    private void attach() {
        var selected = list.getSelectedValue(); if (selected == null || busy) return;
        int choice = JOptionPane.showConfirmDialog(this,
                "Attach NovaClient's own preview agent to PID "+selected.pid()+"?\nOnly use a local game you own and have opted in.",
                "Confirm JVM attachment", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        busy=true; updateButtons(); append("Attaching to PID " + selected.pid() + "…");
        new SwingWorker<String,Void>() {
            protected String doInBackground() throws Exception { return service.attach(selected); }
            protected void done() {
                try { append("Success: " + get()); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); append("Attachment interrupted."); }
                catch (ExecutionException ex) { append("Attachment failed: " + safeError(ex.getCause())); }
                finally { busy=false; updateButtons(); }
            }
        }.execute();
    }

    private static String safeError(Throwable error) {
        if (error == null) return "Unknown error";
        // Avoid exposing process arguments, access tokens, or arbitrary stack traces in the UI.
        if (error instanceof java.io.IOException && error.getMessage() != null &&
            (error.getMessage().startsWith("Target has not opted in") || error.getMessage().startsWith("The selected") ||
             error.getMessage().startsWith("Selected process") || error.getMessage().startsWith("Agent ") ||
             error.getMessage().startsWith("Run the installed") || error.getMessage().startsWith("Cannot locate") ||
             error.getMessage().startsWith("The installed"))) return error.getMessage();
        return error.getClass().getSimpleName() + " — check JVM opt-in, Java version, and permissions.";
    }
}

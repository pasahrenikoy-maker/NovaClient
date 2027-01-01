package dev.novaclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;
import java.util.List;

public final class Launcher {
    private static final Color BG = new Color(14, 16, 23);
    private static final Color PANEL = new Color(23, 26, 36);
    private static final Color PANEL2 = new Color(30, 34, 47);
    private static final Color TEXT = new Color(235, 238, 248);
    private static final Color MUTED = new Color(139, 148, 170);
    private static final Color ACCENT = new Color(126, 91, 255);
    private final Map<String, Boolean> enabled = new HashMap<>();
    private final Map<String, String> category = new LinkedHashMap<>();
    private final JPanel moduleList = new JPanel();
    private final JPanel settings = new JPanel(new BorderLayout(8, 8));
    private String selected = "KillAura";
    private String activeCategory = "Combat";
    private final JLabel status = new JLabel("  READY  •  Minecraft Java 26.4.1");

    private final Map<String, String> descriptions = Map.ofEntries(
        Map.entry("KillAura", "Target selection, rotation mode, range and attack timing."),
        Map.entry("AimAssist", "Adjustable aim assistance and target filters."),
        Map.entry("AutoClicker", "Configurable left/right click intervals."),
        Map.entry("Criticals", "Critical-hit behavior settings."),
        Map.entry("X-Ray", "Ore visibility profile and block whitelist."),
        Map.entry("ESP", "Player/entity boxes, health and distance labels."),
        Map.entry("Tracers", "Lines to selected entities."),
        Map.entry("FullBright", "Brightness and gamma presentation."),
        Map.entry("HUD", "Toggleable on-screen module list and status widgets."),
        Map.entry("Sprint", "Automatic sprint preference."),
        Map.entry("NoFall", "Fall-damage prevention profile."),
        Map.entry("AutoTool", "Tool selection preferences."),
        Map.entry("TargetHUD", "Target information panel.")
    );

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Launcher().show());
    }

    private Launcher() {
        add("Combat", "KillAura", "AimAssist", "AutoClicker", "Criticals");
        add("Visuals", "X-Ray", "ESP", "Tracers", "FullBright", "HUD", "TargetHUD");
        add("Movement", "Sprint", "NoFall");
        add("Player", "AutoTool");
        add("Misc", "Config Manager");
        enabled.put("HUD", true);
    }

    private void add(String cat, String... names) {
        for (String n : names) { category.put(n, cat); enabled.putIfAbsent(n, false); }
    }

    private void show() {
        JFrame frame = new JFrame("NOVA CLIENT  •  26.4.1");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(980, 650));
        frame.setSize(1180, 760);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BG);
        frame.setLayout(new BorderLayout());

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG);
        top.setBorder(new EmptyBorder(20, 24, 16, 24));
        JLabel logo = new JLabel("NOVA  <span>CLIENT</span>");
        logo.setText("N O V A   /   CLIENT");
        logo.setForeground(TEXT);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel ver = new JLabel("MINECRAFT JAVA 26.4.1     •     BUILD 0.1.0");
        ver.setForeground(MUTED);
        ver.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        top.add(logo, BorderLayout.WEST);
        top.add(ver, BorderLayout.EAST);
        frame.add(top, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setBackground(BG);
        body.setBorder(new EmptyBorder(0, 20, 16, 20));

        JPanel nav = new JPanel();
        nav.setBackground(PANEL);
        nav.setPreferredSize(new Dimension(176, 0));
        nav.setBorder(new EmptyBorder(18, 12, 18, 12));
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        JLabel navTitle = label("NAVIGATION", 10, MUTED, Font.BOLD);
        nav.add(navTitle); nav.add(Box.createVerticalStrut(12));
        for (String cat : List.of("Combat", "Visuals", "Movement", "Player", "Misc")) {
            JButton b = new JButton(cat);
            styleButton(b, false);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.addActionListener(e -> { activeCategory = cat; refreshModules(); });
            nav.add(b); nav.add(Box.createVerticalStrut(7));
        }
        nav.add(Box.createVerticalGlue());
        JLabel note = label("NOVA CLIENT\nPRIVATE BUILD", 10, MUTED, Font.PLAIN);
        nav.add(note);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = label("MODULES", 17, TEXT, Font.BOLD);
        JTextField search = new JTextField();
        search.setPreferredSize(new Dimension(210, 34));
        search.setBackground(PANEL); search.setForeground(TEXT);
        search.setCaretColor(TEXT); search.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(48, 53, 70)), new EmptyBorder(7, 10, 7, 10)));
        search.setToolTipText("Search modules");
        heading.add(title, BorderLayout.WEST); heading.add(search, BorderLayout.EAST);
        center.add(heading, BorderLayout.NORTH);

        moduleList.setBackground(BG);
        moduleList.setLayout(new BoxLayout(moduleList, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(moduleList);
        scroll.setBorder(null); scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        center.add(scroll, BorderLayout.CENTER);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshModules(search.getText()); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshModules(search.getText()); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshModules(search.getText()); }
        });

        settings.setBackground(PANEL);
        settings.setBorder(new EmptyBorder(18, 18, 18, 18));
        settings.setPreferredSize(new Dimension(300, 0));
        body.add(nav, BorderLayout.WEST);
        body.add(center, BorderLayout.CENTER);
        body.add(settings, BorderLayout.EAST);
        frame.add(body, BorderLayout.CENTER);

        status.setForeground(new Color(113, 220, 174));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        status.setOpaque(true); status.setBackground(PANEL);
        status.setBorder(new EmptyBorder(10, 22, 10, 10));
        frame.add(status, BorderLayout.SOUTH);

        refreshModules();
        showSettings(selected);
        frame.setVisible(true);
    }

    private void refreshModules() { refreshModules(""); }

    private void refreshModules(String query) {
        moduleList.removeAll();
        for (String name : category.keySet()) {
            if (!category.get(name).equals(activeCategory)) continue;
            if (!name.toLowerCase().contains(query.toLowerCase())) continue;
            JPanel card = new JPanel(new BorderLayout(10, 0));
            card.setBackground(PANEL);
            card.setBorder(new EmptyBorder(12, 14, 12, 14));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            JButton nameButton = new JButton("<html><b>" + name + "</b><br><font color='#8b94aa' size='2'>" +
                descriptions.getOrDefault(name, "Client module settings.") + "</font></html>");
            nameButton.setHorizontalAlignment(SwingConstants.LEFT);
            nameButton.setForeground(TEXT); nameButton.setBackground(PANEL);
            nameButton.setBorder(null); nameButton.setFocusPainted(false);
            nameButton.addActionListener(e -> { selected = name; showSettings(name); });
            JToggleButton toggle = new JToggleButton(enabled.getOrDefault(name, false) ? "ON" : "OFF",
                enabled.getOrDefault(name, false));
            toggle.setForeground(TEXT); toggle.setBackground(PANEL2);
            toggle.setFocusPainted(false);
            toggle.addActionListener(e -> {
                enabled.put(name, toggle.isSelected());
                toggle.setText(toggle.isSelected() ? "ON" : "OFF");
                if (name.equals(selected)) showSettings(name);
            });
            card.add(nameButton, BorderLayout.CENTER); card.add(toggle, BorderLayout.EAST);
            moduleList.add(card); moduleList.add(Box.createVerticalStrut(8));
        }
        moduleList.revalidate(); moduleList.repaint();
    }

    private void showSettings(String name) {
        settings.removeAll();
        JLabel heading = label(name.toUpperCase(Locale.ROOT), 16, TEXT, Font.BOLD);
        JLabel desc = label("<html>" + descriptions.getOrDefault(name, "Module preferences.") + "</html>", 11, MUTED, Font.PLAIN);
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false); header.add(heading, BorderLayout.NORTH); header.add(desc, BorderLayout.CENTER);
        settings.add(header, BorderLayout.NORTH);

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.add(Box.createVerticalStrut(20));
        if (name.equals("KillAura") || name.equals("AimAssist")) {
            controls.add(label("RANGE", 10, MUTED, Font.BOLD));
            addSlider(controls, "Attack range", 3, 6, 4.2, " blocks");
            addSlider(controls, "Aim speed", 1, 100, 65, "%");
            addChoice(controls, "Rotation", "Smooth", "Instant", "Silent");
            addChoice(controls, "Target priority", "Distance", "Health", "Angle");
            addChoice(controls, "Targets", "Players", "Players + mobs", "All entities");
        } else if (name.equals("X-Ray")) {
            addChoice(controls, "Preset", "Balanced", "Ores only", "Custom");
            for (String ore : List.of("Diamond", "Ancient Debris", "Emerald", "Gold", "Iron", "Redstone")) {
                JCheckBox cb = new JCheckBox(ore, true); cb.setOpaque(false); cb.setForeground(TEXT); controls.add(cb);
            }
        } else if (name.equals("ESP") || name.equals("Tracers")) {
            addChoice(controls, "Entity filter", "Players", "Mobs", "All");
            addChoice(controls, "Style", "Box", "Outline", "2D");
            addSlider(controls, "Opacity", 10, 100, 85, "%");
        } else {
            addChoice(controls, "Mode", "Default", "Custom");
            addSlider(controls, "Intensity", 0, 100, 70, "%");
        }
        controls.add(Box.createVerticalStrut(18));
        JLabel hint = label("Changes are saved locally in a later config milestone.", 10, MUTED, Font.PLAIN);
        controls.add(hint);
        settings.add(controls, BorderLayout.CENTER);
        settings.revalidate(); settings.repaint();
    }

    private void addSlider(JPanel p, String name, int min, int max, double value, String suffix) {
        JPanel wrap = new JPanel(new BorderLayout(0, 5)); wrap.setOpaque(false);
        JLabel l = label(name + "   " + value + suffix, 11, TEXT, Font.PLAIN);
        JSlider s = new JSlider(min, max, (int)Math.round(value));
        s.setOpaque(false); s.setForeground(ACCENT);
        s.addChangeListener(e -> l.setText(name + "   " + s.getValue() + suffix));
        wrap.add(l, BorderLayout.NORTH); wrap.add(s, BorderLayout.CENTER);
        p.add(wrap); p.add(Box.createVerticalStrut(12));
    }

    private void addChoice(JPanel p, String name, String... choices) {
        JLabel l = label(name, 10, MUTED, Font.BOLD);
        JComboBox<String> c = new JComboBox<>(choices);
        c.setBackground(PANEL2); c.setForeground(TEXT);
        p.add(l); p.add(Box.createVerticalStrut(5)); p.add(c); p.add(Box.createVerticalStrut(12));
    }

    private JLabel label(String s, int size, Color color, int style) {
        JLabel l = new JLabel(s); l.setForeground(color); l.setFont(new Font("Segoe UI", style, size)); return l;
    }

    private void styleButton(JButton b, boolean active) {
        b.setForeground(TEXT); b.setBackground(active ? ACCENT : PANEL2);
        b.setFocusPainted(false); b.setBorder(new EmptyBorder(9, 12, 9, 12));
    }
}

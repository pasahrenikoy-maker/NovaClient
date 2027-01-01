package dev.novaclient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Standalone desktop shell for editing NovaClient settings and preview visuals. */
public final class Launcher {
    private static final Color BG = Palette.BG, PANEL = Palette.SURFACE, FIELD = Palette.FIELD;
    private static final Color TEXT = Palette.TEXT, MUTED = Palette.MUTED, EDGE = Palette.EDGE;
    private final ClientModel model;
    private final boolean attached;
    private final Timer saveTimer;
    private final PreviewPanel preview;
    private final JPanel moduleList = new ScrollColumn();
    private final JPanel details = new JPanel(new BorderLayout());
    private final Map<String, FlatButton> navigation = new LinkedHashMap<>();
    private JLabel moduleTitle, count, status;
    private JTextField search;
    private JScrollPane listScroll;
    private JComboBox<String> themePicker;
    private Toggle motion;
    private String category = "Visuals";
    private ClientModel.Module selected;
    private JFrame frame;
    private JPanel root;
    private boolean syncing, dirty;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path path = Path.of(System.getProperty("user.home"), ".novaclient", "config.properties");
            Launcher launcher = new Launcher(path);
            launcher.show();
        });
    }

    Launcher(Path path) { this(path, false); }

    Launcher(Path path, boolean attached) {
        this.attached = attached;
        model = new ClientModel(path);
        String error = null;
        try { model.load(); } catch (IOException ex) { error = "Profile not loaded: " + ex.getMessage(); }
        preview = new PreviewPanel(model);
        selected = model.module("HitEffects");
        saveTimer = new Timer(350, e -> saveNow());
        saveTimer.setRepeats(false);
        root = build();
        refreshModules(true);
        setStatus(error == null ? "Local profile ready" : error, error == null);
    }

    JPanel content() { return root; }
    private Color accent() { return Palette.of(model.theme()).accent(); }

    void show() {
        frame = new JFrame(attached ? "NovaClient — Attached Preview" : "NovaClient — Studio");
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setContentPane(root);
        frame.setMinimumSize(new Dimension(1150, 680));
        frame.setSize(1380, 840);
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (dirty) {
                    saveTimer.stop();
                    if (!saveNow()) {
                        int answer = JOptionPane.showConfirmDialog(frame,
                                "The local profile could not be saved. Exit anyway?", "Save failed", JOptionPane.YES_NO_OPTION);
                        if (answer != JOptionPane.YES_OPTION) return;
                    }
                }
                frame.dispose();
            }
        });
        frame.setVisible(true);
    }

    private JPanel build() {
        JPanel pane = new JPanel(new BorderLayout(0, 12));
        pane.setBackground(BG);
        pane.setBorder(new EmptyBorder(15, 16, 12, 16));
        pane.add(header(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);
        body.add(sidebar(), BorderLayout.WEST);
        JPanel editor = new JPanel(new GridLayout(1, 2, 12, 0));
        editor.setOpaque(false);
        editor.add(modulePane());
        editor.add(detailPane());
        body.add(editor, BorderLayout.CENTER);
        body.add(previewPane(), BorderLayout.EAST);
        pane.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        status = label("Local profile ready", 11, Palette.GREEN, Font.PLAIN);
        footer.add(status, BorderLayout.CENTER);
        footer.add(label(attached ? "ATTACHED JVM  /  PREVIEW ONLY" : "DESKTOP PROTOTYPE  /  NO GAME CONNECTION", 10, MUTED, Font.BOLD), BorderLayout.EAST);
        footer.setBorder(new EmptyBorder(0, 3, 0, 3));
        pane.add(footer, BorderLayout.SOUTH);
        return pane;
    }

    private JPanel header() {
        Surface header = new Surface(PANEL, 18);
        header.setLayout(new BorderLayout(14, 0));
        header.setBorder(new EmptyBorder(13, 16, 13, 16));
        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        logo.setOpaque(false);
        logo.add(new JComponent() {
            { setPreferredSize(new Dimension(42,42)); }
            @Override protected void paintComponent(Graphics original) {
                Graphics2D g=graphics(original);
                Color a=accent(), b=Palette.of(model.theme()).secondary();
                g.setPaint(new GradientPaint(0,0,a,42,42,b));
                g.fillRoundRect(0,0,42,42,12,12);
                g.setColor(BG);
                g.setStroke(new BasicStroke(3.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(13,29,13,13);g.drawLine(13,13,29,29);g.drawLine(29,29,29,13);
                g.dispose();
            }
        });
        JPanel wordmark=column();
        wordmark.add(label("NOVA  /  STUDIO", 19, TEXT, Font.BOLD));
        wordmark.add(Box.createVerticalStrut(3));
        wordmark.add(label(attached ? "Minecraft Java  ·  Attached preview" : "Minecraft Java 26.4.1  ·  Desktop preview", 11, MUTED, Font.PLAIN));
        logo.add(wordmark);
        header.add(logo, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        actions.setOpaque(false);
        actions.add(label("Theme", 12, MUTED, Font.PLAIN));
        themePicker=combo(ClientModel.THEMES.toArray(String[]::new),model.theme());
        themePicker.setPreferredSize(new Dimension(118,34));
        themePicker.addActionListener(e -> {
            if(syncing)return;
            model.theme((String)themePicker.getSelectedItem());
            root.repaint();
            refreshModules(false);
            syncDetails();
            changed();
        });
        actions.add(themePicker);
        actions.add(label("Motion",12,MUTED,Font.PLAIN));
        motion=new Toggle(model.motion(),"Animate preview and switches");
        motion.addActionListener(e->{if(!syncing){model.motion(motion.isSelected());changed();}});
        actions.add(motion);
        FlatButton config=new FlatButton("Profiles", false);
        config.addActionListener(e->navigate("Misc"));
        actions.add(config);
        if (!attached) {
            FlatButton inject = new FlatButton("Inject", false);
            inject.addActionListener(e -> new InjectorDialog(frame).setVisible(true));
            actions.add(inject);
        }
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel sidebar() {
        Surface side=new Surface(PANEL,18);
        side.setPreferredSize(new Dimension(166,0));
        side.setLayout(new BorderLayout());
        side.setBorder(new EmptyBorder(16,12,14,12));
        JPanel nav=column();
        nav.add(label("MODULES",10,MUTED,Font.BOLD));
        nav.add(Box.createVerticalStrut(13));
        for(String cat:ClientModel.CATEGORIES){
            FlatButton b=new FlatButton(cat,true);
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE,41));
            b.setPreferredSize(new Dimension(142,41));
            b.addActionListener(e->navigate(cat));
            navigation.put(cat,b);
            nav.add(b);nav.add(Box.createVerticalStrut(5));
        }
        side.add(nav,BorderLayout.NORTH);
        JPanel bottom=column();
        count=label("",15,TEXT,Font.BOLD);
        bottom.add(count);bottom.add(Box.createVerticalStrut(4));
        bottom.add(label("Configured modules",10,MUTED,Font.PLAIN));
        bottom.add(Box.createVerticalStrut(12));
        FlatButton clear=new FlatButton("Reset profile",false);
        clear.setMaximumSize(new Dimension(Integer.MAX_VALUE,35));
        clear.addActionListener(e->resetProfile());
        bottom.add(clear);
        side.add(bottom,BorderLayout.SOUTH);
        return side;
    }

    private JPanel modulePane() {
        Surface container=new Surface(PANEL,18);
        container.setLayout(new BorderLayout(0,15));
        container.setBorder(new EmptyBorder(16,12,12,12));
        JPanel head=column();
        moduleTitle=label("Visuals",19,TEXT,Font.BOLD);
        head.add(moduleTitle);head.add(Box.createVerticalStrut(12));
        search=new JTextField();
        search.setFont(font(12,Font.PLAIN));search.setForeground(TEXT);
        search.setCaretColor(TEXT);search.setBackground(FIELD);
        search.setToolTipText("Search by module name or description in this category");
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE),new EmptyBorder(9,10,9,10)));
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE,35));
        JPanel searchRow=new JPanel(new BorderLayout(5,0));searchRow.setOpaque(false);
        searchRow.add(search,BorderLayout.CENTER);
        FlatButton clear=new FlatButton("×",false);clear.setPreferredSize(new Dimension(36,35));
        clear.setToolTipText("Clear search");clear.addActionListener(e->search.setText(""));
        searchRow.add(clear,BorderLayout.EAST);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE,35));searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(searchRow);head.add(Box.createVerticalStrut(3));
        head.add(label("Search by name or description",10,MUTED,Font.PLAIN));
        search.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){refreshModules(true);}
            public void removeUpdate(DocumentEvent e){refreshModules(true);}
            public void changedUpdate(DocumentEvent e){refreshModules(true);}
        });
        container.add(head,BorderLayout.NORTH);
        moduleList.setOpaque(false);
        listScroll=scroll(moduleList);
        container.add(listScroll,BorderLayout.CENTER);
        return container;
    }

    private JPanel detailPane(){
        Surface container=new Surface(PANEL,18);
        container.setLayout(new BorderLayout());
        container.setBorder(new EmptyBorder(16,14,12,14));
        details.setOpaque(false);
        container.add(details,BorderLayout.CENTER);
        return container;
    }

    private JPanel previewPane(){
        Surface container=new Surface(PANEL,18);
        container.setLayout(new BorderLayout(0,12));
        container.setPreferredSize(new Dimension(349,0));
        container.setBorder(new EmptyBorder(16,12,12,12));
        JPanel head=column();
        JPanel title=new JPanel(new BorderLayout());title.setOpaque(false);title.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.add(label("Live preview",19,TEXT,Font.BOLD),BorderLayout.WEST);
        title.add(label("SIMULATED",9,Palette.GREEN,Font.BOLD),BorderLayout.EAST);
        head.add(title);head.add(Box.createVerticalStrut(5));
        head.add(label("Changes to supported visuals appear here.",10,MUTED,Font.PLAIN));
        container.add(head,BorderLayout.NORTH);
        container.add(preview,BorderLayout.CENTER);
        JPanel foot=column();
        FlatButton toggle=new FlatButton("Interface & HUD settings",false);
        toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));
        toggle.addActionListener(e->navigate("Interface"));
        foot.add(toggle);
        container.add(foot,BorderLayout.SOUTH);
        return container;
    }

    private void navigate(String value) {
        category=value;
        if(!search.getText().isEmpty())search.setText("");
        refreshModules(true);
    }

    private void refreshModules(boolean resetScroll) {
        if(moduleTitle==null || count==null || listScroll==null)return;
        String q=search.getText().trim().toLowerCase(Locale.ROOT);
        List<ClientModel.Module> matches=model.modules.stream()
                .filter(m->category.equals("All")||category.equals(m.category()))
                .filter(m->(m.name()+" "+m.description()).toLowerCase(Locale.ROOT).contains(q)).toList();
        if(!matches.contains(selected))selected=matches.isEmpty()?null:matches.getFirst();
        moduleTitle.setText(category+"  ·  "+matches.size());
        for(var e:navigation.entrySet()){e.getValue().highlighted=e.getKey().equals(category);e.getValue().repaint();}
        int oldScroll=listScroll.getVerticalScrollBar().getValue();
        moduleList.removeAll();
        if(matches.isEmpty()){
            moduleList.add(label("No matching modules",12,TEXT,Font.BOLD));
            moduleList.add(Box.createVerticalStrut(8));
            moduleList.add(label("Try another search or category.",11,MUTED,Font.PLAIN));
        }
        for(ClientModel.Module m:matches){
            Surface row=new Surface(m.equals(selected)?Palette.mix(FIELD,accent(),.12):FIELD,12);
            row.setLayout(new BorderLayout(6,0));
            row.setBorder(new EmptyBorder(7,11,7,9));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE,65));
            row.setPreferredSize(new Dimension(240,65));
            FlatButton name=new FlatButton("<html><b>"+m.name()+"</b><br><span style='font-size:9px;color:#a6aec4'>"+
                    (m.name().equals("Config Manager")?"Local profiles":m.visual()?"Live preview":"Configuration only")+"</span></html>",true);
            name.setHorizontalAlignment(SwingConstants.LEFT);
            name.setToolTipText(m.description());
            name.addActionListener(e->{selected=m;refreshModules(false);});
            row.add(name,BorderLayout.CENTER);
            if(!m.name().equals("Config Manager")){
                Toggle toggle=new Toggle(model.isEnabled(m),"Enable "+m.name()+" in local configuration");
                toggle.addActionListener(e->{
                    model.toggle(m,toggle.isSelected());
                    updateCount(); preview.repaint(); changed();
                });
                JPanel holder=new JPanel(new GridBagLayout());holder.setOpaque(false);holder.add(toggle);
                row.add(holder,BorderLayout.EAST);
            }
            moduleList.add(row);moduleList.add(Box.createVerticalStrut(7));
        }
        moduleList.add(Box.createVerticalGlue());
        moduleList.revalidate();moduleList.repaint();
        SwingUtilities.invokeLater(()->listScroll.getVerticalScrollBar().setValue(resetScroll?0:oldScroll));
        updateCount();syncDetails();
    }

    private void syncDetails() {
        details.removeAll();
        ClientModel.Module m=selected;
        JPanel head=column();
        head.add(label("MODULE SETTINGS",10,MUTED,Font.BOLD));
        head.add(Box.createVerticalStrut(7));
        if(m==null){
            head.add(label("No module selected",16,TEXT,Font.BOLD));
            details.add(head,BorderLayout.NORTH);details.revalidate();details.repaint();return;
        }
        head.add(label(m.name(),21,TEXT,Font.BOLD));
        head.add(Box.createVerticalStrut(6));
        JLabel desc=label("<html><body style='width:180px'>"+m.description()+"</body></html>",11,MUTED,Font.PLAIN);
        head.add(desc);head.add(Box.createVerticalStrut(7));
        head.add(label(m.visual()?"RENDERS IN PREVIEW":m.name().equals("Config Manager")?"LOCAL PROFILES":"CONFIG ONLY · NOT IN-GAME",9,
                m.visual()?Palette.GREEN:MUTED,Font.BOLD));
        head.add(Box.createVerticalStrut(14));
        details.add(head,BorderLayout.NORTH);
        JPanel controls=new ScrollColumn();controls.setBorder(new EmptyBorder(0,0,5,4));
        if(m.name().equals("Config Manager")){
            controls.add(label("Local settings are saved automatically.",11,TEXT,Font.PLAIN));
            controls.add(Box.createVerticalStrut(13));
            addButton(controls,"Export profile…",()->exportProfile());
            addButton(controls,"Import profile…",()->importProfile());
            addButton(controls,"Reset entire profile",()->resetProfile());
            controls.add(Box.createVerticalStrut(7));
            controls.add(label("<html><body style='width:175px;color:#97a4bb'>Profiles are properties files and contain only NovaClient settings.</body></html>",10,MUTED,Font.PLAIN));
        }else{
            for(ClientModel.Setting s:m.settings()){
                switch(s.kind()){
                    case NUMBER->number(controls,m,s);
                    case CHOICE->choice(controls,m,s);
                    case SWITCH->switchRow(controls,m,s);
                }
            }
            controls.add(Box.createVerticalStrut(7));
            addButton(controls,"Reset module",()->{model.reset(m);changed();refreshModules(false);});
        }
        controls.add(Box.createVerticalGlue());
        details.add(scroll(controls),BorderLayout.CENTER);
        details.revalidate();details.repaint();
    }

    private void number(JPanel panel,ClientModel.Module m,ClientModel.Setting s){
        JPanel row=new JPanel(new BorderLayout());row.setOpaque(false);
        row.add(label(s.label(),12,TEXT,Font.PLAIN),BorderLayout.WEST);
        JLabel value=label(s.display(model.value(m,s)),11,accent(),Font.BOLD);
        row.add(value,BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,24));row.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(row);
        int ticks=(int)Math.round((s.max()-s.min())/s.step());
        int initial=(int)Math.round((Double.parseDouble(model.value(m,s))-s.min())/s.step());
        JSlider slider=new JSlider(0,ticks,initial);
        slider.setOpaque(false);
        slider.setUI(new BasicSliderUI(slider){
            @Override public void paintTrack(Graphics original){
                Graphics2D g=graphics(original);
                int y=trackRect.y+trackRect.height/2-2;
                g.setColor(EDGE);g.fillRoundRect(trackRect.x,y,trackRect.width,4,4,4);
                g.setColor(accent());g.fillRoundRect(trackRect.x,y,Math.max(0,thumbRect.x+thumbRect.width/2-trackRect.x),4,4,4);
                g.dispose();
            }
            @Override protected Dimension getThumbSize(){return new Dimension(14,14);}
            @Override public void paintThumb(Graphics original){Graphics2D g=graphics(original);g.setColor(accent());g.fillOval(thumbRect.x,thumbRect.y,thumbRect.width,thumbRect.height);g.setColor(TEXT);g.fillOval(thumbRect.x+5,thumbRect.y+5,4,4);g.dispose();}
        });
        slider.setMaximumSize(new Dimension(Integer.MAX_VALUE,24));slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        slider.getAccessibleContext().setAccessibleName(s.label());
        slider.addChangeListener(e->{
            model.set(m,s,Double.toString(s.min()+slider.getValue()*s.step()));
            value.setText(s.display(model.value(m,s)));changed();
        });
        panel.add(slider);panel.add(Box.createVerticalStrut(13));
    }
    private void choice(JPanel panel,ClientModel.Module m,ClientModel.Setting s){
        panel.add(label(s.label(),12,TEXT,Font.PLAIN));panel.add(Box.createVerticalStrut(6));
        JComboBox<String> box=combo(s.options().toArray(String[]::new),model.value(m,s));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE,34));
        box.getAccessibleContext().setAccessibleName(s.label());
        box.addActionListener(e->{model.set(m,s,(String)box.getSelectedItem());changed();});
        panel.add(box);panel.add(Box.createVerticalStrut(14));
    }
    private void switchRow(JPanel panel,ClientModel.Module m,ClientModel.Setting s){
        JPanel row=new JPanel(new BorderLayout(5,0));row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,34));row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(label(s.label(),12,TEXT,Font.PLAIN),BorderLayout.WEST);
        Toggle toggle=new Toggle(Boolean.parseBoolean(model.value(m,s)),s.label());
        toggle.addActionListener(e->{model.set(m,s,Boolean.toString(toggle.isSelected()));changed();});
        row.add(toggle,BorderLayout.EAST);panel.add(row);panel.add(Box.createVerticalStrut(7));
    }

    private void updateCount(){
        long all=model.modules.stream().filter(m->!m.name().equals("Config Manager")).count();
        count.setText(model.enabledCount()+" / "+all+" enabled");
    }
    private void changed(){
        dirty=true;preview.repaint();
        setStatus("Saving local profile…",true);
        saveTimer.restart();
    }
    private boolean saveNow(){
        try{model.save();dirty=false;setStatus("Saved locally · config.properties",true);return true;}
        catch(IOException ex){setStatus("Save failed: "+ex.getMessage(),false);return false;}
    }
    private void setStatus(String message,boolean ok){
        status.setText(message);status.setToolTipText(message);
        status.setForeground(ok?Palette.GREEN:new Color(255,132,132));
    }
    private void syncAppearance(){
        syncing=true;
        themePicker.setSelectedItem(model.theme());motion.setSelected(model.motion());motion.snap();
        syncing=false;root.repaint();refreshModules(false);
    }
    private void resetProfile(){
        if(JOptionPane.showConfirmDialog(root,"Restore default local configuration and appearance?","Reset profile",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        model.reset();syncAppearance();changed();
    }
    private void exportProfile(){
        JFileChooser dialog=new JFileChooser();
        dialog.setSelectedFile(Path.of("nova-profile.properties").toFile());
        if(dialog.showSaveDialog(root)!=JFileChooser.APPROVE_OPTION)return;
        Path destination=dialog.getSelectedFile().toPath();
        if(Files.exists(destination)&&JOptionPane.showConfirmDialog(root,"Replace this profile?","Export profile",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{model.write(destination);setStatus("Profile exported",true);}
        catch(IOException ex){JOptionPane.showMessageDialog(root,ex.getMessage(),"Export failed",JOptionPane.ERROR_MESSAGE);}
    }
    private void importProfile(){
        JFileChooser dialog=new JFileChooser();
        if(dialog.showOpenDialog(root)!=JFileChooser.APPROVE_OPTION)return;
        if(JOptionPane.showConfirmDialog(root,"Replace the current local settings with this profile?","Import profile",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{model.read(dialog.getSelectedFile().toPath());syncAppearance();changed();}
        catch(IOException ex){JOptionPane.showMessageDialog(root,ex.getMessage(),"Import failed",JOptionPane.ERROR_MESSAGE);}
    }

    private void addButton(JPanel p,String name,Runnable action){
        FlatButton b=new FlatButton(name,false);b.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));b.setAlignmentX(Component.LEFT_ALIGNMENT);b.addActionListener(e->action.run());p.add(b);p.add(Box.createVerticalStrut(10));
    }
    private JComboBox<String> combo(String[] values,String selected){
        JComboBox<String> box=new JComboBox<>(values);
        box.setSelectedItem(selected);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setBorder(BorderFactory.createLineBorder(EDGE));
        box.setUI(new BasicComboBoxUI(){
            @Override public void paintCurrentValueBackground(Graphics g,Rectangle bounds,boolean focused){
                g.setColor(FIELD);g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);
            }
            @Override protected JButton createArrowButton(){
                JButton arrow=new JButton("⌄");
                arrow.setForeground(MUTED);arrow.setBackground(FIELD);arrow.setBorder(new EmptyBorder(0,7,0,9));
                arrow.setFocusPainted(false);return arrow;
            }
        });
        box.setFont(font(12,Font.PLAIN));box.setBackground(FIELD);box.setForeground(TEXT);
        box.setRenderer(new DefaultListCellRenderer(){
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus){
                JLabel l=(JLabel)super.getListCellRendererComponent(list,value,index,selected,focus);
                l.setOpaque(true);l.setBackground(selected?Palette.mix(FIELD,accent(),.24):FIELD);l.setForeground(TEXT);
                l.setBorder(new EmptyBorder(5,8,5,8));return l;
            }
        });return box;
    }
    private static JScrollPane scroll(JComponent component){
        JScrollPane s=new JScrollPane(component,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.setOpaque(false);s.getViewport().setOpaque(false);s.setBorder(null);
        s.getVerticalScrollBar().setUnitIncrement(22);s.getVerticalScrollBar().setPreferredSize(new Dimension(8,0));
        s.getVerticalScrollBar().setBackground(PANEL);
        s.getVerticalScrollBar().setUI(new BasicScrollBarUI(){
            @Override protected void configureScrollBarColors(){thumbColor=EDGE;trackColor=PANEL;}
            private JButton hiddenButton(){JButton b=new JButton();b.setPreferredSize(new Dimension(0,0));b.setMinimumSize(new Dimension(0,0));b.setMaximumSize(new Dimension(0,0));return b;}
            @Override protected JButton createDecreaseButton(int direction){return hiddenButton();}
            @Override protected JButton createIncreaseButton(int direction){return hiddenButton();}
            @Override protected void paintThumb(Graphics original,JComponent c,Rectangle r){
                if(r.isEmpty()||!scrollbar.isEnabled())return;
                Graphics2D g=graphics(original);g.setColor(thumbColor);g.fillRoundRect(r.x+1,r.y,r.width-2,r.height,6,6);g.dispose();
            }
            @Override protected void paintTrack(Graphics g,JComponent c,Rectangle r){g.setColor(trackColor);g.fillRect(r.x,r.y,r.width,r.height);}
        });
        return s;
    }
    private static JPanel column(){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p;}
    private static Font font(int size,int style){return new Font(Font.SANS_SERIF,style,size);}
    private static JLabel label(String value,int size,Color color,int style){JLabel l=new JLabel(value);l.setFont(font(size,style));l.setForeground(color);l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;}
    private static Graphics2D graphics(Graphics g){Graphics2D c=(Graphics2D)g.create();c.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);return c;}

    private static final class ScrollColumn extends JPanel implements Scrollable {
        ScrollColumn(){setOpaque(false);setLayout(new BoxLayout(this,BoxLayout.Y_AXIS));}
        public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 22;}
        public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(22,visible.height-22);}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private static final class Surface extends JPanel {
        final Color fill;final int radius;
        Surface(Color fill,int radius){this.fill=fill;this.radius=radius;setOpaque(false);setAlignmentX(Component.LEFT_ALIGNMENT);}
        @Override protected void paintComponent(Graphics original){
            Graphics2D g=graphics(original);g.setColor(fill);g.fillRoundRect(0,0,getWidth(),getHeight(),radius,radius);g.dispose();super.paintComponent(original);
        }
    }

    private final class FlatButton extends JButton {
        final boolean quiet;
        boolean highlighted;
        FlatButton(String text,boolean quiet){
            super(text);this.quiet=quiet;setFont(font(12,Font.BOLD));setForeground(TEXT);setOpaque(false);
            setBorder(new EmptyBorder(8,10,8,10));setContentAreaFilled(false);setBorderPainted(false);
            setFocusPainted(false);setAlignmentX(Component.LEFT_ALIGNMENT);setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics original){
            Graphics2D g=graphics(original);
            boolean hover=getModel().isRollover()||getModel().isPressed();
            if(highlighted){g.setColor(Palette.mix(FIELD,accent(),.24));g.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g.setColor(accent());g.fillRoundRect(0,7,3,Math.max(1,getHeight()-14),3,3);}
            else if(!quiet||hover){g.setColor(hover?Palette.mix(FIELD,accent(),.16):FIELD);g.fillRoundRect(0,0,getWidth(),getHeight(),10,10);}
            if(hasFocus()){g.setColor(accent());g.drawRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);}
            g.dispose();super.paintComponent(original);
        }
    }

    private final class Toggle extends JToggleButton {
        private float transition;
        private final Timer animation;
        Toggle(boolean enabled,String description){
            super();setSelected(enabled);transition=enabled?1:0;setPreferredSize(new Dimension(46,27));
            setMinimumSize(getPreferredSize());setMaximumSize(getPreferredSize());
            setOpaque(false);setBorderPainted(false);setContentAreaFilled(false);setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));setToolTipText(description);
            getAccessibleContext().setAccessibleName(description);
            animation=new Timer(15,e->{
                float target=isSelected()?1:0;
                if(!Launcher.this.model.motion()||Math.abs(transition-target)<.035){transition=target;((Timer)e.getSource()).stop();}
                else transition+=(target-transition)*.28f;
                repaint();
            });
            addItemListener(e->{if(Launcher.this.model.motion())animation.start();else snap();});
        }
        void snap(){if(animation!=null)animation.stop();transition=isSelected()?1:0;repaint();}
        @Override public void removeNotify(){animation.stop();super.removeNotify();}
        @Override protected void paintComponent(Graphics original){
            Graphics2D g=graphics(original);
            int x=(getWidth()-38)/2,y=(getHeight()-20)/2;
            g.setColor(Palette.mix(EDGE,accent(),transition));g.fillRoundRect(x,y,38,20,20,20);
            g.setColor(Palette.mix(MUTED,Color.WHITE,transition));g.fillOval(x+3+(int)(18*transition),y+3,14,14);
            if(hasFocus()){g.setColor(accent());g.draw(new RoundRectangle2D.Double(x-2,y-2,42,24,24,24));}
            g.dispose();
        }
    }
}

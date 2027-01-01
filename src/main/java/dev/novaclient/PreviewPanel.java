package dev.novaclient;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;
import java.util.Random;

/** Original, synthetic arena. Nothing here reads Minecraft or a real player. */
final class PreviewPanel extends JPanel {
    private static final int W = 340, H = 550;
    private static final Font BASE = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    private final ClientModel model;
    private final double[][] stars = new double[70][4];
    private final long started = System.nanoTime();
    private final Timer timer;

    PreviewPanel(ClientModel model) {
        this.model = model;
        setOpaque(false);
        setPreferredSize(new Dimension(W, H));
        setMinimumSize(new Dimension(200, 320));
        setToolTipText("Synthetic arena. Toggle preview modules or change their settings to see their effects.");
        Random random = new Random(73);
        for (double[] s : stars) {
            s[0] = random.nextDouble() * W; s[1] = random.nextDouble() * H;
            s[2] = .5 + random.nextDouble() * 1.7; s[3] = random.nextDouble() * Math.PI * 2;
        }
        timer = new Timer(33, e -> { if (isShowing() && (model.motion() || model.isEnabled("SessionStats"))) repaint(); });
    }
    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    @Override protected void paintComponent(Graphics original) {
        super.paintComponent(original);
        Graphics2D g = (Graphics2D) original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double scale = Math.min(getWidth() / (double)W, getHeight() / (double)H);
        if (scale <= 0) { g.dispose(); return; }
        g.setColor(Palette.BG);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
        g.translate((getWidth() - W*scale)/2, (getHeight() - H*scale)/2);
        g.scale(scale, scale);
        g.clip(new RoundRectangle2D.Double(0, 0, W, H, 16, 16));
        Palette palette = Palette.of(model.theme());
        Color a = palette.accent(), b = palette.secondary();
        double elapsed = (System.nanoTime() - started)/1e9;
        double t = model.motion() ? elapsed : 0.85;
        arena(g, a, b);
        if (model.isEnabled("Particles")) particles(g, a, b, t);
        dummy(g, a, b, t);
        if (model.isEnabled("Tracers")) tracer(g, a);
        if (model.isEnabled("HitEffects")) effects(g, a, b, t);
        if (model.isEnabled("ESP")) esp(g, a);
        if (model.isEnabled("NameTags")) nameTag(g, a);
        if (model.isEnabled("Crosshair")) crosshair(g, a);
        if (model.isEnabled("HUD")) hud(g, a);
        if (model.isEnabled("TargetHUD")) targetCard(g, a, b);
        if (model.isEnabled("Keystrokes")) keyboard(g, a, t);
        if (model.isEnabled("SessionStats")) session(g, a, elapsed);
        g.dispose();
    }

    private void arena(Graphics2D g, Color a, Color b) {
        int boost = model.isEnabled("FullBright") ? (int)(model.number("FullBright", "brightness") * .43) : 0;
        g.setPaint(new GradientPaint(0, 0, new Color(12+boost, 18+boost, 34+boost),
                W, H, new Color(19+boost, 16+boost, 35+boost)));
        g.fillRect(0, 0, W, H);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(170, 265), 210f,
                new float[]{0f, .65f, 1f}, new Color[]{Palette.alpha(a, 100), Palette.alpha(b, 23), Palette.alpha(b, 0)}));
        g.fillRect(0, 0, W, H);
        g.setColor(Palette.alpha(b, 45));
        for (int i = 0; i < 13; i++) {
            double x = 170 + (i-6)*75;
            g.draw(new Line2D.Double(170 + (i-6)*5, 245, x, H));
        }
        for (int i = 1; i < 10; i++) {
            double y = 245 + i*i*3.35;
            g.draw(new Line2D.Double(0, y, W, y));
        }
        g.setColor(Palette.alpha(b, 73));
        g.drawLine(0, 245, W, 245);
        // Original abstract arena pylons, not Minecraft models/textures.
        for (int i = 0; i < 4; i++) {
            int x = i < 2 ? 10+i*31 : 252+(i-2)*33;
            int y = i%2 == 0 ? 179 : 200;
            int h = i%2 == 0 ? 84 : 62;
            g.setColor(Palette.alpha(Palette.FIELD, 205));
            g.fillRoundRect(x, y, 23, h, 5, 5);
            g.setColor(Palette.alpha(b, 66));
            g.drawRoundRect(x, y, 23, h, 5, 5);
            g.setColor(Palette.alpha(a, 125));
            g.fillRoundRect(x+5, y+7, 2, h-14, 2, 2);
        }
    }

    private void particles(Graphics2D g, Color a, Color b, double time) {
        int count = (int)(stars.length * model.number("Particles", "density")/100.0);
        double speed = model.number("Particles", "speed") / 40.0;
        for (int i=0; i<count; i++) {
            double[] p = stars[i];
            double x = (p[0] + Math.sin(time*.4*speed+p[3])*14 + W) % W;
            double y = (p[1] - (time*12*speed*(p[2]+.5))%H + H) % H;
            int opacity = (int)(52 + 78*(.5+.5*Math.sin(time+p[3])));
            g.setColor(Palette.alpha(i%2==0?a:b, opacity));
            double r = p[2];
            g.fill(new Ellipse2D.Double(x-r, y-r, r*2, r*2));
        }
    }

    private void dummy(Graphics2D g, Color a, Color b, double t) {
        double floatY = Math.sin(t*1.6)*2.5;
        g.setColor(Palette.alpha(a, 20)); g.fill(new Ellipse2D.Double(111, 323, 118, 29));
        g.setColor(Palette.alpha(a, 115)); g.draw(new Ellipse2D.Double(114, 324, 112, 24));
        Graphics2D d = (Graphics2D)g.create(); d.translate(170, 240+floatY);
        d.setStroke(new BasicStroke(1.3f));
        part(d, -20, -48, 40, 35, a, b);
        part(d, -25, -9, 50, 59, a, b);
        part(d, -38, -7, 10, 52, a, b); part(d, 28, -7, 10, 52, a, b);
        part(d, -23, 54, 20, 48, a, b); part(d, 3, 54, 20, 48, a, b);
        d.setColor(Palette.alpha(a, 225)); d.fillRoundRect(-13, -35, 26, 5, 3, 3);
        d.setColor(Palette.alpha(b, 180)); d.drawLine(-10, 12, 10, 12);
        d.drawLine(-10, 16, 10, 16);
        d.dispose();
    }

    private void part(Graphics2D g, int x, int y, int w, int h, Color a, Color b) {
        g.setPaint(new GradientPaint(x, y, Palette.mix(Palette.FIELD, a, .32), x+w, y+h, Palette.mix(Palette.BG, b, .16)));
        g.fillRoundRect(x, y, w, h, 5, 5);
        g.setColor(Palette.alpha(a, 120)); g.drawRoundRect(x,y,w,h,5,5);
        g.setColor(Palette.alpha(Color.WHITE, 35)); g.drawLine(x+3,y+3,x+w-3,y+3);
    }

    private void tracer(Graphics2D g, Color a) {
        g.setStroke(new BasicStroke((float)model.number("Tracers", "width"), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Palette.alpha(a, (int)(model.number("Tracers", "opacity")*2.55)));
        int origin = model.value("Tracers", "origin").equals("Bottom") ? H-20 : H/2;
        g.draw(new Line2D.Double(W/2.0, origin, 170, 251));
    }

    private void effects(Graphics2D g, Color a, Color b, double t) {
        String mode = model.value("HitEffects", "effect");
        double power = model.number("HitEffects", "intensity")/100.0;
        double phase = (t*.55*model.number("HitEffects","speed")/100.0) % 1;
        double radius = model.number("HitEffects","radius");
        String color = model.value("HitEffects","color");
        if(color.equals("White")){a=Color.WHITE;b=new Color(192,210,255);}
        if(color.equals("Warm")){a=new Color(255,172,90);b=new Color(255,93,131);}
        if (!mode.equals("Sparks")) {
            for (int i=0; i<3; i++) {
                double p = (phase + i*.27)%1, r = 22+radius*p;
                g.setStroke(new BasicStroke((float)(1+2*power)));
                g.setColor(Palette.alpha(i==1?b:a,(int)((1-p)*150*power)));
                g.draw(new Ellipse2D.Double(170-r, 336-r*.23, r*2, r*.46));
            }
        }
        if (!mode.equals("Pulse")) {
            int sparks=(int)model.number("HitEffects","sparks");
            for (int i=0; i<sparks; i++) {
                double angle = i*Math.PI*2/sparks, p=(phase+i*.047)%1, r=22+p*radius;
                double x=170+Math.cos(angle)*r, y=252+Math.sin(angle)*r*.8;
                g.setColor(Palette.alpha(i%3==0?b:a,(int)((1-p)*220*power)));
                g.fill(new Ellipse2D.Double(x,y,2+power*3,2+power*3));
            }
        }
    }

    private void esp(Graphics2D g, Color a) {
        int x=124,y=184,w=92,h=166;
        String style = model.value("ESP", "style");
        int opacity=(int)(model.number("ESP", "opacity")*2.55);
        float width=(float)model.number("ESP", "width");
        if (style.equals("Glow")) {
            for (int i=8;i>0;i-=2) {
                g.setStroke(new BasicStroke(width+i));
                g.setColor(Palette.alpha(a, opacity/(i*2+2)));
                g.drawRoundRect(x,y,w,h,10,10);
            }
        }
        g.setColor(Palette.alpha(a, opacity));
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (style.equals("Corners")) {
            for (int dx : List.of(1,-1)) for (int dy : List.of(1,-1)) {
                int cx=dx==1?x:x+w, cy=dy==1?y:y+h;
                g.drawLine(cx,cy,cx+dx*17,cy); g.drawLine(cx,cy,cx,cy+dy*17);
            }
        } else g.drawRoundRect(x,y,w,h,8,8);
    }

    private void nameTag(Graphics2D g, Color a) {
        String info = "Training dummy";
        if (model.on("NameTags", "health")) info += "  ·  15/20";
        if (model.on("NameTags", "distance")) info += "  ·  3.2m";
        g.setFont(BASE.deriveFont(Font.BOLD, 10f));
        int width=g.getFontMetrics().stringWidth(info)+18;
        panel(g, 170-width/2, 154, width, 22, 225, a);
        text(g, info, 170-width/2+9, 169, 10, Palette.TEXT, true);
    }

    private void crosshair(Graphics2D g, Color a) {
        Color c = model.value("Crosshair", "color").equals("White") ? Color.WHITE : a;
        int n=(int)model.number("Crosshair", "size"), gap=(int)model.number("Crosshair", "gap"), x=W/2,y=270;
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(c);
        g.drawLine(x-gap-n,y,x-gap,y); g.drawLine(x+gap,y,x+gap+n,y);
        g.drawLine(x,y-gap-n,x,y-gap); g.drawLine(x,y+gap,x,y+gap+n);
        if (model.on("Crosshair", "dot")) g.fillOval(x-1,y-1,3,3);
    }

    private void hud(Graphics2D g, Color a) {
        int opacity=(int)(model.number("HUD","opacity")*2.4);
        if (model.on("HUD","watermark")) {
            panel(g, 12, 12, 117, 36, opacity, a);
            g.setColor(a); g.fillRoundRect(20, 20, 3, 20, 3, 3);
            text(g,"NOVA",30,29,13,Palette.TEXT,true);
            text(g,"DESKTOP",30,40,8,Palette.MUTED,true);
        }
        if (model.on("HUD","modules")) {
            List<String> names = model.modules.stream().filter(model::isEnabled)
                    .filter(m -> !m.name().equals("HUD") && !m.name().equals("Config Manager")).map(ClientModel.Module::name).toList();
            int rows=Math.min(5,names.size()), y=56;
            boolean right=model.value("HUD","position").equals("Right");
            for(int i=0;i<rows;i++){
                String name=names.get(i);
                int w=100,x=right?W-w-12:12;
                panel(g,x,y,w,16,opacity,a);
                g.setColor(a); g.fillRoundRect(right?x+w-3:x,y+2,2,12,2,2);
                text(g,name,x+7,y+11,9,Palette.TEXT,false); y+=18;
            }
            if(names.size()>rows) text(g,"+"+(names.size()-rows)+" more",right?W-69:16,y+10,9,Palette.MUTED,false);
        }
    }

    private void targetCard(Graphics2D g, Color a, Color b) {
        int x=79,y=375,w=182,h=68;
        int opacity=(int)(model.number("TargetHUD","opacity")*2.4);
        panel(g,x,y,w,h,opacity,a);
        g.setColor(Palette.mix(Palette.FIELD,a,.22));g.fillRoundRect(x+10,y+11,35,35,8,8);
        g.setColor(a);g.drawRoundRect(x+10,y+11,35,35,8,8);g.fillRoundRect(x+17,y+24,21,4,3,3);
        text(g,"TRAINING DUMMY",x+53,y+19,10,Palette.TEXT,true);
        text(g,"15 / 20 HP",x+53,y+34,10,Palette.MUTED,false);
        int bx=x+11,by=y+53,bw=w-22;
        g.setColor(Palette.FIELD);g.fillRoundRect(bx,by,bw,6,6,6);
        String style=model.value("TargetHUD","style");
        if(style.equals("Segments")){
            for(int i=0;i<10;i++){g.setColor(Palette.EDGE);g.fillRoundRect(bx+i*16,by,13,6,3,3);int fill=(int)(13*Math.max(0,Math.min(1,7.5-i)));if(fill>0){g.setColor(a);g.fillRoundRect(bx+i*16,by,fill,6,3,3);}}
        }else{
            g.setPaint(style.equals("Gradient")?new GradientPaint(bx,by,a,bx+bw,by,b):a);
            g.fillRoundRect(bx,by,(int)(bw*.75),6,6,6);
        }
    }

    private void keyboard(Graphics2D g, Color a, double time) {
        int opacity=(int)(model.number("Keystrokes","opacity")*2.4);
        int active=(int)(time*1.4)%4;
        key(g,16+26,464,"W",active==0,a,opacity,24);
        key(g,16,490,"A",active==1,a,opacity,24);
        key(g,42,490,"S",active==2,a,opacity,24);
        key(g,68,490,"D",active==3,a,opacity,24);
        if(model.on("Keystrokes","mouse")){
            key(g,16,516,"LMB",false,a,opacity,37);
            key(g,55,516,"RMB",false,a,opacity,37);
        }
    }
    private void key(Graphics2D g,int x,int y,String value,boolean active,Color a,int opacity,int width){
        panel(g,x,y,width,23,opacity,a);
        if(active){g.setColor(Palette.alpha(a,105));g.fillRoundRect(x,y,width,23,6,6);}
        g.setFont(BASE.deriveFont(Font.BOLD,9f));
        text(g,value,x+(width-g.getFontMetrics().stringWidth(value))/2,y+15,9,Palette.TEXT,true);
    }
    private void session(Graphics2D g,Color a,double elapsed){
        int y=464;
        if(model.on("SessionStats","time")){
            long seconds=(long)elapsed;
            panel(g,221,y,107,25,220,a);
            text(g,String.format(java.util.Locale.ROOT,"PREVIEW %02d:%02d",seconds/60,seconds%60),228,y+16,9,Palette.TEXT,true);
            y+=28;
        }
        if(model.on("SessionStats","count")){
            panel(g,221,y,107,25,220,a);
            text(g,model.enabledCount()+" ENABLED",228,y+16,9,Palette.TEXT,true);
        }
    }
    private static void panel(Graphics2D g,int x,int y,int w,int h,int opacity,Color accent){
        g.setColor(Palette.alpha(Palette.SURFACE,opacity));g.fillRoundRect(x,y,w,h,8,8);
        g.setStroke(new BasicStroke(1));g.setColor(Palette.alpha(accent,75));g.drawRoundRect(x,y,w,h,8,8);
    }
    private static void text(Graphics2D g,String value,int x,int y,int size,Color color,boolean bold){
        g.setFont(BASE.deriveFont(bold?Font.BOLD:Font.PLAIN,(float)size));g.setColor(color);g.drawString(value,x,y);
    }
}

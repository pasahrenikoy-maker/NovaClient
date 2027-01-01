package dev.novaclient;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;

/** No external dependencies: run headlessly with the compiled main/test classes. */
public final class SmokeTest {
    public static void main(String[] args) throws Exception {
        Path temp=Files.createTempDirectory("nova-test-");
        try {
            ClientModel original=new ClientModel(temp.resolve("config.properties"));
            ClientModel.Module esp=original.module("ESP");
            ClientModel.Module aura=original.module("KillAura");
            var range=aura.setting("range");
            require(original.isEnabled("HUD"),"HUD default");
            require(!original.isEnabled("ESP"),"ESP default");
            original.toggle(esp,true);
            original.set(aura,range,"4.2");
            require(range.display(original.value(aura,range)).equals("4.2 blocks"),"decimal precision");
            original.theme("Glacier");original.motion(false);original.save();
            ClientModel restored=new ClientModel(original.path);restored.load();
            require(restored.isEnabled("ESP"),"toggle persisted");
            require(restored.theme().equals("Glacier"),"theme persisted");
            require(!restored.motion(),"motion persisted");
            require(range.display(restored.value(aura,range)).equals("4.2 blocks"),"slider persisted");
            Files.writeString(temp.resolve("bad.properties"),
                    "setting.killaura.range=99\nsetting.esp.style=bad\nappearance.theme=bad\nenabled.esp=invalid\n");
            restored.read(temp.resolve("bad.properties"));
            require(restored.number("KillAura","range")==6,"bad number clamped");
            require(restored.value("ESP","style").equals("Corners"),"choice validated");
            require(restored.theme().equals("Amethyst"),"theme validated");
            require(!restored.isEnabled("ESP"),"boolean validated");
            restored.reset(aura);
            require(range.display(restored.value(aura,range)).equals("4.2 blocks"),"module reset");
            restored.reset();
            require(restored.motion(),"profile reset");
            SwingUtilities.invokeAndWait(()->{
                try {
                    PreviewPanel preview=new PreviewPanel(restored);
                    preview.setSize(340,550);
                    restored.motion(false);
                    BufferedImage before=render(preview,340,550);
                    restored.toggle(restored.module("ESP"),true);
                    BufferedImage after=render(preview,340,550);
                    require(different(before,after),"preview toggle changes image");
                    restored.toggle(restored.module("Crosshair"),true);
                    restored.toggle(restored.module("Tracers"),true);
                    restored.toggle(restored.module("SessionStats"),true);
                    if(args.length>0){
                        ImageIO.write(render(preview,340,550),"png",Path.of(args[0],"preview.png").toFile());
                        restored.save();
                        Launcher launcher=new Launcher(restored.path);
                        JPanel content=launcher.content();
                        ImageIO.write(render(content,1380,840),"png",Path.of(args[0],"desktop.png").toFile());
                        ImageIO.write(render(new Launcher(restored.path).content(),1150,680),"png",Path.of(args[0],"desktop-min.png").toFile());
                    }
                }catch(Exception ex){throw new RuntimeException(ex);}
            });
            System.out.println("NovaClient smoke test passed.");
        }finally{
            try(var paths=Files.walk(temp)){for(Path p:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
        }
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void layout(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container nested)layout(nested);}
    private static BufferedImage render(JComponent c,int width,int height){
        c.setSize(width,height);layout(c);
        BufferedImage img=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();return img;
    }
    private static boolean different(BufferedImage a,BufferedImage b){
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getRGB(x,y)!=b.getRGB(x,y))return true;
        return false;
    }
}

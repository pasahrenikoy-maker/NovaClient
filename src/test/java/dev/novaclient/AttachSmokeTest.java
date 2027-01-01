package dev.novaclient;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Exercised against a spawned dummy JVM with, and without, explicit opt-in. */
public final class AttachSmokeTest {
    public static void main(String[] args) throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Expected test classes directory");
        verify(args[0], false);
        verify(args[0], true);
        System.out.println("NovaClient attach smoke test passed.");
    }
    private static void verify(String classpath, boolean consent) throws Exception {
        String exe=System.getProperty("os.name").startsWith("Windows")?"java.exe":"java";
        String java=Path.of(System.getProperty("java.home"),"bin",exe).toString();
        List<String> command=new ArrayList<>(List.of(java,"-Djava.awt.headless=true","-XX:+EnableDynamicAgentLoading"));
        if(consent)command.add("-Dnovaclient.allowAttach=true");
        command.addAll(List.of("-cp",classpath,"net.minecraft.client.main.Main"));
        Process child=new ProcessBuilder(command).redirectErrorStream(true).start();
        try {
            BufferedReader reader=new BufferedReader(new InputStreamReader(child.getInputStream()));
            String line=reader.readLine();
            if(!"FIXTURE_READY".equals(line))throw new AssertionError("Fixture failed to start: "+line);
            AttachService service=new AttachService();
            AttachService.Candidate candidate=new AttachService.Candidate(Long.toString(child.pid()));
            for(int i=0;i<20&&!service.candidates().contains(candidate);i++)Thread.sleep(150);
            if(!service.candidates().contains(candidate))throw new AssertionError("Fixture not detected");
            if(consent) {
                String result=service.attach(candidate);
                if(!"attached-headless".equals(result))throw new AssertionError("Unexpected state: "+result);
                if(!service.attach(candidate).startsWith("Already attached"))throw new AssertionError("Duplicate attach not rejected");
            } else {
                try { service.attach(candidate); throw new AssertionError("Non-consenting target was accepted"); }
                catch(java.io.IOException expected) {
                    if(!expected.getMessage().contains("not opted in"))throw expected;
                }
            }
        }finally{
            child.destroy();
            if(!child.waitFor(5,TimeUnit.SECONDS))child.destroyForcibly();
        }
    }
}

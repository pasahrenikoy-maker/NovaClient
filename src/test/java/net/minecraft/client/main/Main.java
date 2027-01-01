package net.minecraft.client.main;

/** Synthetic local attach test JVM. Not Minecraft or Minecraft game code. */
public final class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("FIXTURE_READY");
        System.out.flush();
        Thread.sleep(60_000);
    }
}

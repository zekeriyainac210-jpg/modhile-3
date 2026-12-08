package eglence;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec3;

// Kamera govdeden ayrilir, karakter oldugu yerde durur.
public final class Freecam {
    public static boolean acik;
    private static Vec3 yer = Vec3.ZERO;
    private static Vec3 eskiYer = Vec3.ZERO;
    private static float sonCan;

    private Freecam() {}

    public static void cevir(Minecraft mc) {
        if (mc.player == null) return;
        if (acik) {
            kapat(mc);
            return;
        }
        acik = true;
        yer = mc.player.getEyePosition();
        eskiYer = yer;
        sonCan = mc.player.getHealth();
        mc.player.input = new ClientInput(); // karakter hareket etmesin
    }

    public static void kapat(Minecraft mc) {
        if (!acik) return;
        acik = false;
        if (mc.player != null) mc.player.input = new KeyboardInput(mc.options);
    }

    public static void tick(Minecraft mc) {
        if (!acik) return;
        // Hasar alirsan kendiliginden kapanir
        if (mc.player.getHealth() < sonCan || mc.player.isDeadOrDying()) {
            kapat(mc);
            return;
        }
        sonCan = mc.player.getHealth();
        eskiYer = yer;
        if (mc.screen != null) return;

        double aci = Math.toRadians(mc.player.getYRot());
        Vec3 ileri = new Vec3(-Math.sin(aci), 0, Math.cos(aci));
        Vec3 sag = new Vec3(-Math.cos(aci), 0, -Math.sin(aci));
        Vec3 hareket = Vec3.ZERO;
        if (mc.options.keyUp.isDown()) hareket = hareket.add(ileri);
        if (mc.options.keyDown.isDown()) hareket = hareket.subtract(ileri);
        if (mc.options.keyRight.isDown()) hareket = hareket.add(sag);
        if (mc.options.keyLeft.isDown()) hareket = hareket.subtract(sag);
        if (mc.options.keyJump.isDown()) hareket = hareket.add(0, 1, 0);
        if (mc.options.keyShift.isDown()) hareket = hareket.add(0, -1, 0);
        yer = yer.add(hareket.scale(mc.options.keySprint.isDown() ? 1.6 : 0.7));
    }

    public static Vec3 konum(float ara) {
        return eskiYer.lerp(yer, ara);
    }
}

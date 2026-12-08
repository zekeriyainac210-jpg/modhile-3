package eglence.mixin;

import eglence.Freecam;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;

    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void eglence$freecam(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Freecam.acik || mc.player == null) return;
        Vec3 p = Freecam.konum(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        setRotation(mc.player.getYRot(), mc.player.getXRot());
        setPosition(p.x, p.y, p.z);
        detached = true; // kendi karakterin de gorunsun
    }
}

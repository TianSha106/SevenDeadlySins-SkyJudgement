package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 破限演出的客户端运镜：在距玩家 20 格外的位置以玩家为中心环绕，并随玩家一起上升。
 * 相机角度由服务端每 tick 下发的中心点/角度/半径/高度驱动。
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientLimitBreakCutscene {
    private static boolean active;
    private static double targetX;
    private static double targetY;
    private static double targetZ;
    private static double targetAngle;
    private static double targetRadius;
    private static double targetHeight;
    private static double currentX;
    private static double currentY;
    private static double currentZ;
    private static double currentAngle;
    private static boolean initialized;

    private ClientLimitBreakCutscene() {
    }

    public static void accept(int mode, double x, double y, double z,
                              double angle, double radius, double height) {
        if (mode == 0) {
            active = false;
            initialized = false;
            return;
        }
        active = true;
        targetX = x;
        targetY = y;
        targetZ = z;
        targetAngle = angle;
        targetRadius = radius;
        targetHeight = height;
        if (!initialized) {
            initialized = true;
            currentX = x;
            currentY = y;
            currentZ = z;
            currentAngle = angle;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!active) {
            return;
        }
        currentX += (targetX - currentX) * 0.35D;
        currentY += (targetY - currentY) * 0.35D;
        currentZ += (targetZ - currentZ) * 0.35D;
        double delta = Mth.wrapDegrees((float) (targetAngle - currentAngle));
        currentAngle += delta * 0.35D;

        double camX = currentX + Math.cos(currentAngle) * targetRadius;
        double camY = currentY + targetHeight;
        double camZ = currentZ + Math.sin(currentAngle) * targetRadius;

        Camera camera = event.getCamera();
        camera.setPosition(camX, camY, camZ);

        double dx = currentX - camX;
        double dy = currentY - camY;
        double dz = currentZ - camZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
        event.setYaw(yaw);
        event.setPitch(pitch);
    }
}

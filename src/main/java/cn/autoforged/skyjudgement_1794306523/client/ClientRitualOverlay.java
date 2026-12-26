package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 处刑仪式的客户端表现：
 * <ul>
 *     <li>视角运镜：仪式蓄力时把摄像机平移到玩家右侧一格，挥砍开始时回到原视角；</li>
 *     <li>世界染色：刺阶段用后处理着色器把浅色方块染红、深色方块染黑、天空保持红色
 *     （不再用铺满屏幕的黑红 GUI 遮罩）。</li>
 * </ul>
 */
// AUTOFORGE-FALLBACK: 前置 wom/epicfight 未提供全屏后处理/滤镜能力,此处退回原版后处理着色器实现
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientRitualOverlay {
    private static final ResourceLocation RITUAL_SHADER =
            new ResourceLocation(SkyJudgementMod.MOD_ID, "shaders/post/sky_judgement.json");

    private static boolean shaderActive;
    private static Vec3 targetOffset = Vec3.ZERO;
    private static Vec3 currentOffset = Vec3.ZERO;

    private ClientRitualOverlay() {
    }

    public static void accept(boolean overlay, int cameraMode, double x, double y, double z) {
        setShader(overlay);
        targetOffset = cameraMode == 1 ? new Vec3(x, y, z) : Vec3.ZERO;
    }

    private static void setShader(boolean value) {
        if (value == shaderActive) {
            return;
        }
        shaderActive = value;
        Minecraft minecraft = Minecraft.getInstance();
        if (value) {
            minecraft.gameRenderer.loadEffect(RITUAL_SHADER);
        } else {
            minecraft.gameRenderer.shutdownEffect();
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        Vec3 delta = targetOffset.subtract(currentOffset);
        if (delta.lengthSqr() < 1.0E-8D && currentOffset.lengthSqr() < 1.0E-8D) {
            return;
        }
        currentOffset = currentOffset.add(delta.scale(0.2D));
        if (currentOffset.lengthSqr() < 1.0E-6D) {
            currentOffset = Vec3.ZERO;
        }
        Camera camera = event.getCamera();
        Vec3 pos = camera.getPosition();
        // 运镜：把摄像机整体平移到目标位置（叠加在玩家眼睛位置之上）。
        camera.setPosition(pos.x + currentOffset.x, pos.y + currentOffset.y, pos.z + currentOffset.z);
    }
}

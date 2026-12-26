package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.entity.LazynessSpearEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 懒惰之枪视觉实体渲染器。
 *
 * <p>不再直接沿用 {@link ItemEntityRenderer} 的旋转/弹跳逻辑，而是手动按同步的
 * 缩放与朝向摆放长枪模型：</p>
 * <ul>
 *     <li>需求 5：飞行/悬浮时使用与手持一致的基础缩放；</li>
 *     <li>需求 9/10：悬浮时头部朝上，飞出时头部朝着飞行方向；</li>
 *     <li>需求 11：超限蓄力时放大到基础缩放的 3 倍。</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public class LazynessSpearEntityRenderer extends ItemEntityRenderer {
    private static final float IN_PLANE_TILT_DEGREES = 45.0F;

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public LazynessSpearEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ItemEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (!(entity instanceof LazynessSpearEntity spear)) {
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
            return;
        }
        float scale = spear.getRenderScale();
        ItemStack stack = spear.getItem();
        BakedModel model = this.itemRenderer.getModel(stack, spear.level(), null, spear.getId());

        poseStack.pushPose();
        // 让模型中心大致落在实体坐标上方，随后应用整体缩放。
        poseStack.translate(0.0D, 0.5D * scale, 0.0D);
        poseStack.scale(scale, scale, scale);
        // 把局部 +Y 对齐到同步的朝向：先水平偏航，再俯仰，最后让贴图里的枪尖转正。
        poseStack.mulPose(Axis.YP.rotationDegrees(spear.getRenderYaw()));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F - spear.getRenderPitch()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(IN_PLANE_TILT_DEGREES));
        this.itemRenderer.render(stack, ItemDisplayContext.NONE, false, poseStack, buffer,
                packedLight, OverlayTexture.NO_OVERLAY, model);
        poseStack.popPose();
    }
}

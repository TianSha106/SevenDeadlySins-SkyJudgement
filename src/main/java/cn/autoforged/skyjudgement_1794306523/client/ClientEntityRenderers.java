package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.entity.LustArrowEntity;
import cn.autoforged.skyjudgement_1794306523.registry.ModEntities;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端实体渲染器注册。
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientEntityRenderers {
    private ClientEntityRenderers() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // 渲染器以 ItemEntity 为泛型参数（复用原版物品渲染），这里显式指定 provider 类型。
        event.registerEntityRenderer(ModEntities.LAZYNESS_SPEAR.get(),
                (EntityRendererProvider<ItemEntity>) context -> new LazynessSpearEntityRenderer(context));
        // 色欲之弓的箭复用原版箭矢贴图。
        event.registerEntityRenderer(ModEntities.LUST_ARROW.get(), context -> new ArrowRenderer<LustArrowEntity>(context) {
            private static final ResourceLocation TEXTURE =
                    new ResourceLocation("minecraft", "textures/entity/projectiles/arrow.png");

            @Override
            public ResourceLocation getTextureLocation(LustArrowEntity entity) {
                return TEXTURE;
            }
        });
    }
}

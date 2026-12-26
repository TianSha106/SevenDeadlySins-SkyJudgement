package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.entity.LazynessSpearEntity;
import cn.autoforged.skyjudgement_1794306523.entity.LustArrowEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组实体注册：懒惰之枪的悬浮/飞行视觉实体，以及色欲之弓的自定义箭。
 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SkyJudgementMod.MOD_ID);

    public static final RegistryObject<EntityType<LazynessSpearEntity>> LAZYNESS_SPEAR =
            ENTITY_TYPES.register("lazyness_spear", () -> EntityType.Builder
                    // 显式类型参数，避免方法引用把 T 推断成 Entity 导致构造参数不匹配。
                    .<LazynessSpearEntity>of(LazynessSpearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("lazyness_spear"));

    /** 色欲之弓射出的箭：带粉色拖尾与蓄力破坏/眩晕逻辑。 */
    public static final RegistryObject<EntityType<LustArrowEntity>> LUST_ARROW =
            ENTITY_TYPES.register("lust_arrow", () -> EntityType.Builder
                    .<LustArrowEntity>of(LustArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(5)
                    .build("lust_arrow"));

    private ModEntities() {
    }

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}

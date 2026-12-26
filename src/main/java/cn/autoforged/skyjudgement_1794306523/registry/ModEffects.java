package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import org.joml.Vector3f;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组状态效果。
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SkyJudgementMod.MOD_ID);

    /** 暴怒：由暴怒断剑蹲下右键获得，持续期间造成的伤害 ×3（具体倍率在 FuryCombatEvents 中处理）。 */
    public static final RegistryObject<MobEffect> RAGE = MOB_EFFECTS.register("rage",
            // MobEffect 的构造函数是 protected，匿名子类用于暴露可实例化版本。
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFF6A00) {
            });

    /**
     * 眩晕：由色欲之弓射出的箭命中时施加。移动速度归零，并在目标周围持续散发紫色粒子
     * （原版没有「紫色发光」的通用手段，这里用紫色着色粉尘表现「紫色光芒」）。
     */
    public static final RegistryObject<MobEffect> STUN = MOB_EFFECTS.register("stun",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8A2BE2) {
                @Override
                public void applyEffectTick(LivingEntity entity, int amplifier) {
                    entity.setDeltaMovement(Vec3.ZERO);
                    if (entity.level() instanceof ServerLevel serverLevel) {
                        // AUTOFORGE-FALLBACK: 前置 wom 未提供紫色发光/紫色粒子,此处退回原版着色粉尘实现
                        serverLevel.sendParticles(
                                new DustParticleOptions(new Vector3f(0.65F, 0.2F, 1.0F), 1.6F),
                                entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(),
                                4, 0.35D, entity.getBbHeight() * 0.4D, 0.35D, 0.0D);
                    }
                }

                @Override
                public boolean isDurationEffectTick(int duration, int amplifier) {
                    return true;
                }
            }.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    "6f1b0c2a-6c94-4a8d-b6a7-6f0f4e3d2c11",
                    -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    private ModEffects() {
    }

    public static void register(IEventBus eventBus) {
        MOB_EFFECTS.register(eventBus);
    }
}

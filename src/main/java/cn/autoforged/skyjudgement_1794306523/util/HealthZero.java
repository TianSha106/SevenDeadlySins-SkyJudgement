package cn.autoforged.skyjudgement_1794306523.util;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 「改血」处决工具：直接把目标生物的血量设为 0，而不是造成一次伤害。
 *
 * <p>原版 {@link LivingEntity#setHealth(float)} 只写同步生命值，不会触发死亡结算
 * （{@code die} 仅在 {@code hurt} 分支里被调用）。因此这里在置 0 后显式调用
 * {@link LivingEntity#die(DamageSource)}，让死亡事件、掉落与击杀计数照常发生。</p>
 */
public final class HealthZero {
    private HealthZero() {
    }

    public static void execute(LivingEntity target, DamageSource source) {
        if (target == null || target.level().isClientSide || target.isRemoved()) {
            return;
        }
        target.setHealth(0.0F);
        // die 内部自带 !isRemoved() && !dead 守卫，重复调用安全。
        target.die(source);
    }
}

package cn.autoforged.skyjudgement_1794306523.event;

import cn.autoforged.skyjudgement_1794306523.item.ArrogantSickleItem;
import cn.autoforged.skyjudgement_1794306523.item.FuryBrokenSwordItem;
import cn.autoforged.skyjudgement_1794306523.item.LazynessSpearItem;
import cn.autoforged.skyjudgement_1794306523.item.LustBowlItem;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 暴怒断剑的击杀计数、暴怒增伤、手持粒子与 HUD 同步；
 * 同时为傲慢之镰补充红黑环绕粒子。
 */
public final class FuryCombatEvents {
    private static final Map<UUID, Boolean> HUD_VISIBLE = new HashMap<>();

    private FuryCombatEvents() {
    }

    /**
     * 暴怒效果：造成的伤害 ×3（对所有武器生效）。
     * 用 LOWEST 优先级保证在其他伤害改写之后再乘算。
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHurtRage(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }
        if (player.hasEffect(ModEffects.RAGE.get())) {
            event.setAmount(event.getAmount() * 3.0F);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide || !(event.getEntity() instanceof Enemy)) {
            return;
        }
        if (!FuryBrokenSwordItem.isHoldingSword(player)) {
            return;
        }
        FuryBrokenSwordItem.addKill(player);
        int kills = FuryBrokenSwordItem.getKills(player);
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetwork.sendFuryHud(serverPlayer, kills, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        boolean holdingSword = FuryBrokenSwordItem.isHoldingSword(player);
        Boolean lastVisible = HUD_VISIBLE.get(player.getUUID());
        if (lastVisible == null || lastVisible != holdingSword) {
            HUD_VISIBLE.put(player.getUUID(), holdingSword);
            ModNetwork.sendFuryHud(serverPlayer, FuryBrokenSwordItem.getKills(player), holdingSword);
        }

        boolean holdingSickle = ArrogantSickleItem.isHoldingSickle(player);
        boolean holdingSpear = LazynessSpearItem.isHoldingSpear(player);
        boolean holdingBow = LustBowlItem.isHoldingBow(player);
        if (!holdingSword && !holdingSickle && !holdingSpear && !holdingBow) {
            return;
        }
        if (player.tickCount % 2 != 0) {
            return;
        }
        int step = player.tickCount / 2;
        for (int i = 0; i < 4; i++) {
            double angle = step * 0.25D + i * (Math.PI * 0.5D);
            double x = player.getX() + Math.cos(angle) * 1.15D;
            double z = player.getZ() + Math.sin(angle) * 1.15D;
            double y = player.getY() + 0.4D + (i % 3) * 0.5D;
            if (holdingSickle) {
                // 需求 1：镰刀环绕粒子改为和断剑绿色粉尘一样小的着色粉尘，只保留红/黑配色。
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.05F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                // AUTOFORGE-FALLBACK: 前置 wom 未提供黑色环绕粒子,此处退回原版着色粉尘实现
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.05F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (holdingSword) {
                // 需求 1：断剑黄色粒子也改为绿色同款着色粉尘，只换成黄色；
                // 绿色粒子保持前置没有、退回原版着色粉尘。
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                // AUTOFORGE-FALLBACK: 前置 wom 未提供绿色粒子,此处退回原版着色粉尘实现
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(0.35F, 1.0F, 0.25F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (holdingSpear) {
                // 需求 2：手持懒惰之枪时环绕黄色与黑色粒子。
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                // AUTOFORGE-FALLBACK: 前置 wom 未提供黑色环绕粒子,此处退回原版着色粉尘实现
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.05F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (holdingBow) {
                // 需求：手持色欲之弓时环绕粉、白两色粒子。
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.75F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                // AUTOFORGE-FALLBACK: 前置 wom 未提供白色环绕粒子,此处退回原版着色粉尘实现
                serverPlayer.serverLevel().sendParticles(
                        new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.0F),
                        x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}

package cn.autoforged.skyjudgement_1794306523.event;

import cn.autoforged.skyjudgement_1794306523.item.ArrogantSickleItem;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.registry.ModSounds;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import reascer.wom.particle.WOMParticles;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 傲慢之镰的普通攻击与被动实现。
 * 左键攻击的挥舞/重击/离地砸地伤害统一为 12 点（音效与粒子仍按第 1、2 下挥舞、
 * 第 3 下重击、离地砸地区分）。已用镰刀击杀过的生物类型会被「改血」直杀，
 * 并在玩家手持镰刀时显示红色发光轮廓。
 */
public final class SickleCombatEvents {
    // 需求 1：傲慢之镰攻击伤害统一为 12 点。
    private static final float SWEEP_DAMAGE = 12.0F;
    private static final float HEAVY_DAMAGE = 12.0F;
    private static final float SLAM_DAMAGE = 12.0F;
    private static final double GLOW_RADIUS = 24.0D;

    private static final Map<UUID, Integer> HIT_COUNTER = new HashMap<>();

    private SickleCombatEvents() {
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide || !player.getMainHandItem().is(ModItems.ARROGANT_SICKLE.get())) {
            return;
        }
        LivingEntity target = event.getEntity();
        ServerPlayer serverPlayer = player instanceof ServerPlayer sp ? sp : null;

        // 需求 2：已击杀过的类型直接「改血」处决——把目标血量设为 0，而不是造成伤害。
        if (ArrogantSickleItem.hasKilled(player, target.getType())) {
            event.setCanceled(true);
            HealthZero.execute(target, event.getSource());
            play(serverPlayer, ModSounds.SICKLE_STRONG, target.position());
            return;
        }

        boolean airborne = !player.onGround();
        if (airborne) {
            event.setAmount(SLAM_DAMAGE);
            HIT_COUNTER.put(player.getUUID(), 0);
            play(serverPlayer, ModSounds.SICKLE_SLAM, target.position());
            particles(serverPlayer, WOMParticles.WOM_GROUND_SLAM.get(), target.position(), 24, 1.2D);
        } else {
            int index = HIT_COUNTER.getOrDefault(player.getUUID(), 0) % 3;
            if (index == 2) {
                event.setAmount(HEAVY_DAMAGE);
                play(serverPlayer, ModSounds.SICKLE_STRONG, target.position());
                play(serverPlayer, ModSounds.SICKLE_KNOCK, target.position());
                particles(serverPlayer, WOMParticles.SOLAR_CUT.get(), target.position(), 8, 0.5D);
            } else {
                event.setAmount(SWEEP_DAMAGE);
                play(serverPlayer, index == 0 ? ModSounds.SICKLE_SWING : ModSounds.SICKLE_WEAK,
                        target.position());
            }
            HIT_COUNTER.put(player.getUUID(), index + 1);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }
        if (player.getMainHandItem().is(ModItems.ARROGANT_SICKLE.get())) {
            ArrogantSickleItem.recordKill(player, event.getEntity().getType());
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
        if (player.tickCount % 10 != 0) {
            return;
        }
        if (!ArrogantSickleItem.isHoldingSickle(player)) {
            return;
        }
        Set<String> killed = ArrogantSickleItem.killedTypeIds(player);
        if (killed.isEmpty()) {
            return;
        }
        Level level = player.level();
        AABB area = player.getBoundingBox().inflate(GLOW_RADIUS);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator());
        for (LivingEntity entity : nearby) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            if (id != null && killed.contains(id.toString())) {
                // 红色发光：原版 GLOWING 轮廓 + WOM 血色粒子补充红光观感。
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 24, 0, false, false, false));
                Vec3 pos = entity.position();
                serverPlayer.serverLevel().sendParticles(WOMParticles.SOLAR_OBSCURIDAD_CUT.get(),
                        pos.x, pos.y + entity.getBbHeight() * 0.6D, pos.z,
                        2, 0.3D, 0.3D, 0.3D, 0.0D);
            }
        }
    }

    private static void play(ServerPlayer player, net.minecraftforge.registries.RegistryObject<net.minecraft.sounds.SoundEvent> sound, Vec3 pos) {
        if (player == null) {
            return;
        }
        player.serverLevel().playSound(null, pos.x, pos.y, pos.z,
                sound.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void particles(ServerPlayer player, ParticleOptions particle, Vec3 pos, int count, double spread) {
        if (player == null) {
            return;
        }
        player.serverLevel().sendParticles(particle, pos.x, pos.y + 0.8D, pos.z,
                count, spread, spread * 0.5D, spread, 0.02D);
    }
}

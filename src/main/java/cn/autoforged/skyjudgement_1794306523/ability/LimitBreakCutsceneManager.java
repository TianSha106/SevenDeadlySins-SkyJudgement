package cn.autoforged.skyjudgement_1794306523.ability;

import cn.autoforged.skyjudgement_1794306523.entity.LazynessSpearEntity;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModSounds;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import reascer.wom.particle.WOMParticles;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 破限器放入傲慢之镰并破限后的演出动画（服务端调度）。
 *
 * <p>时间轴（tick，200 tick = 10 秒）：</p>
 * <ul>
 *     <li>0-200：天空变红；玩家从原地缓缓上升约 16 格；镜头在距玩家 20 格外以玩家为中心
 *     旋转，同时随玩家一起上升；身后浮现傲慢之镰；以玩家为中心的红色光束从内向外逐渐
 *     扩散、由暗到亮，第 200 tick（10 秒）时恰好覆盖到最外圈的生物。</li>
 *     <li>200-260：镜头回到玩家视角，傲慢之镰刀口朝下、向着地面 3 秒劈下，对被光束
 *     笼罩的生物「改血」处决（对应 2000 点伤害）。</li>
 *     <li>260-300：玩家缓缓落回地面、天空恢复，迟到 2 秒结束。</li>
 * </ul>
 * 已实现、未实机验证。
 */
public final class LimitBreakCutsceneManager {
    private static final int RISE_END = 200;
    private static final int SLASH_END = 260;
    private static final int END = 300;
    private static final double RISE_HEIGHT = 16.0D;
    private static final double CAMERA_RADIUS = 20.0D;
    private static final double CAMERA_HEIGHT = 4.0D;
    private static final double BEAM_RANGE = 1000.0D;

    private static final Map<UUID, Cutscene> ACTIVE = new HashMap<>();

    private LimitBreakCutsceneManager() {
    }

    public static boolean isActive(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer player, ItemStack sickle) {
        if (ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        Cutscene cutscene = new Cutscene(player.position(), sickle.copy());
        ACTIVE.put(player.getUUID(), cutscene);

        player.setInvulnerable(true);
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        // 需求：演出期间天空变为红色。
        ModNetwork.sendOverlay(player, true);
        cutscene.spawnSickle(player.serverLevel());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Cutscene>> it = ACTIVE.entrySet().iterator();
        List<Map.Entry<UUID, Cutscene>> finished = new ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<UUID, Cutscene> entry = it.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (entry.getValue().tick(player)) {
                finished.add(entry);
            }
        }
        for (Map.Entry<UUID, Cutscene> entry : finished) {
            ACTIVE.remove(entry.getKey());
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
        }
    }

    private static final class Cutscene {
        private final Vec3 origin;
        private final ItemStack sickle;
        private final Set<UUID> beamed = new HashSet<>();
        private final List<BeamCandidate> candidates = new ArrayList<>();
        private int tick;
        private double angle;
        private double outerRadius;
        private boolean candidatesInitialized;
        private LazynessSpearEntity sickleEntity;
        private boolean impacted;

        private Cutscene(Vec3 origin, ItemStack sickle) {
            this.origin = origin;
            this.sickle = sickle;
        }

        private void spawnSickle(ServerLevel level) {
            Vec3 pos = behindPoint(origin, 0.0D);
            sickleEntity = new LazynessSpearEntity(level, pos.x, pos.y, pos.z, sickle.copy());
            sickleEntity.setNoGravity(true);
            sickleEntity.setDeltaMovement(Vec3.ZERO);
            sickleEntity.setRenderScale(3.0F);
            sickleEntity.setRenderDirection(0.0F, 90.0F);
            level.addFreshEntity(sickleEntity);
        }

        private boolean tick(ServerPlayer player) {
            if (player == null || !player.isAlive() || player.isRemoved()) {
                return abort(player);
            }
            tick++;
            ServerLevel level = player.serverLevel();
            player.setNoGravity(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 6, false, false, false));

            if (tick <= RISE_END) {
                if (!candidatesInitialized) {
                    initCandidates(level, player);
                }
                rise(player);
                angle += 0.05D;
                ModNetwork.sendCutsceneCamera(player, 1,
                        player.getX(), player.getY() + 1.0D, player.getZ(),
                        angle, CAMERA_RADIUS, CAMERA_HEIGHT);
                // 需求：光束以玩家为中心从内向外扩散，第 10 秒正好覆盖到最外圈的生物。
                double progress = tick / (double) RISE_END;
                refreshBeamed(player, outerRadius * progress);
                if (tick % 10 == 1) {
                    drawBeams(level, (float) Math.max(0.05D, progress));
                }
                updateSickleBehind(player);
            } else if (tick == RISE_END + 1) {
                ModNetwork.sendCutsceneCamera(player, 0, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
                player.connection.teleport(player.getX(), player.getY(), player.getZ(),
                        player.getYRot(), 25.0F);
                refreshBeamed(player, outerRadius);
                drawBeams(level, 1.0F);
            } else if (tick < SLASH_END) {
                holdHeight(player);
                if (tick % 10 == 0) {
                    drawBeams(level, 1.0F);
                }
                updateSickleSlash(player);
            } else if (tick == SLASH_END) {
                impact(level, player);
            } else if (tick < END) {
                descend(player);
            } else {
                finish(level, player);
                return true;
            }
            return false;
        }

        private void rise(ServerPlayer player) {
            double ratio = Math.min(1.0D, tick / (double) RISE_END);
            double y = origin.y + RISE_HEIGHT * ratio;
            player.connection.teleport(origin.x, y, origin.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
        }

        private void holdHeight(ServerPlayer player) {
            double y = origin.y + RISE_HEIGHT;
            player.connection.teleport(origin.x, y, origin.z, player.getYRot(), 25.0F);
            player.setDeltaMovement(Vec3.ZERO);
        }

        private void descend(ServerPlayer player) {
            double ratio = (tick - SLASH_END) / (double) (END - SLASH_END);
            double y = origin.y + RISE_HEIGHT * (1.0D - ratio);
            player.connection.teleport(origin.x, y, origin.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
        }

        private void updateSickleBehind(ServerPlayer player) {
            if (sickleEntity == null || !sickleEntity.isAlive()) {
                return;
            }
            Vec3 pos = behindPoint(player.position(), 2.0D);
            sickleEntity.setPos(pos.x, pos.y, pos.z);
            sickleEntity.setDeltaMovement(Vec3.ZERO);
            sickleEntity.setRenderDirection(0.0F, 90.0F);
        }

        private void updateSickleSlash(ServerPlayer player) {
            if (sickleEntity == null || !sickleEntity.isAlive()) {
                return;
            }
            double ratio = (tick - RISE_END) / (double) (SLASH_END - RISE_END);
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0D, look.z);
            if (flat.lengthSqr() < 1.0E-4D) {
                flat = new Vec3(0.0D, 0.0D, 1.0D);
            }
            flat = flat.normalize().scale(3.0D);
            // 需求：镰刀从玩家高处向着地面劈下（终点落在起始地面附近），刀口朝下。
            double startY = player.getY() + 6.0D;
            double endY = origin.y + 0.5D;
            double y = startY + (endY - startY) * ratio;
            Vec3 pos = new Vec3(player.getX() + flat.x, y, player.getZ() + flat.z);
            sickleEntity.setPos(pos.x, pos.y, pos.z);
            sickleEntity.setDeltaMovement(Vec3.ZERO);
            // 从水平逐渐转到刀口垂直朝下（pitch 0 → -90）；不再生成黄色粒子。
            float yaw = (float) Math.toDegrees(Math.atan2(flat.x, flat.z));
            float pitch = (float) (-90.0D * ratio);
            sickleEntity.setRenderDirection(yaw, pitch);
        }

        /** 破限开始时记录范围内所有生物的初始水平距离；之后光束半径按进度扩散。 */
        private void initCandidates(ServerLevel level, ServerPlayer player) {
            candidatesInitialized = true;
            candidates.clear();
            outerRadius = 0.0D;
            AABB area = player.getBoundingBox().inflate(BEAM_RANGE);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player))) {
                double dx = mob.getX() - player.getX();
                double dz = mob.getZ() - player.getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                candidates.add(new BeamCandidate(mob.getUUID(), distance));
                if (distance > outerRadius) {
                    outerRadius = distance;
                }
            }
            if (outerRadius < 1.0D) {
                outerRadius = 1.0D;
            }
        }

        private void refreshBeamed(ServerPlayer player, double radius) {
            beamed.clear();
            for (BeamCandidate candidate : candidates) {
                if (candidate.distance() <= radius) {
                    beamed.add(candidate.id());
                }
            }
        }

        private void drawBeams(ServerLevel level, float intensity) {
            if (beamed.isEmpty()) {
                return;
            }
            int redCount = Math.max(1, Math.round(6.0F * intensity));
            for (UUID id : beamed) {
                Entity entity = level.getEntity(id);
                if (!(entity instanceof LivingEntity mob) || !mob.isAlive()) {
                    continue;
                }
                double topY = mob.getY() + 60.0D;
                // BLACK_RAY 的客户端 Provider 把速度参数当作射线终点绝对坐标。
                for (ServerPlayer receiver : level.players()) {
                    level.sendParticles(receiver, WOMParticles.BLACK_RAY.get(), true,
                            mob.getX(), topY, mob.getZ(), 0,
                            mob.getX(), mob.getY(), mob.getZ(), 1.0D);
                }
                level.sendParticles(WOMParticles.SOLAR_OBSCURIDAD_CUT.get(),
                        mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(),
                        redCount, 0.25D, 1.2D, 0.25D, 0.0D);
            }
        }

        private Vec3 behindPoint(Vec3 base, double extraUp) {
            Vec3 look = new Vec3(base.x - origin.x, 0.0D, base.z - origin.z);
            if (look.lengthSqr() < 1.0E-4D) {
                look = new Vec3(0.0D, 0.0D, 1.0D);
            }
            look = look.normalize();
            return new Vec3(base.x - look.x * 1.5D,
                    base.y + 2.0D + extraUp,
                    base.z - look.z * 1.5D);
        }

        private void impact(ServerLevel level, ServerPlayer player) {
            if (impacted) {
                return;
            }
            impacted = true;
            for (UUID id : beamed) {
                Entity entity = level.getEntity(id);
                if (entity instanceof LivingEntity victim && victim.isAlive()) {
                    // 需求：对被红色光束笼罩的生物造成 2000 点伤害，改血（直接置 0）。
                    HealthZero.execute(victim, level.damageSources().magic());
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.JUDGEMENT_HIT.get(), SoundSource.PLAYERS, 3.0F, 0.5F);
            if (sickleEntity != null) {
                if (sickleEntity.isAlive()) {
                    sickleEntity.discard();
                }
                sickleEntity = null;
            }
        }

        private void finish(ServerLevel level, ServerPlayer player) {
            ModNetwork.sendOverlay(player, false);
            ModNetwork.sendCutsceneCamera(player, 0, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
            player.connection.teleport(origin.x, origin.y, origin.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.setNoGravity(false);
            player.setInvulnerable(false);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            discardSickle();
        }

        private boolean abort(ServerPlayer player) {
            discardSickle();
            if (player != null) {
                ModNetwork.sendOverlay(player, false);
                ModNetwork.sendCutsceneCamera(player, 0, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
                player.setNoGravity(false);
                player.setInvulnerable(false);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            return true;
        }

        private void discardSickle() {
            if (sickleEntity != null) {
                if (sickleEntity.isAlive()) {
                    sickleEntity.discard();
                }
                sickleEntity = null;
            }
        }

        /** 破限开始时记录的一只生物：UUID + 相对玩家的初始水平距离。 */
        private record BeamCandidate(UUID id, double distance) {
        }
    }
}

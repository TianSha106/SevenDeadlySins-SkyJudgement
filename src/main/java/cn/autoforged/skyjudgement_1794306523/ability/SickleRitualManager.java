package cn.autoforged.skyjudgement_1794306523.ability;

import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.registry.ModSounds;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import reascer.wom.gameasset.WOMAnimations;
import reascer.wom.particle.WOMParticles;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPModifyPlayerData;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 傲慢之镰主动技能「处刑仪式」的服务端调度器。
 *
 * 时间轴（单位：tick，20 tick = 1 秒）：
 * <ul>
 *     <li>0-40：体力清零、锁死移动、全程无敌，玩家蹲下，镜头运到右侧一格并平滑转向聚集点；</li>
 *     <li>40：把 50 格内最近 24 只生物聚集到玩家前方，并冻结它们的移动/AI；</li>
 *     <li>80-160：镜头切回原视角，玩家闪现到目标生物前方 2 格，用同步动画连续挥砍 4 秒；</li>
 *     <li>160：回到技能发动地点，镰刀离手并悬浮到生物上方 5 格；</li>
 *     <li>180-220：黑红色尖刺从地面破土而出，全程开启世界红黑染色；</li>
 *     <li>220：尖刺爆发对被聚集生物「改血」处决（血量直接置 0，对应 700 点大招），镰刀回到背包；</li>
 *     <li>240：回到发动地点、解除无敌与移动限制，仪式结束。</li>
 * </ul>
 * 已实现、未实机验证。
 */
public final class SickleRitualManager {
    private static final Map<UUID, Ritual> ACTIVE = new HashMap<>();

    private SickleRitualManager() {
    }

    public static boolean isActive(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void start(ServerPlayer player, ItemStack stack, InteractionHand hand) {
        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            flat = new Vec3(0.0D, 0.0D, 1.0D);
        }
        flat = flat.normalize();
        Vec3 gatherPoint = origin.add(flat.scale(10.0D));
        // 需求 4：记录触发瞬间的真实朝向，蓄力时平滑转向最近生物，
        // 不再每 tick 根据实时朝向重新计算右侧方向（那会造成视角疯狂旋转）。
        Vec3 aimPoint = nearestMobPoint(player, origin, gatherPoint);
        float aimYaw = yawToward(origin, aimPoint);
        // 需求 1：运镜目标 = 玩家坐标右侧一格（世界坐标偏移），由客户端在相机事件中叠加。
        Vec3 right = new Vec3(-flat.z, 0.0D, flat.x);
        Vec3 cameraOffset = right.scale(1.0D);
        // 需求 3：若玩家仍在原版模式，临时切入史诗战斗模式并同步给客户端，
        // 否则战斗动画不会在客户端渲染，看起来就像"没有挥动动作"。
        ServerPlayerPatch modePatch = EpicFightCapabilities.getServerPlayerPatch(player);
        boolean wasEpicFight = modePatch != null && modePatch.isEpicFightMode();
        if (modePatch != null && !wasEpicFight) {
            modePatch.toEpicFightMode(false);
            EpicFightNetworkManager.sendToAllPlayerTrackingThisEntityWithSelf(
                    SPModifyPlayerData.setPlayerMode(player.getId(), modePatch.getPlayerMode()), player);
        }
        ACTIVE.put(player.getUUID(), new Ritual(origin, gatherPoint, stack.copy(), hand, aimYaw, wasEpicFight));
        // 需求 3：整个仪式期间玩家无敌（开始即设置，结束才解除）。
        player.setInvulnerable(true);
        // 需求 2：右键发动技能立刻清空体力，并锁死移动（限制时长覆盖整段仪式）。
        clearStamina(player);
        lockMovement(player);
        // 需求 3：蓄力时蹲下（共享标志 + Pose 双写，服务端同步到客户端）。
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        playAnimation(player, WOMAnimations.LONGSWORD_BUSTER_WINDUP);
        // 需求 1：蓄力阶段把镜头运到右侧一格。
        ModNetwork.sendCamera(player, 1, cameraOffset.x, cameraOffset.y, cameraOffset.z);
    }

    private static float yawToward(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        return (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }

    private static Vec3 nearestMobPoint(ServerPlayer player, Vec3 origin, Vec3 fallback) {
        AABB area = player.getBoundingBox().inflate(50.0D);
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : player.serverLevel().getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player))) {
            double dist = entity.position().distanceToSqr(origin);
            if (dist < best) {
                best = dist;
                nearest = entity;
            }
        }
        return nearest == null ? fallback : nearest.position();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Ritual>> it = ACTIVE.entrySet().iterator();
        List<Map.Entry<UUID, Ritual>> finished = new ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<UUID, Ritual> entry = it.next();
            Ritual ritual = entry.getValue();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            boolean done = ritual.tick(player);
            if (done) {
                finished.add(entry);
            }
        }
        for (Map.Entry<UUID, Ritual> entry : finished) {
            ACTIVE.remove(entry.getKey());
        }
    }

    /**
     * 需求 3：仪式期间取消一切对施法玩家的攻击，保证不会受到任何伤害。
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
        }
    }

    private static void clearStamina(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null) {
            patch.setStamina(0.0F);
            patch.setStaminaRegenAwaitTicks(700);
        }
    }

    private static void lockMovement(ServerPlayer player) {
        // 需求 2 / 6：高等级缓慢把玩家钉在原地，持续时间覆盖整段仪式，结束时解除。
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 6, false, false, false));
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
    }

    private static void unlockMovement(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.setShiftKeyDown(false);
        player.setPose(Pose.STANDING);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void playAnimation(ServerPlayer player, AssetAccessor<? extends StaticAnimation> animation) {
        // 需求 2：必须用同步版动画，服务端播放的同时把动画包发给跟踪该玩家的客户端，
        // 否则动画只在服务端“播放”，客户端永远看不到挥砍动作。
        try {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null) {
                patch.playAnimationSynchronized(animation, 0.1F);
            }
        } catch (RuntimeException ignored) {
            // 动画系统异常时不影响仪式流程；原版 player.swing 仍提供基础挥动表现。
        }
    }

    private static final class Ritual {
        private static final int MAX_GATHERED = 24;

        private final Vec3 origin;
        private final Vec3 gatherPoint;
        private final ItemStack scythe;
        private final InteractionHand hand;
        private final List<UUID> gathered = new ArrayList<>();
        private final Map<UUID, Boolean> frozenNoAi = new HashMap<>();
        private final Map<UUID, Vec3> pinnedPositions = new HashMap<>();
        private final float aimYaw;
        private final boolean wasEpicFight;
        private float currentYaw;
        private int tick;
        private boolean scytheTaken;
        private Vec3 anchor;
        private ItemEntity floatingScythe;

        private Ritual(Vec3 origin, Vec3 gatherPoint, ItemStack scythe, InteractionHand hand,
                       float aimYaw, boolean wasEpicFight) {
            this.origin = origin;
            this.gatherPoint = gatherPoint;
            this.scythe = scythe;
            this.hand = hand;
            this.anchor = gatherPoint;
            this.aimYaw = aimYaw;
            this.currentYaw = aimYaw;
            this.wasEpicFight = wasEpicFight;
        }

        private boolean tick(ServerPlayer player) {
            if (player == null || !player.isAlive() || player.isRemoved()) {
                return abort(player);
            }
            tick++;
            ServerLevel level = player.serverLevel();
            player.setDeltaMovement(Vec3.ZERO);
            // 需求 4：仪式期间附近生物无法移动，每 tick 都钉住它们。
            freezeNearbyMobs(level, player);
            pinFrozenMobs(level);

            if (tick < 40) {
                // 需求 1：蓄力期间平滑转动视角，朝向即将聚集生物的位置。
                aimTowardGather(player);
            } else if (tick == 40) {
                player.setShiftKeyDown(false);
                player.setPose(Pose.STANDING);
                gatherMobs(level, player);
            } else if (tick == 80) {
                // 需求 1：开始挥砍时把镜头切回原视角。
                ModNetwork.sendCamera(player, 0, 0.0D, 0.0D, 0.0D);
                beginAssault(level, player);
                swing(level, player);
            } else if (tick > 80 && tick < 160) {
                swing(level, player);
            } else if (tick == 160) {
                // 需求 7：挥舞结束回到技能发动地点；需求 5：镰刀离手并悬浮到生物上方 5 格。
                retreat(level, player);
            } else if (tick == 180) {
                startSpikes(level, player);
            } else if (tick > 180 && tick < 220) {
                spikes(level, player);
            } else if (tick == 220) {
                spikeImpact(level, player);
                endSpikes(player);
            } else if (tick == 240) {
                finish(level, player);
                return true;
            }
            return false;
        }

        private void aimTowardGather(ServerPlayer player) {
            // 需求 4：每 tick 只朝固定目标偏转有限角度，形成可控的平滑镜头移动，
            // 而不是每 tick 重新取实时朝向导致的「疯狂换视角」。
            float delta = Mth.wrapDegrees(this.aimYaw - this.currentYaw);
            float step = Mth.clamp(delta, -8.0F, 8.0F);
            this.currentYaw = Mth.wrapDegrees(this.currentYaw + step);
            player.setYRot(this.currentYaw);
            player.setYHeadRot(this.currentYaw);
            player.setXRot(0.0F);
            // 玩家朝向由客户端权威，下发布置包才能真正把镜头转过去。
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), this.currentYaw, 0.0F);
        }

        private void gatherMobs(ServerLevel level, ServerPlayer player) {
            gathered.clear();
            AABB area = player.getBoundingBox().inflate(50.0D);
            List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player));
            mobs.sort((a, b) -> Double.compare(a.distanceToSqr(gatherPoint), b.distanceToSqr(gatherPoint)));
            int count = Math.min(mobs.size(), MAX_GATHERED);
            int index = 0;
            for (LivingEntity mob : mobs) {
                if (index >= count) {
                    break;
                }
                double angle = index * (Math.PI * 2.0D / Math.max(1, count));
                double radius = 1.0D + (index % 4) * 0.8D;
                Vec3 target = gatherPoint.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
                mob.teleportTo(target.x, target.y, target.z);
                mob.setDeltaMovement(Vec3.ZERO);
                freeze(mob);
                pinnedPositions.put(mob.getUUID(), target);
                gathered.add(mob.getUUID());
                level.sendParticles(WOMParticles.TELEPORT.get(),
                        mob.getX(), mob.getY() + 0.5D, mob.getZ(), 12, 0.4D, 0.6D, 0.4D, 0.05D);
                index++;
            }
        }

        private void freezeNearbyMobs(ServerLevel level, ServerPlayer player) {
            if (tick > 160) {
                return;
            }
            AABB area = player.getBoundingBox().inflate(50.0D);
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player))) {
                freeze(mob);
                pinnedPositions.putIfAbsent(mob.getUUID(), mob.position());
            }
        }

        private void freeze(LivingEntity entity) {
            // 只有 Mob 有 AI 开关；非 Mob 生物只做速度清零。
            if (!(entity instanceof Mob mob)) {
                entity.setDeltaMovement(Vec3.ZERO);
                return;
            }
            frozenNoAi.putIfAbsent(mob.getUUID(), mob.isNoAi());
            mob.setNoAi(true);
            mob.setDeltaMovement(Vec3.ZERO);
        }

        private void pinFrozenMobs(ServerLevel level) {
            for (Map.Entry<UUID, Vec3> entry : pinnedPositions.entrySet()) {
                Entity entity = level.getEntity(entry.getKey());
                if (!(entity instanceof LivingEntity mob) || !mob.isAlive()) {
                    continue;
                }
                Vec3 target = entry.getValue();
                mob.setDeltaMovement(Vec3.ZERO);
                if (mob.distanceToSqr(target) > 0.04D) {
                    mob.teleportTo(target.x, target.y, target.z);
                }
            }
        }

        private void releaseMobs(ServerLevel level) {
            // 需求 4：仪式结束后恢复生物原本的 AI。
            for (Map.Entry<UUID, Boolean> entry : frozenNoAi.entrySet()) {
                Entity entity = level.getEntity(entry.getKey());
                if (entity instanceof Mob mob) {
                    mob.setNoAi(entry.getValue());
                }
            }
            frozenNoAi.clear();
            pinnedPositions.clear();
        }

        private void beginAssault(ServerLevel level, ServerPlayer player) {
            LivingEntity target = findTarget(level);
            float yaw = player.getYRot();
            Vec3 destination;
            if (target != null) {
                anchor = target.position();
                Vec3 look = target.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                if (flat.lengthSqr() < 1.0E-4D) {
                    flat = new Vec3(0.0D, 0.0D, 1.0D);
                }
                flat = flat.normalize().scale(2.0D);
                destination = anchor.add(flat.x, 0.0D, flat.z);
                yaw = yawToward(destination, anchor);
            } else {
                destination = gatherPoint;
            }
            // 用 connection.teleport 让客户端真正移动到目标位置，避免服务端传送后客户端回弹。
            player.connection.teleport(destination.x, destination.y, destination.z, yaw, 0.0F);
            player.setDeltaMovement(Vec3.ZERO);
            level.sendParticles(WOMParticles.BLINK.get(),
                    player.getX(), player.getY() + 1.0D, player.getZ(), 24, 0.5D, 1.0D, 0.5D, 0.1D);
        }

        private void swing(ServerLevel level, ServerPlayer player) {
            // 需求 3：挥舞动作改播 Epic Fight 原生长剑三段普攻动画，
            // 每 15 tick 轮换一段并同步给客户端，肉眼可见连续挥砍；原版挥臂作为兜底。
            if ((tick - 80) % 15 == 0) {
                AssetAccessor<? extends StaticAnimation> animation = switch (((tick - 80) / 15) % 3) {
                    case 0 -> Animations.LONGSWORD_AUTO1;
                    case 1 -> Animations.LONGSWORD_AUTO2;
                    default -> Animations.LONGSWORD_AUTO3;
                };
                playAnimation(player, animation);
            }
            if ((tick - 80) % 10 == 0) {
                player.swing(InteractionHand.MAIN_HAND, true);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.SICKLE_SWING.get(), SoundSource.PLAYERS, 1.2F, 1.0F);
                for (int i = 0; i < 10; i++) {
                    double angle = i * (Math.PI * 2.0D / 10.0D);
                    double x = player.getX() + Math.cos(angle) * 2.0D;
                    double z = player.getZ() + Math.sin(angle) * 2.0D;
                    level.sendParticles(WOMParticles.SOLAR_CUT.get(),
                            x, player.getY() + 1.0D, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (tick % 10 == 0) {
                AABB area = player.getBoundingBox().inflate(6.0D);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                        e -> e != player && e.isAlive() && !(e instanceof Player))) {
                    // Autoforge-note: 用无源魔法伤害，避免再次命中 SickleCombatEvents 的普通攻击改写逻辑。
                    victim.hurt(level.damageSources().magic(), 4.0F);
                }
            }
        }

        private void retreat(ServerLevel level, ServerPlayer player) {
            // 需求 4：回到技能触发地点，并把玩家视角调整为面向被处刑的生物（anchor）。
            double dx = anchor.x - origin.x;
            double dy = (anchor.y + 0.9D) - (origin.y + player.getEyeHeight());
            double dz = anchor.z - origin.z;
            float yaw = yawToward(origin, anchor);
            float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0D / Math.PI)));
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            player.setXRot(pitch);
            // 需求 6：回到技能触发地点。用 connection.teleport 保证客户端与服务端同步落点与视角。
            player.connection.teleport(origin.x, origin.y, origin.z, yaw, pitch);
            player.setDeltaMovement(Vec3.ZERO);
            if (player.getItemInHand(hand).is(ModItems.ARROGANT_SICKLE.get())) {
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
            scytheTaken = true;
            spawnFloatingScythe(level);
        }

        private void spawnFloatingScythe(ServerLevel level) {
            // 需求 6：在生物坐标上方 5 格生成带纹理的镰刀实体模型。
            Vec3 pos = anchor.add(0.0D, 5.0D, 0.0D);
            ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z,
                    new ItemStack(ModItems.ARROGANT_SICKLE.get()));
            item.setNoGravity(true);
            item.setDeltaMovement(Vec3.ZERO);
            item.setPickUpDelay(32767);
            // 需求 2：物品被丢出/悬浮时不再显示发光轮廓。
            level.addFreshEntity(item);
            floatingScythe = item;
        }

        private void startSpikes(ServerLevel level, ServerPlayer player) {
            // 需求 6：刺阶段开启世界染色后处理（浅色方块变红、深色变黑、天空变红）。
            ModNetwork.sendOverlay(player, true);
            level.playSound(null, anchor.x, anchor.y + 5.0D, anchor.z,
                    ModSounds.JUDGEMENT_CAST.get(), SoundSource.PLAYERS, 2.0F, 0.5F);
        }

        private void spikes(ServerLevel level, ServerPlayer player) {
            // 需求 5：黑红色尖刺从地面升起，而不是天降光束。
            // BLACK_RAY 的客户端 Provider 把速度参数当作“射线终点绝对坐标”，
            // 因此必须用 count=0 + 终点绝对坐标发送。
            int elapsed = tick - 180;
            double baseY = anchor.y - 0.4D;

            // 中心主刺，随时间逐渐升高（本轮需求：光束再高一点，基础 4 格、最高约 12 格）。
            double mainHeight = 4.0D + Math.min(8.0D, elapsed * 0.35D);
            spike(level, anchor.x, baseY, anchor.z, 0.0D, mainHeight);

            // 周围一圈从地里冒出的尖刺，每个尖刺由黑刺 + 红色能量组成。
            int ring = 10;
            for (int i = 0; i < ring; i++) {
                double angle = i * (Math.PI * 2.0D / ring) + elapsed * 0.05D;
                double radius = 1.6D + (i % 3) * 0.9D;
                double x = anchor.x + Math.cos(angle) * radius;
                double z = anchor.z + Math.sin(angle) * radius;
                double height = 3.0D + ((elapsed + i * 7) % 20) * 0.35D;
                spike(level, x, baseY, z, Math.cos(angle) * 0.6D, height);
            }

            // 地面红黑冲击环，强调尖刺破地而出。
            level.sendParticles(WOMParticles.SOLAR_OBSCURIDAD_CUT.get(),
                    anchor.x, anchor.y + 0.2D, anchor.z, 14, 1.8D, 0.1D, 1.8D, 0.01D);
        }

        private void spike(ServerLevel level, double x, double baseY, double z,
                           double horizontalBend, double height) {
            // 需求 5：从地面升起的黑色尖刺。
            // BLACK_RAY 固定向终点方向 raycast 50 格，只有撞到方块才会截断；
            // 因此从刺尖朝地面下方发射，让射线在基座处被地面截断，得到可控高度的尖刺。
            double tipX = x + horizontalBend;
            double tipY = baseY + height;
            double tipZ = z + horizontalBend;
            for (ServerPlayer receiver : level.players()) {
                level.sendParticles(receiver, WOMParticles.BLACK_RAY.get(), true,
                        tipX, tipY, tipZ, 0, x, baseY - 1.0D, z, 1.0D);
            }
            // 需求 5：顶端收束成尖——在主刺尖端叠加一个竖直尖刺粒子，并在尖端附近补几道更短的黑刺，
            // 让光束顶部不再是被截断的平口，而是逐级收窄的尖锥。
            level.sendParticles(WOMParticles.SOLAR_OBSCURIDAD_HIT_VERTICAL.get(),
                    tipX, tipY, tipZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            for (int k = 1; k <= 3; k++) {
                double taper = k * 0.35D;
                double spread = k * 0.12D;
                double sideTipY = baseY + height - taper;
                if (sideTipY <= baseY) {
                    continue;
                }
                for (ServerPlayer receiver : level.players()) {
                    level.sendParticles(receiver, WOMParticles.BLACK_RAY.get(), true,
                            tipX + spread, sideTipY, tipZ - spread, 0,
                            x + spread, baseY - 1.0D, z - spread, 1.0D);
                }
            }
            // 红色能量沿尖刺铺开，形成黑红双色。
            for (double step = 0.0D; step <= height; step += 1.0D) {
                double ratio = step / height;
                level.sendParticles(WOMParticles.SOLAR_OBSCURIDAD_CUT.get(),
                        x + (tipX - x) * ratio, baseY + step, z + (tipZ - z) * ratio,
                        1, 0.12D, 0.12D, 0.12D, 0.0D);
            }
        }

        private void spikeImpact(ServerLevel level, ServerPlayer player) {
            // 需求 3：大招伤害为 700 点，但同样改为「改血」——直接把血量设为 0。
            for (UUID id : gathered) {
                Entity entity = level.getEntity(id);
                if (entity instanceof LivingEntity victim && victim.isAlive()) {
                    HealthZero.execute(victim, level.damageSources().magic());
                }
            }
            level.playSound(null, anchor.x, anchor.y, anchor.z,
                    ModSounds.JUDGEMENT_HIT.get(), SoundSource.PLAYERS, 2.0F, 0.6F);
            // 收尾的黑色爆发粒子。
            level.sendParticles(WOMParticles.BLACK_RAY.get(),
                    anchor.x, anchor.y, anchor.z, 8, 1.5D, 0.5D, 1.5D, 0.05D);
        }

        private void endSpikes(ServerPlayer player) {
            ModNetwork.sendOverlay(player, false);
            if (floatingScythe != null) {
                if (floatingScythe.isAlive()) {
                    floatingScythe.discard();
                }
                floatingScythe = null;
            }
            if (scytheTaken && !scythe.isEmpty()) {
                if (!player.getInventory().add(scythe.copy())) {
                    player.drop(scythe.copy(), false);
                }
                scytheTaken = false;
            }
        }

        private void finish(ServerLevel level, ServerPlayer player) {
            // 需求 7：仪式结束时再确认一次回到触发地点。
            player.connection.teleport(origin.x, origin.y, origin.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            // 需求 3：仪式结束才解除无敌。
            player.setInvulnerable(false);
            releaseMobs(level);
            clearStamina(player);
            unlockMovement(player);
            restoreMode(player);
        }

        private void restoreMode(ServerPlayer player) {
            if (this.wasEpicFight) {
                return;
            }
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null && patch.isEpicFightMode()) {
                patch.toVanillaMode(false);
                EpicFightNetworkManager.sendToAllPlayerTrackingThisEntityWithSelf(
                        SPModifyPlayerData.setPlayerMode(player.getId(), patch.getPlayerMode()), player);
            }
        }

        private LivingEntity findTarget(ServerLevel level) {
            AABB area = new AABB(gatherPoint.x - 12.0D, gatherPoint.y - 6.0D, gatherPoint.z - 12.0D,
                    gatherPoint.x + 12.0D, gatherPoint.y + 6.0D, gatherPoint.z + 12.0D);
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !(e instanceof Player))) {
                double dist = candidate.position().distanceToSqr(gatherPoint);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = candidate;
                }
            }
            return best;
        }

        private boolean abort(ServerPlayer player) {
            if (player != null) {
                ModNetwork.sendOverlay(player, false);
                ModNetwork.sendCamera(player, 0, 0.0D, 0.0D, 0.0D);
                // 需求 3 / 7：无论因何中断都解除无敌并回到技能发动地点。
                player.setInvulnerable(false);
                if (player.isAlive()) {
                    player.connection.teleport(origin.x, origin.y, origin.z, player.getYRot(), player.getXRot());
                    player.setDeltaMovement(Vec3.ZERO);
                }
                releaseMobs(player.serverLevel());
            }
            if (floatingScythe != null) {
                if (floatingScythe.isAlive()) {
                    floatingScythe.discard();
                }
                floatingScythe = null;
            }
            if (scytheTaken) {
                scytheTaken = false;
                if (player != null && player.isAlive()) {
                    if (!player.getInventory().add(scythe.copy())) {
                        player.drop(scythe.copy(), false);
                    }
                } else if (player != null) {
                    player.drop(scythe.copy(), false);
                }
            }
            if (player != null) {
                unlockMovement(player);
                restoreMode(player);
            }
            return true;
        }
    }
}

package cn.autoforged.skyjudgement_1794306523.ability;

import cn.autoforged.skyjudgement_1794306523.entity.LazynessSpearEntity;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.registry.ModSounds;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 懒惰之枪的特殊技与大招「超限」的服务端调度器。
 *
 * <p>按键由客户端 {@code ClientSpearController} 采集后通过 {@link ModNetwork.SpearActionPacket}
 * 发到服务端，服务端只以这里的状态机为准，客户端同步到的状态仅用于输入门控与瞄准 HUD。</p>
 *
 * <p>状态机：</p>
 * <ul>
 *     <li>FOLLOW：长枪悬浮在玩家背后（正常状态），可短按左键投掷，或右键蓄力大招；</li>
 *     <li>FLY_OUT / FLY_RETURN：以三叉戟速度（2.5 格/tick）沿视角向量飞出并返回，途中命中生物造成 5 点伤害并锁定它反复攻击；</li>
 *     <li>AIM：右键进入瞄准（要求体力全满，飞行模式没有格挡）；</li>
 *     <li>CHARGE：松开右键后模型放大到 3 倍、闪烁黄光蓄力 1 秒；</li>
 *     <li>ULT_OUT：沿瞄准方向飞出并破坏沿途方块，最多 5 秒，途中生物被「改血」处决；</li>
 *     <li>ULT_RETURN：返回，途中生物同样被「改血」处决，回到背后重新进入 FOLLOW。</li>
 * </ul>
 */
public final class LazynessSpearManager {
    public static final int ACTION_TOGGLE = 0;
    public static final int ACTION_FIRE = 1;
    public static final int ACTION_AIM_START = 2;
    public static final int ACTION_AIM_FIRE = 3;

    public static final int STATE_OFF = 0;
    public static final int STATE_FLIGHT = 1;
    public static final int STATE_AIM = 2;

    private static final double FLIGHT_SPEED = 2.5D;
    private static final double ULT_SPEED = 2.5D;
    private static final double ULT_MAX_DISTANCE = 256.0D;
    // 需求 12：超限去程最多飞行 5 秒（100 tick）。
    private static final int ULT_MAX_TICKS = 100;
    private static final int ULT_CHARGE_TICKS = 20;
    private static final float SPECIAL_DAMAGE = 5.0F;
    private static final double SPECIAL_RADIUS = 2.0D;
    private static final double ULT_RADIUS = 3.0D;
    // 需求 7：左键飞出使用视角向量，沿视线飞出一段固定距离（不依赖是否命中方块）。
    private static final double FIRE_DISTANCE = 48.0D;

    private static final int MODE_FOLLOW = 0;
    private static final int MODE_FLY_OUT = 1;
    private static final int MODE_FLY_RETURN = 2;
    private static final int MODE_AIM = 3;
    private static final int MODE_CHARGE = 4;
    private static final int MODE_ULT_OUT = 5;
    private static final int MODE_ULT_RETURN = 6;

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    private LazynessSpearManager() {
    }

    public static boolean isActive(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static void handleAction(ServerPlayer player, int action) {
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            if (action == ACTION_TOGGLE) {
                if (player.getMainHandItem().is(ModItems.LAZYNESS_SPEAR.get())) {
                    start(player, InteractionHand.MAIN_HAND);
                } else if (player.getOffhandItem().is(ModItems.LAZYNESS_SPEAR.get())) {
                    start(player, InteractionHand.OFF_HAND);
                }
            }
            return;
        }
        switch (action) {
            case ACTION_TOGGLE -> stop(player, active);
            case ACTION_FIRE -> fire(player, active);
            case ACTION_AIM_START -> beginAim(player, active);
            case ACTION_AIM_FIRE -> releaseAim(player, active);
            default -> {
            }
        }
    }

    private static void start(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.LAZYNESS_SPEAR.get()) || isActive(player)) {
            return;
        }
        ItemStack spear = stack.copy();
        spear.setCount(1);
        player.setItemInHand(hand, ItemStack.EMPTY);

        Active active = new Active(player.getUUID(), spear, hand);
        ACTIVE.put(player.getUUID(), active);
        active.spawnVisual(player);
        // 需求 6：长枪进入飞行/悬浮模式后，玩家也可以飞行。
        active.enableFlight(player);
        ModNetwork.sendSpearState(player, STATE_FLIGHT);
        playSound(player, active.visual.position());
    }

    private static void stop(ServerPlayer player, Active active) {
        active.discardVisual();
        active.returnSpear(player);
        active.restoreFlight(player);
        ACTIVE.remove(player.getUUID());
        ModNetwork.sendSpearState(player, STATE_OFF);
    }

    private static void fire(ServerPlayer player, Active active) {
        // 需求 8：被锁定时再次左键取消锁定，长枪回到背后继续悬浮。
        if (active.lockedTarget != null) {
            active.lockedTarget = null;
            if (active.mode != MODE_FOLLOW) {
                active.target = behindPoint(player);
                active.mode = MODE_FLY_RETURN;
            }
            return;
        }
        if (active.mode != MODE_FOLLOW) {
            return;
        }
        // 需求 7：沿玩家视角向量飞出固定距离，不要求视线一定命中方块。
        active.target = player.getEyePosition().add(player.getLookAngle().scale(FIRE_DISTANCE));
        active.flightHits.clear();
        active.mode = MODE_FLY_OUT;
        ServerLevel level = player.serverLevel();
        level.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.0F),
                active.visual.getX(), active.visual.getY(), active.visual.getZ(), 16, 0.3D, 0.3D, 0.3D, 0.15D);
        playSound(player, active.visual.position());
    }

    private static void beginAim(ServerPlayer player, Active active) {
        if (active.mode != MODE_FOLLOW || !hasFullStamina(player)) {
            return;
        }
        active.mode = MODE_AIM;
        ModNetwork.sendSpearState(player, STATE_AIM);
    }

    private static void releaseAim(ServerPlayer player, Active active) {
        if (active.mode != MODE_AIM) {
            return;
        }
        if (!hasFullStamina(player)) {
            active.mode = MODE_FOLLOW;
            ModNetwork.sendSpearState(player, STATE_FLIGHT);
            return;
        }
        Vec3 aim = aimedPoint(player);
        Vec3 direction = aim.subtract(active.visual.position());
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = player.getLookAngle();
        }
        active.ultDirection = direction.normalize();
        active.ultHitOut.clear();
        active.ultHitReturn.clear();
        active.timer = 0;
        active.ultTraveled = 0.0D;
        active.mode = MODE_CHARGE;
        // 需求 11：超限蓄力时模型放大到原来的 3 倍。
        active.visual.setRenderScale(LazynessSpearEntity.ULT_RENDER_SCALE);
        active.visual.setRenderDirection(0.0F, 90.0F);
        active.visual.setGlowingTag(true);
        ModNetwork.sendSpearState(player, STATE_FLIGHT);
        playSound(player, active.visual.position());
    }

    private static boolean hasFullStamina(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            // 未进入史诗战斗模式时没有体力概念，按满体力处理。
            return true;
        }
        return patch.getStamina() >= patch.getMaxStamina() - 0.01F;
    }

    private static Vec3 aimedPoint(ServerPlayer player) {
        HitResult hit = player.pick(64.0D, 1.0F, false);
        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        return player.getEyePosition().add(player.getLookAngle().scale(48.0D));
    }

    private static Vec3 behindPoint(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            flat = new Vec3(0.0D, 0.0D, 1.0D);
        }
        flat = flat.normalize();
        // 需求 13：跟随更贴近玩家一些。
        return player.position().subtract(flat.scale(0.8D)).add(0.0D, 1.2D, 0.0D);
    }

    private static void playSound(ServerPlayer player, Vec3 pos) {
        player.serverLevel().playSound(null, pos.x, pos.y, pos.z,
                ModSounds.SICKLE_STRONG.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        List<UUID> finished = new ArrayList<>();
        Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Active> entry = it.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || player.isRemoved()) {
                entry.getValue().abort(player);
                finished.add(entry.getKey());
                continue;
            }
            if (entry.getValue().tick(player)) {
                finished.add(entry.getKey());
            }
        }
        for (UUID id : finished) {
            ACTIVE.remove(id);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Active active = ACTIVE.remove(player.getUUID());
            if (active != null) {
                active.discardVisual();
                active.returnSpear(player);
                active.restoreFlight(player);
            }
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Active active = ACTIVE.remove(player.getUUID());
            if (active != null) {
                active.discardVisual();
                active.returnSpear(player);
                active.restoreFlight(player);
                ModNetwork.sendSpearState(player, STATE_OFF);
            }
        }
    }

    private static void playDust(ServerLevel level, Vec3 pos, float red, float green, float blue) {
        level.sendParticles(new DustParticleOptions(new Vector3f(red, green, blue), 1.0F),
                pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static final class Active {
        private final UUID playerId;
        private final ItemStack spear;
        private final InteractionHand hand;
        private final Set<UUID> flightHits = new HashSet<>();
        private final Set<UUID> ultHitOut = new HashSet<>();
        private final Set<UUID> ultHitReturn = new HashSet<>();
        private int mode = MODE_FOLLOW;
        private int timer;
        private double ultTraveled;
        private Vec3 target = Vec3.ZERO;
        private Vec3 ultDirection = new Vec3(0.0D, -1.0D, 0.0D);
        private LazynessSpearEntity visual;
        /** 需求 8：飞出击中后锁定的生物 UUID。 */
        private UUID lockedTarget;
        private boolean originalMayFly;
        private boolean originalFlying;

        /** 需求 6：进入飞行模式时临时允许玩家飞行。 */
        private void enableFlight(ServerPlayer player) {
            Abilities abilities = player.getAbilities();
            originalMayFly = abilities.mayfly;
            originalFlying = abilities.flying;
            abilities.mayfly = true;
            player.onUpdateAbilities();
        }

        /** 退出飞行模式时恢复玩家原有的飞行权限。 */
        private void restoreFlight(ServerPlayer player) {
            if (player == null) {
                return;
            }
            Abilities abilities = player.getAbilities();
            abilities.mayfly = originalMayFly;
            if (!originalMayFly) {
                abilities.flying = originalFlying && originalMayFly;
            }
            player.onUpdateAbilities();
        }

        private Active(UUID playerId, ItemStack spear, InteractionHand hand) {
            this.playerId = playerId;
            this.spear = spear;
            this.hand = hand;
        }

        private void spawnVisual(ServerPlayer player) {
            Vec3 pos = behindPoint(player);
            visual = new LazynessSpearEntity(player.serverLevel(), pos.x, pos.y, pos.z, spear);
            // 需求 5：飞行/悬浮模型大小与手持一致。
            visual.setRenderScale(mode == MODE_CHARGE || mode == MODE_ULT_OUT || mode == MODE_ULT_RETURN
                    ? LazynessSpearEntity.ULT_RENDER_SCALE : LazynessSpearEntity.BASE_RENDER_SCALE);
            player.serverLevel().addFreshEntity(visual);
        }

        private void ensureVisual(ServerPlayer player) {
            if (visual == null || !visual.isAlive()) {
                spawnVisual(player);
            }
        }

        private void discardVisual() {
            if (visual != null) {
                if (visual.isAlive()) {
                    visual.discard();
                }
                visual = null;
            }
        }

        private void returnSpear(ServerPlayer player) {
            if (player == null || spear.isEmpty()) {
                return;
            }
            if (player.getItemInHand(hand).isEmpty()) {
                player.setItemInHand(hand, spear.copy());
            } else if (!player.getInventory().add(spear.copy())) {
                player.drop(spear.copy(), false);
            }
        }

        private void abort(ServerPlayer player) {
            discardVisual();
            if (player != null) {
                restoreFlight(player);
                if (player.isAlive()) {
                    returnSpear(player);
                    ModNetwork.sendSpearState(player, STATE_OFF);
                } else {
                    player.drop(spear.copy(), false);
                }
            }
        }

        private boolean tick(ServerPlayer player) {
            ensureVisual(player);
            if (visual == null) {
                return true;
            }
            ServerLevel level = player.serverLevel();
            switch (mode) {
                case MODE_FOLLOW -> {
                    updateBehind(player);
                    orbitParticles(level, player);
                }
                case MODE_AIM -> {
                    updateBehind(player);
                    aimParticles(level, player);
                }
                case MODE_FLY_OUT -> tickFlyOut(level, player);
                case MODE_FLY_RETURN -> tickFlyReturn(level, player);
                case MODE_CHARGE -> tickCharge(level, player);
                case MODE_ULT_OUT -> tickUltimateOut(level, player);
                case MODE_ULT_RETURN -> tickUltimateReturn(level, player);
                default -> {
                }
            }
            if (visual != null) {
                visual.setDeltaMovement(Vec3.ZERO);
            }
            return false;
        }

        private void updateBehind(ServerPlayer player) {
            Vec3 pos = behindPoint(player);
            visual.setPos(pos.x, pos.y, pos.z);
            // 需求 9：悬浮/飞行模式（未飞出）时枪头朝上。
            visual.setRenderDirection(0.0F, 90.0F);
        }

        private void tickFlyOut(ServerLevel level, ServerPlayer player) {
            // 需求 8：被锁定时持续追踪锁定目标的位置。
            if (lockedTarget != null) {
                Entity locked = level.getEntity(lockedTarget);
                if (locked instanceof LivingEntity living && living.isAlive()) {
                    target = living.position().add(0.0D, living.getBbHeight() * 0.5D, 0.0D);
                } else {
                    lockedTarget = null;
                }
            }
            Vec3 current = visual.position();
            Vec3 delta = target.subtract(current);
            double distance = delta.length();
            if (distance <= FLIGHT_SPEED) {
                visual.setPos(target.x, target.y, target.z);
                LivingEntity hit = damageNear(level, player, target, SPECIAL_RADIUS, SPECIAL_DAMAGE, flightHits);
                lockOn(hit);
                target = behindPoint(player);
                mode = MODE_FLY_RETURN;
            } else {
                Vec3 direction = delta.normalize();
                Vec3 next = current.add(direction.scale(FLIGHT_SPEED));
                visual.setPos(next.x, next.y, next.z);
                // 需求 10：飞出时枪头朝着飞行目标。
                visual.setRenderDirection(direction);
                lockOn(damageNear(level, player, next, SPECIAL_RADIUS, SPECIAL_DAMAGE, flightHits));
            }
        }

        private void tickFlyReturn(ServerLevel level, ServerPlayer player) {
            Vec3 behind = behindPoint(player);
            Vec3 current = visual.position();
            Vec3 delta = behind.subtract(current);
            double distance = delta.length();
            if (distance <= FLIGHT_SPEED) {
                visual.setPos(behind.x, behind.y, behind.z);
                damageNear(level, player, behind, SPECIAL_RADIUS, SPECIAL_DAMAGE, flightHits);
                // 需求 8：飞回来后若仍锁定着生物，继续飞过去攻击；再次左键才会取消锁定。
                if (lockedTarget != null && level.getEntity(lockedTarget) instanceof LivingEntity living
                        && living.isAlive()) {
                    flightHits.clear();
                    target = living.position().add(0.0D, living.getBbHeight() * 0.5D, 0.0D);
                    mode = MODE_FLY_OUT;
                } else {
                    lockedTarget = null;
                    mode = MODE_FOLLOW;
                }
            } else {
                Vec3 direction = delta.normalize();
                Vec3 next = current.add(direction.scale(FLIGHT_SPEED));
                visual.setPos(next.x, next.y, next.z);
                visual.setRenderDirection(direction);
                damageNear(level, player, next, SPECIAL_RADIUS, SPECIAL_DAMAGE, flightHits);
            }
        }

        /** 需求 8：飞行途中首次命中生物时锁定它。 */
        private void lockOn(LivingEntity hit) {
            if (hit != null && lockedTarget == null) {
                lockedTarget = hit.getUUID();
            }
        }

        private void tickCharge(ServerLevel level, ServerPlayer player) {
            updateBehind(player);
            // 蓄力时枪头依旧朝上。
            visual.setRenderDirection(0.0F, 90.0F);
            timer++;
            // 闪烁黄光：每 4 tick 切换一次发光轮廓，并在四周持续喷黄色/黑色粒子。
            visual.setGlowingTag((timer / 4) % 2 == 0);
            Vec3 center = visual.position();
            for (int i = 0; i < 6; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = 1.2D + level.random.nextDouble() * 0.8D;
                Vec3 point = center.add(Math.cos(angle) * radius, (level.random.nextDouble() - 0.5D) * 1.5D,
                        Math.sin(angle) * radius);
                playDust(level, point, 1.0F, 0.85F, 0.1F);
                playDust(level, point, 0.05F, 0.05F, 0.05F);
            }
            if (timer >= ULT_CHARGE_TICKS) {
                mode = MODE_ULT_OUT;
                timer = 0;
                ultTraveled = 0.0D;
                visual.setGlowingTag(true);
                playSound(player, visual.position());
            }
        }

        private void tickUltimateOut(ServerLevel level, ServerPlayer player) {
            Vec3 from = visual.position();
            Vec3 next = from.add(ultDirection.scale(ULT_SPEED));
            // 需求 10：超限飞出时枪头朝向前进方向。
            visual.setRenderDirection(ultDirection);
            breakAlong(level, player, from, next);
            // 需求 14：超限伤害同样为「改血」。
            killAlong(level, from, next, ULT_RADIUS, ultHitOut);
            visual.setPos(next.x, next.y, next.z);
            ultTraveled += ULT_SPEED;
            timer++;
            // 需求 12：去程最多飞行 5 秒，或到达基岩层/最大距离后返回。
            if (next.y <= level.getMinBuildHeight() + 1.0D
                    || ultTraveled >= ULT_MAX_DISTANCE || timer >= ULT_MAX_TICKS) {
                mode = MODE_ULT_RETURN;
            }
        }

        private void tickUltimateReturn(ServerLevel level, ServerPlayer player) {
            Vec3 behind = behindPoint(player);
            Vec3 current = visual.position();
            Vec3 delta = behind.subtract(current);
            double distance = delta.length();
            if (distance <= ULT_SPEED) {
                visual.setPos(behind.x, behind.y, behind.z);
                killNear(level, behind, ULT_RADIUS, ultHitReturn);
                finishUltimate();
            } else {
                Vec3 direction = delta.normalize();
                Vec3 next = current.add(direction.scale(ULT_SPEED));
                visual.setPos(next.x, next.y, next.z);
                visual.setRenderDirection(direction);
                killNear(level, next, ULT_RADIUS, ultHitReturn);
            }
        }

        private void finishUltimate() {
            mode = MODE_FOLLOW;
            // 需求 11：飞回来后恢复为手持大小。
            visual.setRenderScale(LazynessSpearEntity.BASE_RENDER_SCALE);
            visual.setRenderDirection(0.0F, 90.0F);
            visual.setGlowingTag(false);
            ultHitOut.clear();
            ultHitReturn.clear();
        }

        private void orbitParticles(ServerLevel level, ServerPlayer player) {
            if (player.tickCount % 2 != 0) {
                return;
            }
            int step = player.tickCount / 2;
            Vec3 center = visual.position();
            for (int i = 0; i < 3; i++) {
                double angle = step * 0.3D + i * (Math.PI * 2.0D / 3.0D);
                Vec3 point = center.add(Math.cos(angle) * 0.8D,
                        Math.sin(angle * 1.7D) * 0.4D + 0.2D, Math.sin(angle) * 0.8D);
                // AUTOFORGE-FALLBACK: 前置 wom 未提供黑/黄色环绕粒子,此处退回原版着色粉尘实现
                playDust(level, point, 1.0F, 0.85F, 0.1F);
                playDust(level, point, 0.05F, 0.05F, 0.05F);
            }
        }

        private void aimParticles(ServerLevel level, ServerPlayer player) {
            if (player.tickCount % 2 != 0) {
                return;
            }
            Vec3 center = visual.position();
            for (int i = 0; i < 8; i++) {
                double angle = player.tickCount * 0.1D + i * (Math.PI * 2.0D / 8.0D);
                Vec3 point = center.add(Math.cos(angle) * 1.2D, 0.0D, Math.sin(angle) * 1.2D);
                playDust(level, point, 1.0F, 0.85F, 0.1F);
            }
        }
    }

    /**
     * 对范围内尚未命中的生物造成普通伤害，返回本次新命中的第一个生物（用于锁定）。
     */
    private static LivingEntity damageNear(ServerLevel level, ServerPlayer player, Vec3 center, double radius,
                                           float amount, Set<UUID> hit) {
        LivingEntity first = null;
        for (LivingEntity victim : victimsNear(level, player, center, radius)) {
            if (hit.add(victim.getUUID())) {
                victim.hurt(level.damageSources().playerAttack(player), amount);
                if (first == null) {
                    first = victim;
                }
            }
        }
        return first;
    }

    /** 需求 14：直接把这些生物的血压到 0。 */
    private static void killNear(ServerLevel level, Vec3 center, double radius, Set<UUID> hit) {
        for (LivingEntity victim : victimsNear(level, null, center, radius)) {
            if (hit.add(victim.getUUID())) {
                HealthZero.execute(victim, level.damageSources().magic());
            }
        }
    }

    private static void killAlong(ServerLevel level, Vec3 from, Vec3 to, double radius, Set<UUID> hit) {
        double distance = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(distance / 0.8D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(to, (double) i / (double) steps);
            killNear(level, point, radius, hit);
        }
    }

    private static List<LivingEntity> victimsNear(ServerLevel level, ServerPlayer player, Vec3 center, double radius) {
        AABB area = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        return level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player));
    }

    private static void breakAlong(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        double distance = from.distanceTo(to);
        int steps = Math.max(1, (int) Math.ceil(distance / 0.8D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(to, (double) i / (double) steps);
            breakAround(level, player, point);
        }
    }

    private static void breakAround(ServerLevel level, ServerPlayer player, Vec3 point) {
        BlockPos center = BlockPos.containing(point.x, point.y, point.z);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            // 跳过基岩等不可破坏方块；碰到基岩层后由 tick 判断返回。
            if (state.getDestroySpeed(level, pos) < 0.0F) {
                continue;
            }
            level.destroyBlock(pos, false, player);
        }
    }
}

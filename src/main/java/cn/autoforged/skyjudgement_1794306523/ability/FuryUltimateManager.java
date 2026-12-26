package cn.autoforged.skyjudgement_1794306523.ability;

import cn.autoforged.skyjudgement_1794306523.item.FuryBrokenSwordItem;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPModifyPlayerData;
import reascer.wom.particle.WOMParticles;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 暴怒断剑大招「愤怒之焰」的服务端调度器。
 *
 * 时间轴（tick）：
 * <ul>
 *     <li>0：清空体力与杀敌数、玩家无敌；把 100 格内生物聚集到玩家前方 10 格并冻结；
 *     断剑从手中抛出，飞向目标生物所在方块；</li>
 *     <li>10：断剑插入目标坐标所在的方块；</li>
 *     <li>50（插入后 2 秒）：以目标为中心环绕一圈火焰粒子；</li>
 *     <li>70（火焰环后 1 秒）：火焰炸开，对聚集生物「改血」处决（血量直接置 0，对应 670 点大招），并在目标处生成威力 10 的 TNT 爆炸；
 *     同时向玩家发送 0.5 秒闪黑；</li>
 *     <li>80：解除无敌、恢复生物 AI、断剑回到背包，技能结束。</li>
 * </ul>
 * 已实现、未实机验证。
 */
public final class FuryUltimateManager {
    public static final int ULTIMATE_KILLS = 10;

    private static final Map<UUID, Ultimate> ACTIVE = new HashMap<>();

    private FuryUltimateManager() {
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

        // 目标锚点 = 玩家前方 10 格的聚集点，生物会被聚到这里，断剑也插在这里。
        Vec3 anchor = gatherPoint;

        ServerPlayerPatch modePatch = EpicFightCapabilities.getServerPlayerPatch(player);
        boolean wasEpicFight = modePatch != null && modePatch.isEpicFightMode();
        if (modePatch != null && !wasEpicFight) {
            modePatch.toEpicFightMode(false);
            EpicFightNetworkManager.sendToAllPlayerTrackingThisEntityWithSelf(
                    SPModifyPlayerData.setPlayerMode(player.getId(), modePatch.getPlayerMode()), player);
        }

        Ultimate ultimate = new Ultimate(origin, gatherPoint, anchor, stack.copy(), hand, wasEpicFight);
        ACTIVE.put(player.getUUID(), ultimate);

        player.setInvulnerable(true);
        clearStamina(player);
        FuryBrokenSwordItem.resetKills(player);
        ModNetwork.sendFuryHud(player, 0, false);

        // 断剑离手并抛出。
        if (player.getItemInHand(hand).is(ModItems.FURY_BROKEN_SWORD.get())) {
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        ultimate.throwSword(player);

        gatherAndFreeze(player, gatherPoint, ultimate);
        playThrowAnimation(player);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static void gatherAndFreeze(ServerPlayer player, Vec3 gatherPoint, Ultimate ultimate) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(100.0D);
        List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player));
        int count = mobs.size();
        int index = 0;
        for (LivingEntity mob : mobs) {
            double angle = index * (Math.PI * 2.0D / Math.max(1, count));
            double radius = 1.0D + (index % 4) * 0.8D;
            Vec3 target = gatherPoint.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            mob.teleportTo(target.x, target.y, target.z);
            mob.setDeltaMovement(Vec3.ZERO);
            ultimate.freeze(mob);
            ultimate.pinnedPositions.put(mob.getUUID(), target);
            ultimate.gathered.add(mob.getUUID());
            level.sendParticles(WOMParticles.TELEPORT.get(),
                    mob.getX(), mob.getY() + 0.5D, mob.getZ(), 12, 0.4D, 0.6D, 0.4D, 0.05D);
            index++;
        }
    }

    private static void playThrowAnimation(ServerPlayer player) {
        try {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null) {
                patch.playAnimationSynchronized(Animations.BIPED_JAVELIN_THROW, 0.1F);
            }
        } catch (RuntimeException ignored) {
            // 动画不可用时由 player.swing 兜底。
        }
    }

    private static void clearStamina(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null) {
            patch.setStamina(0.0F);
            patch.setStaminaRegenAwaitTicks(700);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Ultimate>> it = ACTIVE.entrySet().iterator();
        List<Map.Entry<UUID, Ultimate>> finished = new ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<UUID, Ultimate> entry = it.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            boolean done = entry.getValue().tick(player);
            if (done) {
                finished.add(entry);
            }
        }
        for (Map.Entry<UUID, Ultimate> entry : finished) {
            ACTIVE.remove(entry.getKey());
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
        }
    }

    private static final class Ultimate {
        private final Vec3 origin;
        private final Vec3 gatherPoint;
        private final Vec3 anchor;
        private final ItemStack sword;
        private final InteractionHand hand;
        private final boolean wasEpicFight;
        private final List<UUID> gathered = new ArrayList<>();
        private final Map<UUID, Boolean> frozenNoAi = new HashMap<>();
        private final Map<UUID, Vec3> pinnedPositions = new HashMap<>();
        private int tick;
        private ItemEntity swordEntity;
        private boolean swordReturned;

        private Ultimate(Vec3 origin, Vec3 gatherPoint, Vec3 anchor, ItemStack sword, InteractionHand hand,
                         boolean wasEpicFight) {
            this.origin = origin;
            this.gatherPoint = gatherPoint;
            this.anchor = anchor;
            this.sword = sword;
            this.hand = hand;
            this.wasEpicFight = wasEpicFight;
        }

        private void throwSword(ServerPlayer player) {
            Vec3 start = player.getEyePosition();
            swordEntity = new ItemEntity(player.serverLevel(), start.x, start.y, start.z, sword.copy());
            swordEntity.setNoGravity(true);
            swordEntity.setDeltaMovement(Vec3.ZERO);
            swordEntity.setPickUpDelay(32767);
            // 需求 2：物品被丢出时不再显示发光轮廓。
            player.serverLevel().addFreshEntity(swordEntity);
        }

        private boolean tick(ServerPlayer player) {
            if (player == null || !player.isAlive() || player.isRemoved()) {
                return abort(player);
            }
            tick++;
            ServerLevel level = player.serverLevel();
            player.setDeltaMovement(Vec3.ZERO);
            pinFrozenMobs(level);

            if (tick < 10) {
                // 短剑飞向目标位置。
                if (swordEntity != null && swordEntity.isAlive()) {
                    Vec3 current = swordEntity.position();
                    Vec3 direction = anchor.subtract(current);
                    double distance = direction.length();
                    if (distance > 0.5D) {
                        swordEntity.setDeltaMovement(direction.normalize().scale(Math.min(1.2D, distance * 0.4D)));
                    } else {
                        swordEntity.setPos(anchor.x, anchor.y + 0.1D, anchor.z);
                        swordEntity.setDeltaMovement(Vec3.ZERO);
                    }
                }
            } else if (tick == 10) {
                if (swordEntity != null && swordEntity.isAlive()) {
                    // 断剑插入生物坐标所在的方块。
                    swordEntity.setPos(anchor.x, anchor.y + 0.1D, anchor.z);
                    swordEntity.setDeltaMovement(Vec3.ZERO);
                    swordEntity.setNoGravity(true);
                }
            } else if (tick >= 50 && tick < 70) {
                // 需求 3：以目标生物为中心、半径 3 格范围内持续冒出火焰粒子，
                // 持续到爆炸前，保证玩家一定能看到。
                flameRing(level);
            } else if (tick == 70) {
                impact(level, player);
            } else if (tick == 80) {
                finish(level, player);
                return true;
            }
            return false;
        }

        private void flameRing(ServerLevel level) {
            // 需求 3：以生物（anchor）为中心半径 3 格的圆盘范围内随机生成火焰粒子。
            for (int i = 0; i < 40; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = level.random.nextDouble() * 3.0D;
                double x = anchor.x + Math.cos(angle) * radius;
                double z = anchor.z + Math.sin(angle) * radius;
                double y = anchor.y + 0.1D + level.random.nextDouble() * 2.0D;
                // AUTOFORGE-FALLBACK: 前置 wom 未提供火焰粒子,此处退回原版火焰粒子实现
                level.sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.0D, 0.05D, 0.0D, 0.02D);
            }
            // 中心额外补一圈明亮火焰，避免火焰被生物模型挡住而看不到。
            level.sendParticles(ParticleTypes.FLAME,
                    anchor.x, anchor.y + 1.0D, anchor.z, 12, 1.5D, 1.0D, 1.5D, 0.02D);
        }

        private void impact(ServerLevel level, ServerPlayer player) {
            for (UUID id : gathered) {
                Entity entity = level.getEntity(id);
                if (entity instanceof LivingEntity victim && victim.isAlive()) {
                    // 需求 4：大招伤害为 670 点，但同样改为「改血」——直接把血量设为 0。
                    HealthZero.execute(victim, level.damageSources().magic());
                }
            }
            // 火焰粒子炸开。
            for (int i = 0; i < 60; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = level.random.nextDouble() * 3.0D;
                double x = anchor.x + Math.cos(angle) * radius;
                double z = anchor.z + Math.sin(angle) * radius;
                double y = anchor.y + level.random.nextDouble() * 2.0D;
                level.sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0.0D, 0.05D, 0.0D, 0.08D);
            }
            // 威力 10 的 TNT 爆炸。
            level.explode(player, anchor.x, anchor.y, anchor.z, 10.0F, Level.ExplosionInteraction.TNT);
            // 0.5 秒闪黑（10 tick）。
            ModNetwork.sendBlackFlash(player, 10);
            discardSwordEntity();
            returnSword(player);
            releaseMobs(level);
        }

        private void finish(ServerLevel level, ServerPlayer player) {
            player.setInvulnerable(false);
            releaseMobs(level);
            discardSwordEntity();
            restoreMode(player);
            ModNetwork.sendFuryHud(player, FuryBrokenSwordItem.getKills(player),
                    FuryBrokenSwordItem.isHoldingSword(player));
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

        private void returnSword(ServerPlayer player) {
            if (swordReturned || sword.isEmpty()) {
                return;
            }
            swordReturned = true;
            if (player.getItemInHand(hand).isEmpty()) {
                player.setItemInHand(hand, sword.copy());
            } else if (!player.getInventory().add(sword.copy())) {
                player.drop(sword.copy(), false);
            }
        }

        private void discardSwordEntity() {
            if (swordEntity != null) {
                if (swordEntity.isAlive()) {
                    swordEntity.discard();
                }
                swordEntity = null;
            }
        }

        private void freeze(LivingEntity entity) {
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
            for (Map.Entry<UUID, Boolean> entry : frozenNoAi.entrySet()) {
                Entity entity = level.getEntity(entry.getKey());
                if (entity instanceof Mob mob) {
                    mob.setNoAi(entry.getValue());
                }
            }
            frozenNoAi.clear();
            pinnedPositions.clear();
        }

        private boolean abort(ServerPlayer player) {
            discardSwordEntity();
            if (player != null) {
                player.setInvulnerable(false);
                releaseMobs(player.serverLevel());
                restoreMode(player);
                if (player.isAlive()) {
                    returnSword(player);
                } else if (!swordReturned && !sword.isEmpty()) {
                    swordReturned = true;
                    player.drop(sword.copy(), false);
                }
            }
            return true;
        }
    }
}

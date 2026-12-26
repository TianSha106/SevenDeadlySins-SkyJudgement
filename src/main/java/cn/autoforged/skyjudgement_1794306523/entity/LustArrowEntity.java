package cn.autoforged.skyjudgement_1794306523.entity;

import cn.autoforged.skyjudgement_1794306523.registry.ModEffects;
import cn.autoforged.skyjudgement_1794306523.registry.ModEntities;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import org.joml.Vector3f;

/**
 * 色欲之弓射出的箭。
 *
 * <ul>
 *     <li>飞行时留下粉色拖尾；蓄力箭的拖尾更大。</li>
 *     <li>命中生物使其眩晕 2 秒（{@link ModEffects#STUN}，紫色粒子表现紫色光芒）。</li>
 *     <li>蓄力超过 3 秒的箭（携带蓄力秒数）会在飞行路径上破坏直径 = 秒数×2 的方块
 *     （即半径 = 秒数），并对路径范围内的生物「改血」（直接置 0 血量，对应 700 点伤害）；
 *     落地时对破坏范围之外 10 格内的生物施加「秒数×5」秒的眩晕。</li>
 * </ul>
 */
public class LustArrowEntity extends Arrow {
    private static final EntityDataAccessor<Integer> DATA_CHARGE_SECONDS =
            SynchedEntityData.defineId(LustArrowEntity.class, EntityDataSerializers.INT);

    private boolean areaStunApplied;

    public LustArrowEntity(EntityType<? extends LustArrowEntity> type, Level level) {
        super(type, level);
    }

    public LustArrowEntity(Level level, LivingEntity shooter) {
        // Arrow 没有 (EntityType, LivingEntity, Level) 构造器，这里先按类型创建再补上射手。
        super(ModEntities.LUST_ARROW.get(), level);
        this.setOwner(shooter);
        this.setPos(shooter.getX(), shooter.getEyeY() - 0.1D, shooter.getZ());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CHARGE_SECONDS, 0);
    }

    public int getChargeSeconds() {
        return this.entityData.get(DATA_CHARGE_SECONDS);
    }

    public void setChargeSeconds(int seconds) {
        this.entityData.set(DATA_CHARGE_SECONDS, Math.max(0, seconds));
    }

    @Override
    public void tick() {
        super.tick();
        int seconds = getChargeSeconds();
        if (this.level().isClientSide) {
            spawnTrail(seconds);
            return;
        }
        if (seconds > 0) {
            // 需求：破坏范围直径 = 秒数×2，即半径 = 秒数。
            double radius = seconds;
            if (this.inGround) {
                if (!areaStunApplied) {
                    areaStunApplied = true;
                    destroyPath(radius);
                    stunAround(radius, seconds);
                }
                return;
            }
            destroyPath(radius);
            damagePath(radius);
        }
    }

    private void spawnTrail(int seconds) {
        float scale = seconds > 0 ? 2.4F : 1.2F;
        int count = seconds > 0 ? 6 : 2;
        // AUTOFORGE-FALLBACK: 前置 wom 未提供粉色拖尾粒子,此处退回原版着色粉尘实现
        DustParticleOptions pink = new DustParticleOptions(new Vector3f(1.0F, 0.45F, 0.75F), scale);
        for (int i = 0; i < count; i++) {
            this.level().addParticle(pink,
                    this.getX() + (this.random.nextDouble() - 0.5D) * 0.25D,
                    this.getY() + (this.random.nextDouble() - 0.5D) * 0.25D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 0.25D,
                    0.0D, 0.0D, 0.0D);
        }
    }

    private void destroyPath(double radius) {
        int r = (int) Math.ceil(radius);
        BlockPos center = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (pos.distSqr(center) > radius * radius) {
                continue;
            }
            BlockState state = this.level().getBlockState(pos);
            if (state.isAir() || state.liquid()) {
                continue;
            }
            if (state.getDestroySpeed(this.level(), pos) < 0.0F) {
                continue;
            }
            this.level().destroyBlock(pos, false);
        }
    }

    private void damagePath(double radius) {
        AABB area = this.getBoundingBox().inflate(radius);
        Entity owner = this.getOwner();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != owner && !e.isSpectator())) {
            if (victim.position().distanceToSqr(this.position()) > radius * radius) {
                continue;
            }
            HealthZero.execute(victim, this.damageSources().magic());
        }
    }

    private void stunAround(double radius, int seconds) {
        double outer = radius + 10.0D;
        AABB area = this.getBoundingBox().inflate(outer);
        Entity owner = this.getOwner();
        int duration = Math.max(20, seconds * 5 * 20);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != owner && !e.isSpectator())) {
            double distanceSqr = victim.position().distanceToSqr(this.position());
            if (distanceSqr <= radius * radius || distanceSqr > outer * outer) {
                continue;
            }
            victim.addEffect(new MobEffectInstance(ModEffects.STUN.get(), duration, 0, false, true, true));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) {
            return;
        }
        if (result.getEntity() instanceof LivingEntity victim && victim.isAlive()) {
            victim.addEffect(new MobEffectInstance(ModEffects.STUN.get(), 40, 0, false, true, true));
        }
    }
}

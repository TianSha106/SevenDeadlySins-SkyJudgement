package cn.autoforged.skyjudgement_1794306523.entity;

import cn.autoforged.skyjudgement_1794306523.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 懒惰之枪的悬浮/飞行视觉实体。
 *
 * 继承 {@link ItemEntity} 以直接复用原版物品模型渲染。相比普通掉落物，
 * 它带有可同步的渲染缩放（大招蓄力时放大到 3 倍）与朝向（悬浮朝上/飞出朝目标），并默认无重力、不可拾取、
 * 不会在 6000 tick 后自然消失。具体运动由
 * {@link cn.autoforged.skyjudgement_1794306523.ability.LazynessSpearManager} 每 tick 驱动。
 */
public class LazynessSpearEntity extends ItemEntity {
    /** 需求 5：飞行/悬浮时的模型大小与手持一致（手持第三人称为 2.4 倍）。 */
    public static final float BASE_RENDER_SCALE = 2.4F;
    /** 需求 11：超限蓄力时放大到飞行模型的 3 倍。 */
    public static final float ULT_RENDER_SCALE = BASE_RENDER_SCALE * 3.0F;

    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(LazynessSpearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(LazynessSpearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(LazynessSpearEntity.class, EntityDataSerializers.FLOAT);

    public LazynessSpearEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setNeverPickUp();
        this.setUnlimitedLifetime();
    }

    public LazynessSpearEntity(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.LAZYNESS_SPEAR.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack.copy());
        this.setDeltaMovement(0.0D, 0.0D, 0.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SCALE, BASE_RENDER_SCALE);
        // 默认头部朝上：yaw 0、pitch 90。
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_PITCH, 90.0F);
    }

    public float getRenderScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public void setRenderScale(float scale) {
        this.entityData.set(DATA_SCALE, scale);
    }

    public float getRenderYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public float getRenderPitch() {
        return this.entityData.get(DATA_PITCH);
    }

    /**
     * 设置长枪朝向：yaw 为水平偏航角，pitch 为相对水平面的仰角（90 表示头部笔直朝上）。
     */
    public void setRenderDirection(float yaw, float pitch) {
        this.entityData.set(DATA_YAW, yaw);
        this.entityData.set(DATA_PITCH, pitch);
    }

    public void setRenderDirection(net.minecraft.world.phys.Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-8D) {
            return;
        }
        net.minecraft.world.phys.Vec3 dir = direction.normalize();
        double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(dir.x, dir.z)));
        float pitch = (float) (Math.toDegrees(Math.atan2(dir.y, horizontal)));
        setRenderDirection(yaw, pitch);
    }
}

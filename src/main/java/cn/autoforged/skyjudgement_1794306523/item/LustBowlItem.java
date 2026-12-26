package cn.autoforged.skyjudgement_1794306523.item;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.entity.LustArrowEntity;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.List;
import java.util.UUID;

/**
 * 色欲之弓（lust_bowl）。普通弓行为由原版 {@link BowItem} 提供，拉弓贴图通过物品模型
 * 的 pulling/pull 谓词切换；武器能力由
 * data/skyjudgement/capabilities/weapons/lust_bowl.json 以 {@code epicfight:bow} 类型提供给史诗战斗。
 *
 * 需求：
 * <ul>
 *     <li>显示在创造物品栏，名称使用粉-白渐变动态彩字；</li>
 *     <li>攻击伤害 10 点（原版玩家基础 1，额外 +9）；</li>
 *     <li>射出的箭带粉色拖尾，命中目标眩晕 2 秒并散发紫色粒子；</li>
 *     <li>蓄力 3 秒后继续蓄力无上限，松手发射大拖尾蓄力箭：
 *     破坏半径 = 蓄力秒数×2 的方块，路径生物「改血」处决（700 点），
 *     落地时对破坏范围外 10 格内的生物施加蓄力秒数×5 秒眩晕。</li>
 * </ul>
 */
public class LustBowlItem extends BowItem {
    private static final UUID ATTACK_MODIFIER_UUID = UUID.fromString("e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b");
    private static final double ATTACK_DAMAGE_BONUS = 9.0D;

    public LustBowlItem(Properties properties) {
        super(properties);
    }

    /**
     * 完全接管射箭流程，用自定义 {@link LustArrowEntity} 取代原版箭，
     * 以便携带粉色拖尾/眩晕/蓄力破坏逻辑。蓄力满 3 秒后没有上限，秒数越大破坏半径越大。
     */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int chargeTicks = this.getUseDuration(stack) - timeLeft;
        int chargeSeconds = chargeTicks / 20;
        boolean creative = player.getAbilities().instabuild
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, stack) > 0;
        ItemStack ammo = player.getProjectile(stack);
        int useTicks = ForgeEventFactory.onArrowLoose(stack, level, player, chargeTicks,
                !ammo.isEmpty() || creative);
        if (useTicks < 0) {
            return;
        }
        if (ammo.isEmpty() && !creative) {
            return;
        }
        if (ammo.isEmpty()) {
            ammo = new ItemStack(Items.ARROW);
        }
        float power = getPowerForTime(useTicks);
        if (power < 0.1F) {
            return;
        }
        boolean infinite = creative || (ammo.getItem() instanceof ArrowItem arrowItem
                && arrowItem.isInfinite(ammo, stack, player));
        if (!level.isClientSide) {
            LustArrowEntity arrow = new LustArrowEntity(level, player);
            if (chargeSeconds >= 3) {
                arrow.setChargeSeconds(chargeSeconds);
                // 蓄力箭贯穿路径上的生物，避免第一只生物就挡住后续路径破坏。
                arrow.setPierceLevel((byte) 127);
                arrow.setCritArrow(true);
            }
            arrow.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
            float velocity = Math.min(8.0F, power * 3.0F + Math.max(0, chargeSeconds - 3) * 0.15F);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, velocity, 1.0F);
            int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, stack);
            if (punch > 0) {
                arrow.setKnockback(punch);
            }
            if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, stack) > 0) {
                arrow.setSecondsOnFire(100);
            }
            arrow.pickup = infinite ? net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY
                    : net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED;
            level.addFreshEntity(arrow);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        if (!infinite && !creative) {
            ammo.shrink(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                ATTACK_MODIFIER_UUID, "Lust bowl attack damage", ATTACK_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    /**
     * 粉-白渐变的动态彩字。
     */
    @Override
    public Component getName(ItemStack stack) {
        String name = Component.translatable(getDescriptionId(stack)).getString();
        return pinkWhiteWave(name, 0.006D);
    }

    private static Component pinkWhiteWave(String text, double speed) {
        long time = System.currentTimeMillis();
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            double wave = 0.5D + 0.5D * Math.sin(time * speed + i * 0.7D);
            // 固定红色 255，绿/蓝从粉色（约 105/180）渐变到白色（255/255）。
            int red = 255;
            int green = (int) (105.0D + 150.0D * wave);
            int blue = (int) (180.0D + 75.0D * wave);
            int rgb = (red << 16) | (green << 8) | blue;
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String description = Component.translatable(
                "item." + SkyJudgementMod.MOD_ID + ".lust_bowl.desc").getString();
        tooltip.add(pinkWhiteWave(description, 0.006D));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static boolean isHoldingBow(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.LUST_BOWL.get())
                || entity.getOffhandItem().is(ModItems.LUST_BOWL.get());
    }
}

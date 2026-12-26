package cn.autoforged.skyjudgement_1794306523.item;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import yesman.epicfight.world.item.WeaponItem;

import java.util.List;
import java.util.UUID;

/**
 * 懒惰之枪。继承 Epic Fight 的 {@link WeaponItem}，武器能力由
 * data/skyjudgement/capabilities/weapons/lazyness_spear.json 提供，
 * 类型为 Weapons of Miracles 的 {@code wom:agony}。
 *
 * 基础攻击伤害 15 点、攻击距离 7 格；名称与描述使用黑黄渐变动态彩字。
 * 特殊技「长枪离手」与大招「超限」由
 * {@link cn.autoforged.skyjudgement_1794306523.ability.LazynessSpearManager} 调度。
 */
public class LazynessSpearItem extends WeaponItem {
    private static final UUID REACH_MODIFIER_UUID = UUID.fromString("c4d5e6f7-8a9b-4c1d-9e2f-3a4b5c6d7e8f");
    private static final double REACH_BONUS = 4.0D;

    public LazynessSpearItem(Properties properties) {
        // 需求 1：Tier.IRON 加成 2 + 构造参数 12 + 玩家基础 1 = 15 点攻击伤害。
        super(Tiers.IRON, 12, -2.4F, properties);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);
        // 需求 3：攻击距离 7 格，原版基础 3 格，额外 +4。
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                REACH_MODIFIER_UUID, "Lazyness spear reach", REACH_BONUS,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    /**
     * 需求 2：黑黄渐变动态彩字。
     */
    @Override
    public Component getName(ItemStack stack) {
        String name = Component.translatable(getDescriptionId(stack)).getString();
        return blackYellowWave(name, 0.006D);
    }

    private static Component blackYellowWave(String text, double speed) {
        long time = System.currentTimeMillis();
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            double wave = 0.5D + 0.5D * Math.sin(time * speed + i * 0.7D);
            // 在黑色（0）与黄色（255,255,0）之间逐字符渐变。
            int value = (int) (35.0D + 220.0D * wave);
            int rgb = (value << 16) | (value << 8);
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String description = Component.translatable(
                "item." + SkyJudgementMod.MOD_ID + ".lazyness_spear.desc").getString();
        tooltip.add(blackYellowWave(description, 0.006D));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    public static boolean isHoldingSpear(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.LAZYNESS_SPEAR.get())
                || entity.getOffhandItem().is(ModItems.LAZYNESS_SPEAR.get());
    }
}

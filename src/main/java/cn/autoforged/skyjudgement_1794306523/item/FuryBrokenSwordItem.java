package cn.autoforged.skyjudgement_1794306523.item;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.ability.FuryUltimateManager;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModEffects;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.util.PlayerPersist;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.item.WeaponItem;

import java.util.List;
import java.util.UUID;

/**
 * 暴怒断剑。继承 Epic Fight 的 {@link WeaponItem}，武器能力由
 * data/skyjudgement/capabilities/weapons/fury_broken_sword.json 提供（sword 类型）。
 *
 * 永不损坏、基础伤害 14、攻击距离 5 格；手持时右上角显示杀敌数。
 * 蹲下右键：
 * <ul>
 *     <li>杀敌数达到 10 且体力全满：发动大招「愤怒之焰」（{@link FuryUltimateManager}）；</li>
 *     <li>杀敌数达到 3：获得「暴怒」效果，持续时间 = 杀敌数 × 4 秒，并清空杀敌数。</li>
 * </ul>
 */
public class FuryBrokenSwordItem extends WeaponItem {
    private static final String KILLS_KEY = "FuryBrokenSwordKills";
    private static final UUID REACH_MODIFIER_UUID = UUID.fromString("b7c2d9e4-3a51-4f0e-8d6b-2c9a0e5f7d31");
    private static final double REACH_BONUS = 2.0D;

    public FuryBrokenSwordItem(Properties properties) {
        // 需求 1：Tier.IRON 加成 2 + 构造参数 11 + 玩家基础 1 = 14 点攻击伤害。
        super(Tiers.IRON, 11, -2.4F, properties);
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
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                REACH_MODIFIER_UUID, "Fury broken sword reach", REACH_BONUS,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    /**
     * 黄绿渐变的动态彩字。
     */
    @Override
    public Component getName(ItemStack stack) {
        String name = Component.translatable(getDescriptionId(stack)).getString();
        return yellowGreenWave(name, 0.006D);
    }

    private static Component yellowGreenWave(String text, double speed) {
        long time = System.currentTimeMillis();
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            double wave = 0.5D + 0.5D * Math.sin(time * speed + i * 0.7D);
            int red = (int) (90.0D + 165.0D * (1.0D - wave));
            int green = (int) (235.0D + 20.0D * wave);
            int blue = (int) (30.0D + 40.0D * wave);
            int rgb = (red << 16) | (green << 8) | blue;
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        if (FuryUltimateManager.isActive(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        int kills = getKills(player);
        if (kills >= FuryUltimateManager.ULTIMATE_KILLS) {
            // 需求未指定大招的输入方式，沿用与暴怒一致的「蹲下 + 右键」；
            // 杀敌数达标时只有体力全满才能放大招，不满则保留杀敌数，不消耗。
            if (!hasFullStamina(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            FuryUltimateManager.start(serverPlayer, stack, hand);
            return InteractionResultHolder.success(stack);
        }
        if (kills < 3) {
            return InteractionResultHolder.fail(stack);
        }
        // 暴怒持续时间：杀敌数 × 4 秒（20 tick/秒）。
        serverPlayer.addEffect(new MobEffectInstance(ModEffects.RAGE.get(), kills * 4 * 20, 0,
                false, true, true));
        resetKills(serverPlayer);
        ModNetwork.sendFuryHud(serverPlayer, 0, true);
        return InteractionResultHolder.success(stack);
    }

    private static boolean hasFullStamina(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            return true;
        }
        return patch.getStamina() >= patch.getMaxStamina() - 0.01F;
    }

    public static int getKills(Player player) {
        return PlayerPersist.root(player).getInt(KILLS_KEY);
    }

    public static void addKill(Player player) {
        CompoundTag root = PlayerPersist.root(player);
        root.putInt(KILLS_KEY, root.getInt(KILLS_KEY) + 1);
    }

    public static void setKills(Player player, int kills) {
        PlayerPersist.root(player).putInt(KILLS_KEY, Math.max(0, kills));
    }

    public static void resetKills(Player player) {
        PlayerPersist.root(player).putInt(KILLS_KEY, 0);
    }

    public static boolean isHoldingSword(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.FURY_BROKEN_SWORD.get())
                || entity.getOffhandItem().is(ModItems.FURY_BROKEN_SWORD.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String description = Component.translatable(
                "item." + SkyJudgementMod.MOD_ID + ".fury_broken_sword.desc").getString();
        tooltip.add(yellowGreenWave(description, 0.006D));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}

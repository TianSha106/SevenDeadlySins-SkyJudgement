package cn.autoforged.skyjudgement_1794306523.item;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.ability.SickleRitualManager;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.util.HealthZero;
import cn.autoforged.skyjudgement_1794306523.util.PlayerPersist;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.item.WeaponItem;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 傲慢之镰。继承 Epic Fight 的 {@link WeaponItem}，武器能力数据由
 * data/skyjudgement/capabilities/weapons/arrogant_sickle.json 提供。
 * 该类型在 {@link cn.autoforged.skyjudgement_1794306523.registry.ModWeaponCapabilities} 中
 * 复制了 Weapons of Miracles 的 Antitheus 连招/站姿，但移除了其长按左键武器内建技能。
 *
 * 左键：挥舞/重击/离地砸地伤害统一为 12 点，具体音效/粒子在
 * {@link cn.autoforged.skyjudgement_1794306523.event.SickleCombatEvents} 中按命中序号区分。
 *
 * 被动：用本武器击杀过的生物类型会被记录在玩家持久数据里；之后攻击该类型生物直接把其血量改为 0，
 * 手持本武器时这些生物会浮现红色发光轮廓。
 *
 * 主动（体力条全满时蹲下右键）：触发 {@link SickleRitualManager} 的处刑仪式。
 *
 * 注：需求中「包名 tiansha.minecraft.netfily」与流水线硬约束
 * 「所有 Java 源文件必须位于 cn.autoforged.skyjudgement_1794306523」冲突，
 * 这里遵循流水线硬约束，保持现有包名不变。
 */
public class ArrogantSickleItem extends WeaponItem {
    private static final String KILLS_ROOT = "ArrogantSickleKills";
    // 需求 9：镰刀攻击距离改为 6 格。原版玩家基础交互距离是 3，这里额外 +3。
    private static final UUID REACH_MODIFIER_UUID = UUID.fromString("a3f0e6d2-7c1b-4b7a-9e21-5f6d8c0b1a23");
    private static final double REACH_BONUS = 3.0D;

    public ArrogantSickleItem(Properties properties) {
        // 需求 1：Tier.IRON 攻击加成 2 + 构造参数 9 + 玩家基础 1 = 12 点攻击伤害。
        super(Tiers.IRON, 9, -2.4F, properties);
    }

    /**
     * 需求 8：武器没有耐久限制、无法破坏。返回 false 后所有 hurtAndBreak 调用都会被忽略，
     * 也不会显示耐久条或碎在手里。
     */
    @Override
    public boolean canBeDepleted() {
        return false;
    }

    /**
     * 需求 9：手持镰刀时把原版实体交互距离（攻击选取距离）从 3 格提升到 6 格。
     */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != EquipmentSlot.MAINHAND) {
            return base;
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(base);
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(
                REACH_MODIFIER_UUID, "Arrogant sickle reach", REACH_BONUS,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    /**
     * 需求 2：物品名字也用红-黑色动态彩字（此前只有描述是彩字）。
     */
    @Override
    public Component getName(ItemStack stack) {
        String name = Component.translatable(getDescriptionId(stack)).getString();
        return colorWave(name, 0.006D);
    }

    private static Component colorWave(String text, double speed) {
        long time = System.currentTimeMillis();
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            double wave = 0.5D + 0.5D * Math.sin(time * speed + i * 0.7D);
            int red = (int) (70.0D + 185.0D * wave);
            int rgb = red << 16;
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        // 需求 3：技能触发方式改为「蹲下 + 右键」。
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            // 客户端只负责让服务端处理，避免双端各跑一次仪式。
            return InteractionResultHolder.success(stack);
        }
        if (SickleRitualManager.isActive(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!hasFullStamina(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
        }
        SickleRitualManager.start(serverPlayer, stack, hand);
        return InteractionResultHolder.success(stack);
    }

    private static boolean hasFullStamina(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            // 玩家未进入史诗战斗模式时没有体力概念，允许直接触发。
            return true;
        }
        return patch.getStamina() >= patch.getMaxStamina() - 0.01F;
    }

    /**
     * 记录「被本武器击杀过的生物类型」集合到玩家持久数据。键为实体类型注册名，值为 1。
     */
    public static void recordKill(Player player, EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return;
        }
        // 存到 PlayerPersisted 子树下，原版死亡重生时会复制该子树，秒杀列表不再重置。
        CompoundTag data = PlayerPersist.root(player);
        CompoundTag kills = data.getCompound(KILLS_ROOT);
        kills.putBoolean(id.toString(), true);
        data.put(KILLS_ROOT, kills);
    }

    public static boolean hasKilled(Player player, EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return false;
        }
        return PlayerPersist.root(player).getCompound(KILLS_ROOT).getBoolean(id.toString());
    }

    public static Set<String> killedTypeIds(Player player) {
        CompoundTag kills = PlayerPersist.root(player).getCompound(KILLS_ROOT);
        return kills.getAllKeys();
    }

    public static boolean isHoldingSickle(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.ARROGANT_SICKLE.get())
                || entity.getOffhandItem().is(ModItems.ARROGANT_SICKLE.get());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player && !player.level().isClientSide) {
            if (target.isDeadOrDying()) {
                recordKill(player, target.getType());
            } else if (hasKilled(player, target.getType())) {
                // 需求 2：已记录过的类型，这一击直接把血量改为 0 处决（不是造成伤害）。
                HealthZero.execute(target, player.damageSources().playerAttack(player));
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        // 需求：描述只保留「以傲慢之名，审判世间」，并用红黑色动态彩字渲染。
        // 工具提示每帧重建，因此这里按系统时间给每个字符计算红-黑亮度波动，形成动态彩字。
        String description = Component.translatable(
                "item." + SkyJudgementMod.MOD_ID + ".arrogant_sickle.desc").getString();
        tooltip.add(colorWave(description, 0.006D));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}

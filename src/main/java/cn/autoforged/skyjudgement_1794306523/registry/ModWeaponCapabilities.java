package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reascer.wom.world.capabilities.item.WOMWeaponCapabilityPresets;
import yesman.epicfight.api.forgeevent.WeaponCapabilityPresetRegistryEvent;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/**
 * 本模组自定义的 Epic Fight 武器能力。
 *
 * <p>傲慢之镰沿用 WOM 的 Antitheus 连招与站姿，但需求要求移除 Antitheus 的武器内建技能
 * （长按左键触发的 DEMONIC_ASCENSION）。Epic Fight 的武器类型由 {@link WeaponCapabilityPresetRegistryEvent}
 * 注册，先复制 ANTITHEUS 预设，再把各站姿的 innateSkill 覆盖为空，从而保留连招、去掉特殊技能。</p>
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModWeaponCapabilities {
    public static final ResourceLocation ARROGANT_SICKLE_TYPE =
            new ResourceLocation(SkyJudgementMod.MOD_ID, "arrogant_sickle");

    private ModWeaponCapabilities() {
    }

    @SubscribeEvent
    public static void registerPresets(WeaponCapabilityPresetRegistryEvent event) {
        event.getTypeEntry().put(ARROGANT_SICKLE_TYPE, ModWeaponCapabilities::buildArrogantSickle);
    }

    private static CapabilityItem.Builder buildArrogantSickle(Item item) {
        CapabilityItem.Builder builder = WOMWeaponCapabilityPresets.ANTITHEUS.apply(item);
        if (builder instanceof WeaponCapability.Builder weaponBuilder) {
            // 需求 1：傲慢之镰不需要 Antitheus 的长按左键特殊技能。
            weaponBuilder.innateSkill(Styles.TWO_HAND, stack -> null);
            weaponBuilder.innateSkill(Styles.OCHS, stack -> null);
        }
        return builder;
    }
}

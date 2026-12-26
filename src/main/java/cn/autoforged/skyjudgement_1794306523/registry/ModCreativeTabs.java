package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组专属创造模式物品栏「七宗罪·天刑」。
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SkyJudgementMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SEVEN_DEADLY_SINS = CREATIVE_TABS.register(
            "seven_deadly_sins",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + SkyJudgementMod.MOD_ID + ".seven_deadly_sins"))
                    // 需求：创造物品栏图标改为破限器。
                    .icon(() -> new ItemStack(ModItems.LIMIT_BREAK_TRIGGER.get()))
                    .displayItems((parameters, output) -> {
                        // 需求：破限器与破限宝珠置于创造物品栏最前面；色欲之弓也要显示。
                        output.accept(ModItems.LIMIT_BREAK_TRIGGER.get());
                        output.accept(ModItems.LIMIT_BREAK_PREAL.get());
                        output.accept(ModItems.ARROGANT_SICKLE.get());
                        output.accept(ModItems.FURY_BROKEN_SWORD.get());
                        output.accept(ModItems.LAZYNESS_SPEAR.get());
                        output.accept(ModItems.LUST_BOWL.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus eventBus) {
        CREATIVE_TABS.register(eventBus);
    }
}

package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.menu.LimitBreakMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 本模组容器菜单类型。
 */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SkyJudgementMod.MOD_ID);

    public static final RegistryObject<MenuType<LimitBreakMenu>> LIMIT_BREAK = MENU_TYPES.register(
            "limit_break",
            () -> IForgeMenuType.create((id, inventory, data) -> new LimitBreakMenu(id, inventory)));

    private ModMenus() {
    }

    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}

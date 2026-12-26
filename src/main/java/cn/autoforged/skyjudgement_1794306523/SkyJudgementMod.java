package cn.autoforged.skyjudgement_1794306523;

import cn.autoforged.skyjudgement_1794306523.ability.FuryUltimateManager;
import cn.autoforged.skyjudgement_1794306523.ability.LazynessSpearManager;
import cn.autoforged.skyjudgement_1794306523.ability.LimitBreakCutsceneManager;
import cn.autoforged.skyjudgement_1794306523.ability.SickleRitualManager;
import cn.autoforged.skyjudgement_1794306523.event.FuryCombatEvents;
import cn.autoforged.skyjudgement_1794306523.event.SickleCombatEvents;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModCreativeTabs;
import cn.autoforged.skyjudgement_1794306523.registry.ModEffects;
import cn.autoforged.skyjudgement_1794306523.registry.ModEntities;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.registry.ModMenus;
import cn.autoforged.skyjudgement_1794306523.registry.ModSounds;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SkyJudgementMod.MOD_ID)
public class SkyJudgementMod {
    public static final String MOD_ID = "skyjudgement";

    public SkyJudgementMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModSounds.register(modEventBus);
        ModEffects.register(modEventBus);
        ModEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModNetwork.register();
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(SickleCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(SickleRitualManager.class);
        MinecraftForge.EVENT_BUS.register(FuryCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(FuryUltimateManager.class);
        MinecraftForge.EVENT_BUS.register(LazynessSpearManager.class);
        MinecraftForge.EVENT_BUS.register(LimitBreakCutsceneManager.class);
    }
}

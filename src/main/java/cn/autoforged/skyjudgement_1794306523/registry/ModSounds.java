package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SkyJudgementMod.MOD_ID);

    public static final RegistryObject<SoundEvent> JUDGEMENT_CAST = register("judgement_cast");
    public static final RegistryObject<SoundEvent> JUDGEMENT_HIT = register("judgement_hit");
    public static final RegistryObject<SoundEvent> SWORD_SWEEP = register("sword_sweep");
    public static final RegistryObject<SoundEvent> SWORD_WEAK = register("sword_weak");
    public static final RegistryObject<SoundEvent> SWORD_KNOCK = register("sword_knock");
    // 傲慢之镰专用音效
    public static final RegistryObject<SoundEvent> SICKLE_SWING = register("sickle_swing");
    public static final RegistryObject<SoundEvent> SICKLE_KNOCK = register("sickle_knock");
    public static final RegistryObject<SoundEvent> SICKLE_STRONG = register("sickle_strong");
    public static final RegistryObject<SoundEvent> SICKLE_SLAM = register("sickle_slam");
    public static final RegistryObject<SoundEvent> SICKLE_WEAK = register("sickle_weak");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(SkyJudgementMod.MOD_ID, name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}

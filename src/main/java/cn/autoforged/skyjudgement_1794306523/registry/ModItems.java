package cn.autoforged.skyjudgement_1794306523.registry;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.item.ArrogantSickleItem;
import cn.autoforged.skyjudgement_1794306523.item.FuryBrokenSwordItem;
import cn.autoforged.skyjudgement_1794306523.item.LazynessSpearItem;
import cn.autoforged.skyjudgement_1794306523.item.LimitBreakTriggerItem;
import cn.autoforged.skyjudgement_1794306523.item.LustBowlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SkyJudgementMod.MOD_ID);

    public static final RegistryObject<Item> LIMIT_BREAK_TRIGGER = ITEMS.register("limit_break_trigger",
            () -> new LimitBreakTriggerItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)));

    // 需求：破限宝珠同样为史诗级物品。
    public static final RegistryObject<Item> LIMIT_BREAK_PREAL = ITEMS.register("limit_break_preal",
            () -> new Item(new Item.Properties()
                    .rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ARROGANT_SICKLE = ITEMS.register("arrogant_sickle",
            () -> new ArrogantSickleItem(new Item.Properties()
                    .durability(2031)
                    .rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FURY_BROKEN_SWORD = ITEMS.register("fury_broken_sword",
            () -> new FuryBrokenSwordItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> LAZYNESS_SPEAR = ITEMS.register("lazyness_spear",
            () -> new LazynessSpearItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)));

    // 色欲之弓：现在会显示在「七宗罪·天刑」创造物品栏中。
    public static final RegistryObject<Item> LUST_BOWL = ITEMS.register("lust_bowl",
            () -> new LustBowlItem(new Item.Properties()
                    .durability(384)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}

package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 色欲之弓蓄力 3 秒后，在物品栏上方显示「能量蓄力：秒数」。
 * 蓄力秒数持续增长、没有上限。
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientBowChargeHud {
    private static final int MIN_TICKS = 60;

    private ClientBowChargeHud() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !player.isUsingItem()) {
            return;
        }
        if (!player.getUseItem().is(ModItems.LUST_BOWL.get())) {
            return;
        }
        int ticks = player.getTicksUsingItem();
        if (ticks < MIN_TICKS) {
            return;
        }
        GuiGraphics gui = event.getGuiGraphics();
        Font font = minecraft.font;
        Component text = Component.translatable("gui.skyjudgement.bow_charge", ticks / 20);
        gui.drawCenteredString(font, text, gui.guiWidth() / 2, gui.guiHeight() - 52, 0xFFFF8FC7);
    }
}

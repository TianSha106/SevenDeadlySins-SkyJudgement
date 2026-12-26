package cn.autoforged.skyjudgement_1794306523.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;

/**
 * 暴怒断剑的客户端 HUD：右上角杀敌数 + 大招闪黑。
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientFuryHud {
    private static int kills;
    private static boolean visible;
    private static long flashUntilMillis;

    private ClientFuryHud() {
    }

    public static void acceptHud(int newKills, boolean newVisible) {
        kills = newKills;
        visible = newVisible;
    }

    public static void acceptFlash(int ticks) {
        // 1 tick ≈ 50ms，0.5 秒即 10 tick。
        flashUntilMillis = System.currentTimeMillis() + Math.max(1, ticks) * 50L;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        GuiGraphics gui = event.getGuiGraphics();
        Minecraft minecraft = Minecraft.getInstance();
        if (visible) {
            Font font = minecraft.font;
            Component text = Component.translatable("gui.skyjudgement.fury_kills", kills);
            int width = gui.guiWidth();
            int x = width - font.width(text) - 6;
            gui.drawString(font, text, x, 6, 0xE6D93A, true);
        }
        long remaining = flashUntilMillis - System.currentTimeMillis();
        if (remaining > 0L) {
            int alpha = (int) (204.0D * Math.min(1.0D, remaining / 500.0D));
            if (alpha > 0) {
                gui.fill(0, 0, gui.guiWidth(), gui.guiHeight(), alpha << 24);
            }
        }
    }
}

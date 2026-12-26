package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.ability.LazynessSpearManager;
import cn.autoforged.skyjudgement_1794306523.network.ModNetwork;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 懒惰之枪的客户端输入与瞄准 HUD。
 *
 * <p>原版没有统一的“左/右键技能”服务端事件，因此这里在客户端读取鼠标按键：
 * 蹲下 + 右键发送召唤/收回动作（两个方向相同）；飞行模式下短按左键发送投掷动作；
 * 飞行模式下（不蹲下）右键按下/松开分别发送瞄准开始/发射。服务端只接受符合状态机的请求。</p>
 */
@Mod.EventBusSubscriber(modid = SkyJudgementMod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientSpearController {
    private static int state = LazynessSpearManager.STATE_OFF;
    private static boolean leftWasDown;
    private static boolean rightWasDown;
    private static boolean aiming;

    private ClientSpearController() {
    }

    public static void acceptState(int newState) {
        state = newState;
        if (state != LazynessSpearManager.STATE_AIM) {
            aiming = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.screen != null) {
            leftWasDown = false;
            rightWasDown = false;
            aiming = false;
            return;
        }

        boolean holdingSpear = isHoldingSpear(minecraft.player.getMainHandItem())
                || isHoldingSpear(minecraft.player.getOffhandItem());
        boolean sneaking = minecraft.player.isShiftKeyDown();

        boolean left = minecraft.options.keyAttack.isDown();
        if (left && !leftWasDown) {
            leftWasDown = true;
        } else if (!left && leftWasDown) {
            leftWasDown = false;
            if (state == LazynessSpearManager.STATE_FLIGHT) {
                send(LazynessSpearManager.ACTION_FIRE);
            }
        }

        boolean right = minecraft.options.keyUse.isDown();
        if (right && !rightWasDown) {
            rightWasDown = true;
            if (sneaking) {
                // 需求：蹲下右键召唤长枪；悬浮/飞行时同样是蹲下右键收回。
                if (state == LazynessSpearManager.STATE_FLIGHT || holdingSpear) {
                    send(LazynessSpearManager.ACTION_TOGGLE);
                }
            } else if (state == LazynessSpearManager.STATE_FLIGHT) {
                send(LazynessSpearManager.ACTION_AIM_START);
                aiming = true;
            }
        } else if (!right && rightWasDown) {
            rightWasDown = false;
            if (aiming) {
                send(LazynessSpearManager.ACTION_AIM_FIRE);
                aiming = false;
            }
        }
    }

    private static boolean isHoldingSpear(ItemStack stack) {
        return stack.is(ModItems.LAZYNESS_SPEAR.get());
    }

    private static void send(int action) {
        ModNetwork.CHANNEL.sendToServer(new ModNetwork.SpearActionPacket(action));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (state != LazynessSpearManager.STATE_AIM) {
            return;
        }
        GuiGraphics gui = event.getGuiGraphics();
        Minecraft minecraft = Minecraft.getInstance();
        int centerX = gui.guiWidth() / 2;
        int centerY = gui.guiHeight() / 2;
        int color = 0xCCFFFF00;
        gui.fill(centerX - 1, centerY - 9, centerX + 1, centerY + 9, color);
        gui.fill(centerX - 9, centerY - 1, centerX + 9, centerY + 1, color);
        gui.fill(centerX - 5, centerY - 5, centerX - 3, centerY - 3, color);
        gui.fill(centerX + 3, centerY - 5, centerX + 5, centerY - 3, color);
        gui.fill(centerX - 5, centerY + 3, centerX - 3, centerY + 5, color);
        gui.fill(centerX + 3, centerY + 3, centerX + 5, centerY + 5, color);
        gui.drawString(minecraft.font,
                Component.translatable("gui.skyjudgement.spear_aim"),
                centerX + 12, centerY - 4, 0xFFFFFF00, true);
    }
}

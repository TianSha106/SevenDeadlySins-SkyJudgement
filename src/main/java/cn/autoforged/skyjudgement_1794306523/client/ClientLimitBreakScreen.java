package cn.autoforged.skyjudgement_1794306523.client;

import cn.autoforged.skyjudgement_1794306523.menu.LimitBreakMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 破限器界面：中间神器格 + 周围 8 个破限宝珠格 + 底部「破限」按钮。
 */
@OnlyIn(Dist.CLIENT)
public class ClientLimitBreakScreen extends AbstractContainerScreen<LimitBreakMenu> {
    /** 需求：用放大的破限器纹理作为界面背景。 */
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "skyjudgement", "textures/item/limit_break_trigger.png");
    private static final int BACKGROUND_SIZE = 384;

    public ClientLimitBreakScreen(LimitBreakMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 196;
        this.titleLabelY = 4;
        this.inventoryLabelY = 102;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.skyjudgement.limit_break"),
                        button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0))
                .bounds(this.leftPos + 58, this.topPos + 86, 60, 18)
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth,
                this.topPos + this.imageHeight, 0xFF1A1A1A);
        // 把 384×384 的破限器纹理拉伸铺满整个界面作为背景，再在其上绘制槽位。
        guiGraphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0.0F, 0.0F,
                this.imageWidth, this.imageHeight, BACKGROUND_SIZE, BACKGROUND_SIZE);
        for (Slot slot : this.menu.slots) {
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;
            guiGraphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
            guiGraphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                0xFFFFFF, false);
    }
}

package cn.autoforged.skyjudgement_1794306523.item;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import cn.autoforged.skyjudgement_1794306523.menu.LimitBreakMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 破限器。右键打开破限界面：中间放本模组神器，周围 8 格放破限宝珠，
 * 底部按钮显示「破限」（Limit Break），按 E / ESC 返回。
 *
 * <p>需求中「破限器显示未完成」按物品提示显示「未完成」处理（功能尚未定义具体效果）。</p>
 */
public class LimitBreakTriggerItem extends Item {
    public LimitBreakTriggerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new LimitBreakMenu(id, inventory),
                    Component.translatable("container." + SkyJudgementMod.MOD_ID + ".limit_break")));
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(
                "item." + SkyJudgementMod.MOD_ID + ".limit_break_trigger.desc"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}

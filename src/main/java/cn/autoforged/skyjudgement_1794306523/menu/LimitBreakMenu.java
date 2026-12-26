package cn.autoforged.skyjudgement_1794306523.menu;

import cn.autoforged.skyjudgement_1794306523.ability.LimitBreakCutsceneManager;
import cn.autoforged.skyjudgement_1794306523.registry.ModItems;
import cn.autoforged.skyjudgement_1794306523.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 破限器界面：容器 9 格，索引 0 为中心神器格，1~8 为环绕的破限宝珠格。
 * 关闭界面时把容器里的物品归还玩家，避免物品丢失。
 */
public class LimitBreakMenu extends AbstractContainerMenu {
    public static final int CENTER_SLOT = 0;
    public static final int ORB_SLOTS = 8;
    public static final int CONTAINER_SIZE = 1 + ORB_SLOTS;

    private static final int GRID_X = 55;
    private static final int GRID_Y = 14;
    private static final int CELL = 24;
    private static final int CENTER_X = GRID_X + CELL;
    private static final int CENTER_Y = GRID_Y + CELL;

    /** 3×3 网格里除中心外的 8 个位置（相对界面左上角）。 */
    private static final int[][] ORB_POSITIONS = {
            {GRID_X, GRID_Y}, {GRID_X + CELL, GRID_Y}, {GRID_X + CELL * 2, GRID_Y},
            {GRID_X, GRID_Y + CELL}, {GRID_X + CELL * 2, GRID_Y + CELL},
            {GRID_X, GRID_Y + CELL * 2}, {GRID_X + CELL, GRID_Y + CELL * 2}, {GRID_X + CELL * 2, GRID_Y + CELL * 2}
    };

    private final Container container;

    /** 客户端构造：由 MenuType 的 container factory 调用。 */
    public LimitBreakMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CONTAINER_SIZE));
    }

    /** 服务端构造：新建一个临时容器承载界面物品。 */
    public LimitBreakMenu(int id, Inventory inventory, Container container) {
        super(ModMenus.LIMIT_BREAK.get(), id);
        this.container = container;
        container.startOpen(inventory.player);

        this.addSlot(new Slot(container, CENTER_SLOT, CENTER_X, CENTER_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isArtifact(stack);
            }
        });

        for (int i = 0; i < ORB_SLOTS; i++) {
            int[] pos = ORB_POSITIONS[i];
            this.addSlot(new Slot(container, i + 1, pos[0], pos[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.LIMIT_BREAK_PREAL.get());
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 112 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 170));
        }
    }

    public static boolean isArtifact(ItemStack stack) {
        return stack.is(ModItems.ARROGANT_SICKLE.get())
                || stack.is(ModItems.FURY_BROKEN_SWORD.get())
                || stack.is(ModItems.LAZYNESS_SPEAR.get())
                || stack.is(ModItems.LUST_BOWL.get());
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0) {
            return false;
        }
        ItemStack center = this.container.getItem(CENTER_SLOT);
        if (!isArtifact(center)) {
            return false;
        }
        ItemStack artifact = center.copy();

        // 需求：周围凑满 8 颗破限宝珠时一次性消耗 8 颗宝珠破限（武器保留）；
        // 否则（宝珠不足 8 颗）退回消耗武器本身破限。
        if (countOrbs() >= ORB_SLOTS) {
            consumeOrbs(ORB_SLOTS);
        } else {
            this.container.setItem(CENTER_SLOT, ItemStack.EMPTY);
        }

        player.closeContainer();
        if (player instanceof ServerPlayer serverPlayer
                && artifact.is(ModItems.ARROGANT_SICKLE.get())) {
            // 需求：傲慢之镰破限后进入演出动画。
            LimitBreakCutsceneManager.start(serverPlayer, artifact);
        }
        return true;
    }

    /** 统计 8 个环绕格中破限宝珠的总数量（一叠多颗也算）。 */
    private int countOrbs() {
        int total = 0;
        for (int i = 0; i < ORB_SLOTS; i++) {
            ItemStack stack = this.container.getItem(i + 1);
            if (stack.is(ModItems.LIMIT_BREAK_PREAL.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** 从环绕格中扣除指定数量的破限宝珠。 */
    private void consumeOrbs(int amount) {
        int remaining = amount;
        for (int i = 0; i < ORB_SLOTS && remaining > 0; i++) {
            ItemStack stack = this.container.getItem(i + 1);
            if (!stack.is(ModItems.LIMIT_BREAK_PREAL.get())) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
            if (stack.isEmpty()) {
                this.container.setItem(i + 1, ItemStack.EMPTY);
            }
        }
        this.container.setChanged();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < CONTAINER_SIZE) {
                if (!this.moveItemStackTo(stack, CONTAINER_SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, CONTAINER_SIZE, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) {
            return;
        }
        for (int i = 0; i < this.container.getContainerSize(); i++) {
            ItemStack stack = this.container.removeItemNoUpdate(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        this.container.setChanged();
    }
}

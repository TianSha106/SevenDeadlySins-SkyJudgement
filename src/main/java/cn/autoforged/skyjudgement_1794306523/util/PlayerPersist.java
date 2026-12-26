package cn.autoforged.skyjudgement_1794306523.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * 玩家持久数据工具。
 *
 * 原版在玩家死亡重生时只会复制 {@code PlayerPersisted} 子树
 * （见 ServerPlayer#restoreFrom），因此所有需要跨死亡保留的自定义数据
 * 都必须挂在这个子树下，否则死亡后会被清空。
 */
public final class PlayerPersist {
    private static final String ROOT = "PlayerPersisted";

    private PlayerPersist() {
    }

    public static CompoundTag root(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag root = data.getCompound(ROOT);
        // 确保子树存在并写回，避免首次写入时丢失。
        data.put(ROOT, root);
        return root;
    }
}

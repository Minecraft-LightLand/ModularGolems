package dev.xkmc.modulargolems.content.item.data;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.UUID;

/**
 * 傀儡组：同组物品共享 {@code groupId}，每件物品各有自己的 {@code itemId}。
 * <p>
 * {@code others} 只存"成员标识 + 名字 + 配置卡"的精简物品（{@link ItemStack#copyWithCount} 为 1），
 * 真正的召唤是拿玩家背包里那件实物，靠 {@code itemId} 匹配；不存其它成员的完整物品快照
 * （里面那一大坨 golem_entity 用不到）。
 */
public record GolemBond(UUID groupId, UUID itemId, ArrayList<ItemStack> others) {
}

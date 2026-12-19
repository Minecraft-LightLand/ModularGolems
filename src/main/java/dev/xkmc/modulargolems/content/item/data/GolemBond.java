package dev.xkmc.modulargolems.content.item.data;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * 傀儡组：同组物品共享 {@code groupId}，每件物品各有自己的 {@code itemId}。
 * <p>
 * {@code others} 只存"成员标识 + 名字 + 配置卡"的精简物品（{@link ItemStack#copyWithCount} 为 1），
 * 真正的召唤是拿玩家背包里那件实物，靠 {@code itemId} 匹配；不存其它成员的完整物品快照
 * （里面那一大坨 golem_entity 用不到）。
 * <p>
 * {@code rideOn} 记录这个成员骑在组内哪个成员的 {@code itemId} 上，用于保存并还原多层骑乘关系；
 * {@code null} 表示它是最底层坐骑。
 */
public record GolemBond(UUID groupId, UUID itemId, @Nullable UUID rideOn, ArrayList<ItemStack> others) {

	/** 兼容旧构造：无骑乘关系。 */
	public GolemBond(UUID groupId, UUID itemId, ArrayList<ItemStack> others) {
		this(groupId, itemId, null, others);
	}

}

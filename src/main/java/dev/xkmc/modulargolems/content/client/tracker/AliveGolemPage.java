package dev.xkmc.modulargolems.content.client.tracker;

import com.mojang.datafixers.util.Pair;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.TrackerGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class AliveGolemPage extends GolemInfoScreen {

	protected AliveGolemPage(Component title) {
		super(title);
	}

	@Override
	public List<Pair<UUID, GolemTracker.TrackedData>> getData() {
		return getData(e -> e.status == GolemTracker.Status.ALIVE);
	}

	/**
	 * 世界中的傀儡：进入界面时按与玩家的距离由近到远排序（只排一次）。
	 * 位置为空的记录（从未同步过坐标）排到最后。
	 */
	@Override
	protected List<Pair<UUID, GolemTracker.TrackedData>> orderData(List<Pair<UUID, GolemTracker.TrackedData>> list, Player player) {
		// 同维度的按距离由近到远；跨维度的（距离无意义）统一排到所有同维度之后。
		list.sort(Comparator
				.comparingInt((Pair<UUID, GolemTracker.TrackedData> e) -> sameDim(e.getSecond(), player) ? 0 : 1)
				.thenComparingDouble(e -> {
					var d = e.getSecond();
					return sameDim(d, player) && d.lastPos != null
							? (double) d.lastPos.distSqr(player.blockPosition()) : 0.0;
				}));
		return list;
	}

	private static boolean sameDim(GolemTracker.TrackedData d, Player player) {
		return d.lastDim != null && d.lastDim.equals(player.level().dimension().location());
	}

	@Override
	public void init() {
		super.init();
		new TabManager<>(this, new TrackerGroup(GolemTabRegistry.TRACKERS))
				.init(this::addRenderableWidget, GolemTabRegistry.TRACKER_ALIVE.get());
	}

}

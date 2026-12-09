package dev.xkmc.modulargolems.content.client.tracker;

import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;
import java.util.List;

public class TrackerInfo {

	public static Component getDesc(GolemTracker.TrackedData data) {
		float f = Mth.clamp(data.hp / data.mhp, 0f, 1f);
		int color = Mth.hsvToRgb(f / 3.0F, 1.0F, 0.5F);
		MutableComponent hc = Component.literal("" + Math.round(data.hp)).setStyle(Style.EMPTY.withColor(color));
		var hpText = hc.append(Component.literal("/" + Math.round(data.mhp))
				.withStyle(data.hp <= 0 ? ChatFormatting.DARK_RED : ChatFormatting.DARK_AQUA));
		return data.name == null ? hpText : Component.Serializer.fromJson(data.name).append(": ").append(hpText);
	}

	public static List<Component> getDetail(GolemTracker.TrackedData data, @Nullable UUID golemId, Player player, long time) {
		List<Component> ans = new ArrayList<>();
		if (data.name != null) ans.add(Component.Serializer.fromJson(data.name));
		if (data.status == GolemTracker.Status.RETRIEVED) {
			var ret = switch (data.target) {
				case DIMENSIONAL -> MGLangData.TRACKER_DIMENSIONAL.get();
				case ENDER -> MGLangData.TRACKER_ENDER.get();
				default -> MGLangData.TRACKER_INVENTORY.get();
			};
			ans.add(ret.withStyle(ChatFormatting.GRAY));
		} else {
			float f = Mth.clamp(data.hp / data.mhp, 0f, 1f);
			int color = Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
			MutableComponent hc = Component.literal("" + Math.round(data.hp)).setStyle(Style.EMPTY.withColor(color));
			ans.add(MGLangData.HEALTH.get(hc, Math.round(data.mhp)).withStyle(data.hp <= 0 ? ChatFormatting.RED : ChatFormatting.AQUA));
			if (data.hp > 0) {
				long diff = (time - data.timestamp) / 20;
				ans.add(diff < 2 ?
						MGLangData.TRACKER_PRESENT.get().withStyle(ChatFormatting.DARK_GREEN) :
						MGLangData.TRACKER_TIME.get().withStyle(ChatFormatting.RED));
			}
			boolean diffDim = !data.lastDim.equals(player.level().dimension().location());
			var p = data.lastPos;
			boolean tooFar = diffDim || p.distSqr(player.blockPosition()) > 128 * 128;
			ans.add(MGLangData.TRACKER_DIM.get(data.lastDim.toString()).withStyle(diffDim ? ChatFormatting.RED : ChatFormatting.GRAY));
			ans.add(MGLangData.TRACKER_POS.get(p.getX(), p.getY(), p.getZ()).withStyle(tooFar ? ChatFormatting.RED : ChatFormatting.GRAY));
			// 距离玩家（格），紧跟在位置下方；跨维度不显示具体距离。
			if (diffDim) {
				ans.add(MGLangData.TRACKER_DIST.get("???").withStyle(ChatFormatting.GRAY));
			} else {
				int distBlocks = (int) Math.round(Math.sqrt(p.distSqr(player.blockPosition())));
				ans.add(MGLangData.TRACKER_DIST.get(distBlocks).withStyle(ChatFormatting.GRAY));
			}
			appendRiders(ans, golemId, player);
			ans.add(getStatusDesc(data));
		}
		if (data.golemType != null) {
			var parts = data.golemType.values();
			if (data.materials.size() == parts.length) {
				for (int i = 0; i < parts.length; i++) {
					var id = data.materials.get(i);
					ans.add(parts[i].getDesc(Component.translatable("golem_material." + id.getNamespace() + "." + id.getPath()).withStyle(ChatFormatting.GOLD)));
				}
			}
		}
		return ans;
	}

	/**
	 * 骑乘关系：正在骑乘的坐骑、以及正在骑乘它的傀儡。
	 * <p>
	 * 骑乘关系只在「实体在客户端已加载」时才能读到 —— tracker 记录的是历史状态，
	 * 本身不含骑乘信息。所以在玩家周围 128 格内按 UUID 找实体，找不到就不显示。
	 */
	private static void appendRiders(List<Component> ans, @Nullable UUID golemId, Player player) {
		if (golemId == null) return;
		var list = player.level().getEntitiesOfClass(AbstractGolemEntity.class,
				player.getBoundingBox().inflate(128), e -> e.getUUID().equals(golemId));
		if (list.isEmpty()) return;
		var ge = list.get(0);
		var riders = new ArrayList<AbstractGolemEntity<?, ?>>();
		for (var p : ge.getPassengers()) {
			if (p instanceof AbstractGolemEntity<?, ?> r) riders.add(r);
		}
		if (!riders.isEmpty()) {
			ans.add(MGLangData.TRACKER_RIDDEN_BY.get().withStyle(ChatFormatting.GRAY));
			for (var r : riders) {
				ans.add(Component.literal(" - ").append(r.getDisplayName()).withStyle(ChatFormatting.GRAY));
			}
		}
		if (ge.getVehicle() instanceof AbstractGolemEntity<?, ?> v) {
			ans.add(MGLangData.TRACKER_RIDING.get(v.getDisplayName()).withStyle(ChatFormatting.GRAY));
		}
	}

	private static MutableComponent getStatusDesc(GolemTracker.TrackedData data) {
		return switch (data.status) {
			case ALIVE -> MGLangData.TRACKER_ALIVE.get().withStyle(ChatFormatting.GRAY);
			case RETRIEVED -> MGLangData.TRACKER_RETRIEVED.get().withStyle(ChatFormatting.GRAY);
			case OTHER_RETRIEVED -> data.cause == null ?
					MGLangData.TRACKER_RETRIEVED.get().withStyle(ChatFormatting.GRAY) :
					MGLangData.TRACKER_RETRIEVED_OTHER.get(Component.Serializer.fromJson(data.cause)).withStyle(ChatFormatting.GRAY);
			case DEATH -> data.cause == null ?
					MGLangData.TRACKER_DIED.get().withStyle(ChatFormatting.RED) :
					MGLangData.TRACKER_KILLED.get(Component.Serializer.fromJson(data.cause)).withStyle(ChatFormatting.RED);
			case DEATH_RECYCLE -> data.cause == null ?
					MGLangData.TRACKER_RECYCLE_DIED.get().withStyle(ChatFormatting.RED) :
					MGLangData.TRACKER_RECYCLE_KILLED.get(Component.Serializer.fromJson(data.cause)).withStyle(ChatFormatting.RED);
		};
	}

}

package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@SerialClass
public class GolemConfigEntry {

	public static GolemConfigEntry getDefault(UUID id, int color, Component name) {
		return new GolemConfigEntry(name).init(id, color);
	}

	public final SyncContainer sync = new SyncContainer();

	private UUID id;
	private int color;

	@SerialField
	private Component name;
	@SerialField
	public int defaultMode;
	@SerialField
	public boolean summonToPosition;
	@SerialField
	public boolean locked;
	/** 跟随距离；0 = 使用全局默认（MGConfig.startFollowRadius）。 */
	@SerialField
	public double followDistance;
	/** 回传距离；0 = 使用全局默认（MGConfig.maxWanderRadius）。 */
	@SerialField
	public double teleportDistance;
	/** 游荡半径；0 = 使用全局默认（MGConfig.stopWanderRadius）。 */
	@SerialField
	public double wanderRadius;
	/** 停止距离；0 = 使用默认 3 格。 */
	@SerialField
	public double stopDistance;

	@SerialField
	public PickupFilterConfig pickupFilter = new PickupFilterConfig();
	@SerialField
	public TargetFilterConfig targetFilter = new TargetFilterConfig();
	@SerialField
	public SquadConfig squadConfig = new SquadConfig();
	@SerialField
	public PathConfig pathConfig = new PathConfig();

	@Deprecated
	public GolemConfigEntry() {

	}

	private GolemConfigEntry(Component comp) {
		name = comp;
		targetFilter.initDefault();
	}

	public Component getDisplayName() {
		if (name == null) {
			name = Component.literal("Unnamed");
		}
		if (name.getStyle().getColor() == null) {
			// 配置卡名称默认继承物品名（无样式），这里按卡片颜色上色
			return name.copy().withStyle(Style.EMPTY.withColor(
					TextColor.fromRgb(DyeColor.byId(color).getTextColor())));
		}
		return name;
	}

	public GolemConfigEntry init(UUID id, int color) {
		this.id = id;
		this.color = color;
		return this;
	}

	public void heartBeat(ServerLevel level, ServerPlayer player) {
		if (sync.heartBeat(level, player.getUUID())) {
			ModularGolems.HANDLER.toClientPlayer(ConfigSyncToClient.of(this), player);
		}
	}

	public UUID getID() {
		return id;
	}

	public int getColor() {
		return color;
	}

	public void clientTick(Level level, boolean updated) {
		sync.clientTick(this, level, updated);
	}

	public void sync(Level level) {
		if (level instanceof ServerLevel sl) {
			sync.sendToAllTracking(sl, ConfigSyncToClient.of(this));
		} else {
			ModularGolems.HANDLER.toServer(ConfigUpdateToServer.of(level, this));
		}
	}

	public GolemConfigEntry copyFrom(@Nullable GolemConfigEntry entry) {
		if (entry != null)
			sync.clientReplace(entry.sync);
		return this;
	}

	public void setName(Component hoverName, ServerLevel level) {
		name = hoverName;
		sync(level);
	}

}

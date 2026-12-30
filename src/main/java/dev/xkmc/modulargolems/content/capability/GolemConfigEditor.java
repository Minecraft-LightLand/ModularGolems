package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.entity.mode.GolemMode;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.UUID;

public interface GolemConfigEditor {

	@OnlyIn(Dist.CLIENT)
	static GolemConfigEditor readable(UUID id, int color) {
		return new Readable(Proxy.getWorld(), id, color);
	}

	Level level();

	GolemConfigEntry entry();

	/**
	 * 当前生效的配置（只读）。傀儡自身配置按「跟随 / 独立」标记解析，跟随配置卡的项取配置卡的值；
	 * 配置卡自身的编辑器直接返回 {@link #entry()}。解析结果是临时副本，不能写回存储。
	 */
	default GolemConfigEntry view() {
		return entry();
	}

	/** 配置界面的标题不跟随配置卡颜色（傀儡面板 GolemStatusOverlay 仍然用 entry().getDisplayName() 上色）。 */
	default Component getDisplayName() {
		return entry().getRawDisplayName();
	}

	/** 当前生效的模式（跟随配置卡时取配置卡的值）。 */
	default GolemMode getDefaultMode() {
		return GolemModes.get(view().defaultMode);
	}

	default void setDefaultMode(GolemMode mode) {
		entry().defaultMode = mode.getID();
		sync();
	}

	default boolean summonToPosition() {
		return view().summonToPosition;
	}

	default void setSummonToPosition(boolean bool) {
		entry().summonToPosition = bool;
		sync();
	}

	default double getFollowDistance() {
		double raw = view().followDistance;
		return raw > 0 ? raw : MGConfig.COMMON.startFollowRadius.get();
	}

	default void setFollowDistance(double distance) {
		entry().followDistance = distance;
		sync();
	}

	default double getStopDistance() {
		double raw = view().stopDistance;
		return raw > 0 ? raw : 3;
	}

	default void setStopDistance(double distance) {
		entry().stopDistance = distance;
		sync();
	}

	default double getTeleportDistance() {
		double raw = view().teleportDistance;
		return raw > 0 ? raw : MGConfig.COMMON.maxWanderRadius.get();
	}

	default void setTeleportDistance(double distance) {
		entry().teleportDistance = distance;
		sync();
	}

	default double getWanderRadius() {
		double raw = view().wanderRadius;
		return raw > 0 ? raw : MGConfig.COMMON.stopWanderRadius.get();
	}

	default void setWanderRadius(double distance) {
		entry().wanderRadius = distance;
		sync();
	}

	default GolemKitingMode getKitingMode() {
		return GolemKitingMode.get(view().kitingMode);
	}

	default void setKitingMode(GolemKitingMode mode) {
		entry().kitingMode = mode.getId();
		sync();
	}

	default GolemScreenShakeMode getScreenShakeMode() {
		return GolemScreenShakeMode.get(view().screenShakeMode);
	}

	default void setScreenShakeMode(GolemScreenShakeMode mode) {
		entry().screenShakeMode = mode.getId();
		sync();
	}

	default GolemTargetingMode getTargetingMode() {
		return GolemTargetingMode.get(view().targetingMode);
	}

	default void setTargetingMode(GolemTargetingMode mode) {
		entry().targetingMode = mode.getId();
		sync();
	}

	default boolean locked() {
		return view().locked;
	}

	default void setLocked(boolean lock) {
		entry().locked = lock;
		sync();
	}

	default void sync() {
		entry().sync(level());
	}

	/** 点击配置标签页：打开对应配置界面（配置卡 → OpenConfigMenuToServer；傀儡自身配置会覆盖）。 */
	default void openConfigMenu(OpenConfigMenuToServer.Type type) {
		var entry = entry();
		ModularGolems.HANDLER.toServer(new OpenConfigMenuToServer(entry.getID(), entry.getColor(), type));
	}

	default PickupFilterEditor getFilter() {
		return new PickupFilterEditor(this);
	}

	default TargetFilterEditor target() {
		return new TargetFilterEditor(this);
	}

	default SquadEditor getSquad() {
		return new SquadEditor(this);
	}

	default PathEditor getPath() {
		return new PathEditor(this);
	}

	record Writable(Level level, GolemConfigEntry entry, boolean own) implements GolemConfigEditor {

		public Writable(Level level, GolemConfigEntry entry) {
			this(level, entry, false);
		}

		@Override
		public void sync() {
			if (own) entry.syncOwn(level);
			else entry.sync(level);
		}

	}

	record Readable(Level level, UUID id, int color) implements GolemConfigEditor {

		@Override
		public GolemConfigEntry entry() {
			var ans = GolemConfigStorage.get(level).getOrCreateStorage(id, color, MGLangData.LOADING.get());
			if (level.isClientSide()) ans.clientTick(level, false);
			return ans;
		}

	}

}

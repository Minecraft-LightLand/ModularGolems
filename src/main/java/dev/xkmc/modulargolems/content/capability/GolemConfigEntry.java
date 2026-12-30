package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.serialization.SerialClass;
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
	private Component nameComp;

	@SerialClass.SerialField
	protected String name;
	@SerialClass.SerialField
	public int defaultMode;
	@SerialClass.SerialField
	public boolean summonToPosition;
	@SerialClass.SerialField
	public boolean locked;
	/** 跟随距离；0 = 使用全局默认（MGConfig.startFollowRadius）。 */
	@SerialClass.SerialField
	public double followDistance;
	/** 回传距离；0 = 使用全局默认（MGConfig.maxWanderRadius）。 */
	@SerialClass.SerialField
	public double teleportDistance;
	/** 游荡半径；0 = 使用全局默认（MGConfig.stopWanderRadius）。 */
	@SerialClass.SerialField
	public double wanderRadius;
	/** 停止距离；0 = 使用默认 3 格。 */
	@SerialClass.SerialField
	public double stopDistance;
	/** 拉扯模式：{@link GolemKitingMode} 的序号。 */
	@SerialClass.SerialField
	public int kitingMode;
	/** 震动幅度：{@link GolemScreenShakeMode} 的序号。 */
	@SerialClass.SerialField
	public int screenShakeMode;
	/** 索敌模式：{@link GolemTargetingMode} 的序号。 */
	@SerialClass.SerialField
	public int targetingMode;
	/** 傀儡自身配置专用：按位记录被玩家改过的配置项；没改过的项跟随配置卡（无卡则回全局默认）。 */
	@SerialClass.SerialField
	public int ownOverrideMask;

	public static final int OV_DEFAULT_MODE = 1;
	public static final int OV_SUMMON_TO_POSITION = 1 << 1;
	public static final int OV_KITING_MODE = 1 << 2;
	public static final int OV_FOLLOW_DISTANCE = 1 << 3;
	public static final int OV_STOP_DISTANCE = 1 << 4;
	public static final int OV_TELEPORT_DISTANCE = 1 << 5;
	public static final int OV_WANDER_RADIUS = 1 << 6;
	public static final int OV_LOCKED = 1 << 7;
	public static final int OV_PICKUP_FILTER = 1 << 8;
	public static final int OV_TARGET_FILTER = 1 << 9;
	public static final int OV_SQUAD_CONFIG = 1 << 10;
	public static final int OV_PATH_CONFIG = 1 << 11;
	public static final int OV_SCREEN_SHAKE_MODE = 1 << 12;
	/** 攻击目标过滤：hostile 行独立配置。 */
	public static final int OV_TARGET_HOSTILE = 1 << 13;
	/** 攻击目标过滤：friendly 行独立配置。 */
	public static final int OV_TARGET_FRIENDLY = 1 << 14;
	public static final int OV_TARGETING_MODE = 1 << 15;

	@SerialClass.SerialField
	public PickupFilterConfig pickupFilter = new PickupFilterConfig();
	@SerialClass.SerialField
	public TargetFilterConfig targetFilter = new TargetFilterConfig();
	@SerialClass.SerialField
	public SquadConfig squadConfig = new SquadConfig();
	@SerialClass.SerialField
	public PathConfig pathConfig = new PathConfig();

	@Deprecated
	public GolemConfigEntry() {

	}

	private GolemConfigEntry(Component comp) {
		nameComp = comp;
		name = Component.Serializer.toJson(comp);
		targetFilter.initDefault();
	}

	public Component getDisplayName() {
		if (nameComp == null) {
			nameComp = Component.Serializer.fromJson(name);
		}
		if (nameComp == null) {
			nameComp = Component.literal("Unnamed");
		}
		if (nameComp.getStyle().getColor() == null) {
			// 配置卡名称默认继承物品名（无样式），这里按卡片颜色上色
			return nameComp.copy().withStyle(Style.EMPTY.withColor(
					TextColor.fromRgb(DyeColor.byId(color).getTextColor())));
		}
		return nameComp;
	}

	/** 原始名字（不按配置卡颜色上色）：配置界面标题用。 */
	public Component getRawDisplayName() {
		if (nameComp == null) {
			nameComp = Component.Serializer.fromJson(name);
		}
		return nameComp == null ? Component.literal("Unnamed") : nameComp;
	}

	public GolemConfigEntry init(UUID id, int color) {
		this.id = id;
		this.color = color;
		return this;
	}

	public boolean isOwnOverride(int bit) {
		return (ownOverrideMask & bit) != 0;
	}

	/**
	 * 攻击目标过滤的 hostile 行是否用自身配置。
	 * <p>
	 * 老存档只有 {@link #OV_TARGET_FILTER}（整页都改过），那时两行都算独立配置；
	 * 现在改成按行记录，老标记在重置某一行时会被拆成按行标记。
	 */
	public static boolean isTargetHostileOwn(int mask) {
		return (mask & (OV_TARGET_FILTER | OV_TARGET_HOSTILE)) != 0;
	}

	/** 攻击目标过滤的 friendly 行是否用自身配置。 */
	public static boolean isTargetFriendlyOwn(int mask) {
		return (mask & (OV_TARGET_FILTER | OV_TARGET_FRIENDLY)) != 0;
	}

	/**
	 * 按「跟随 / 独立」标记解析出当前生效的配置，<b>不修改任何一方</b>。
	 * <p>
	 * 标记置位（独立配置）的项取 {@code own} 自己的值，未置位（跟随配置卡）的项取 {@code fallback}
	 * （配置卡，没有配置卡则是全局默认）。
	 * 过滤器 / 路线按引用取（调用方只读），因此解析结果不能被写回存储——
	 * 要改配置必须改 {@code own} 或配置卡本身。
	 * <p>
	 * <b>只读约定</b>：{@link #defaultFallback()} 是个全服共享的静态单例，它的过滤器列表被所有
	 * 「没绑配置卡」的傀儡按引用取到。所以解析结果里的过滤器<b>只能读</b>：
	 * 任何写入都必须落到 {@code own}（{@code editor().entry()}）或配置卡本身，
	 * 绝不能写 {@code view()} / {@code resolve()} 的返回值，否则会污染全局默认值或配置卡。
	 *
	 * @param own      傀儡自身配置（只读）
	 * @param fallback 配置卡或全局默认（只读）
	 */
	public static GolemConfigEntry resolve(GolemConfigEntry own, GolemConfigEntry fallback) {
		GolemConfigEntry ans = new GolemConfigEntry();
		ans.name = own.name;
		ans.nameComp = own.nameComp;
		int m = own.ownOverrideMask;
		ans.ownOverrideMask = m;
		ans.defaultMode = (m & OV_DEFAULT_MODE) != 0 ? own.defaultMode : fallback.defaultMode;
		ans.summonToPosition = (m & OV_SUMMON_TO_POSITION) != 0 ? own.summonToPosition : fallback.summonToPosition;
		ans.kitingMode = (m & OV_KITING_MODE) != 0 ? own.kitingMode : fallback.kitingMode;
		ans.screenShakeMode = (m & OV_SCREEN_SHAKE_MODE) != 0 ? own.screenShakeMode : fallback.screenShakeMode;
		ans.targetingMode = (m & OV_TARGETING_MODE) != 0 ? own.targetingMode : fallback.targetingMode;
		ans.followDistance = (m & OV_FOLLOW_DISTANCE) != 0 ? own.followDistance : fallback.followDistance;
		ans.stopDistance = (m & OV_STOP_DISTANCE) != 0 ? own.stopDistance : fallback.stopDistance;
		ans.teleportDistance = (m & OV_TELEPORT_DISTANCE) != 0 ? own.teleportDistance : fallback.teleportDistance;
		ans.wanderRadius = (m & OV_WANDER_RADIUS) != 0 ? own.wanderRadius : fallback.wanderRadius;
		ans.locked = (m & OV_LOCKED) != 0 ? own.locked : fallback.locked;
		ans.pickupFilter = (m & OV_PICKUP_FILTER) != 0 ? own.pickupFilter : fallback.pickupFilter;
		ans.pathConfig = (m & OV_PATH_CONFIG) != 0 ? own.pathConfig : fallback.pathConfig;
		// 攻击目标过滤按行记录：一行独立、另一行跟随时要拼一份出来
		boolean hostileOwn = isTargetHostileOwn(m);
		boolean friendlyOwn = isTargetFriendlyOwn(m);
		if (hostileOwn && friendlyOwn) {
			ans.targetFilter = own.targetFilter;
		} else if (!hostileOwn && !friendlyOwn) {
			ans.targetFilter = fallback.targetFilter;
		} else {
			var target = new TargetFilterConfig();
			target.hostileTo.addAll(hostileOwn ? own.targetFilter.hostileTo : fallback.targetFilter.hostileTo);
			target.friendlyTo.addAll(friendlyOwn ? own.targetFilter.friendlyTo : fallback.targetFilter.friendlyTo);
			ans.targetFilter = target;
		}
		// 编队配置不参与「跟随 / 独立」：自身配置存在时恒用自身的
		ans.squadConfig = own.squadConfig;
		return ans.init(own.getID(), own.getColor());
	}

	/**
	 * 热路径专用：同一 tick 内复用同一份解析结果。
	 * <p>
	 * {@link #resolve} 每次调用都要新建一个 entry，而 AI 侧（索敌 / 拾取 / 跟随 / 拉扯）每 tick
	 * 都会调好几次 {@code getConfigEntry}，多傀儡时这是实打实的每 tick 分配。
	 * <p>
	 * 缓存挂在 <b>own 实例自己</b> 上：配置一变（{@code setOwnConfig} 换了新对象）缓存自然就是空的，
	 * 不需要额外的作废逻辑。键里还带标记位、fallback 身份与游戏时间，兜住同一 tick 内的其它变化。
	 * <p>
	 * <b>只给实体侧（AI）用</b>：界面侧（{@code GolemOwnConfigEditor#view()}）必须每次现算，
	 * 否则界面会读到上一个 tick 的旧值（表现为「点一下没反应，要点第二下才生效」）。
	 *
	 * @param fallback 配置卡或全局默认
	 * @param gameTime 当前游戏时间（{@code level.getGameTime()}）
	 */
	@Nullable
	private GolemConfigEntry resolvedCache;
	@Nullable
	private GolemConfigEntry resolvedFallback;
	private int resolvedMask = Integer.MIN_VALUE;
	private long resolvedTime = Long.MIN_VALUE;

	public GolemConfigEntry resolveCached(GolemConfigEntry fallback, long gameTime) {
		var cache = resolvedCache;
		if (cache != null && resolvedFallback == fallback
				&& resolvedMask == ownOverrideMask && resolvedTime == gameTime) {
			return cache;
		}
		var ans = resolve(this, fallback);
		resolvedCache = ans;
		resolvedFallback = fallback;
		resolvedMask = ownOverrideMask;
		resolvedTime = gameTime;
		return ans;
	}

	/** 配置内容被原地修改后清掉解析缓存，避免同一 tick 内继续读到旧值。 */
	public void invalidateCache() {
		resolvedCache = null;
		resolvedFallback = null;
		resolvedMask = Integer.MIN_VALUE;
		resolvedTime = Long.MIN_VALUE;
	}

	/** 无配置卡时的全局默认 fallback。 */
	private static final GolemConfigEntry DEFAULT_FALLBACK = getDefault(new UUID(0, 0), 0, Component.empty());

	public static GolemConfigEntry defaultFallback() {
		return DEFAULT_FALLBACK;
	}

	public void heartBeat(ServerLevel level, ServerPlayer player) {
		heartBeat(level, player, false);
	}

	public void heartBeat(ServerLevel level, ServerPlayer player, boolean own) {
		if (sync.heartBeat(level, player.getUUID())) {
			sendToPlayer(player, own);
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
		sync(level, false);
	}

	/** 傀儡自身配置的同步（与配置卡存储分开）。 */
	public void syncOwn(Level level) {
		sync(level, true);
	}

	private void sync(Level level, boolean own) {
		if (level instanceof ServerLevel sl) {
			byte[] data = GolemConfigNetwork.encode(this);
			int total = GolemConfigNetwork.chunkCount(data);
			for (int i = 0; i < total; i++) {
				sync.sendToAllTracking(sl, new ConfigSyncToClient(id, color, own, i, total,
						GolemConfigNetwork.chunk(data, i)));
			}
		} else {
			if (!own) {
				clientTick(level, true);
				ConfigUpdateToServer.send(this);
			}
		}
	}

	public void sendToPlayer(ServerPlayer player, boolean own) {
		byte[] data = GolemConfigNetwork.encode(this);
		int total = GolemConfigNetwork.chunkCount(data);
		for (int i = 0; i < total; i++) {
			ModularGolems.HANDLER.toClientPlayer(new ConfigSyncToClient(id, color, own, i, total,
					GolemConfigNetwork.chunk(data, i)), player);
		}
	}

	public GolemConfigEntry copyFrom(@Nullable GolemConfigEntry entry) {
		if (entry != null)
			sync.clientReplace(entry.sync);
		return this;
	}

	public void setName(Component hoverName, ServerLevel level) {
		nameComp = hoverName;
		name = Component.Serializer.toJson(hoverName);
		sync(level);
	}

}

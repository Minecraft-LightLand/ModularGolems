package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.l2serial.serialization.codec.TagCodec;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.mode.GolemMode;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.OpenGolemConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.OpenItemGolemConfigMenuToServer;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 傀儡自身配置的编辑器（装备界面右侧的配置卡标签页）。
 * <p>
 * 编辑的对象始终是世界级存储中的傀儡自身配置；从未存在时是一份全跟随的空配置。
 * 每一项是否生效由 {@link GolemConfigEntry#ownOverrideMask} 决定：独立配置取 own 自己的值，
 * 跟随配置卡取配置卡的值。切换只翻标记位，<b>不会把配置卡的值写进 own</b>。
 */
public class GolemOwnConfigEditor implements GolemConfigEditor {

	private final AbstractGolemEntity<?, ?> golem;
	private final GolemConfigEntry entry;
	private final UUID entryId;
	/** 物品形态（背包物品打开的 dummy）时非 null：改动写回物品 NBT。 */
	@Nullable
	private final PlayerSlot<?> slot;
	/** 当前是否「傀儡配置优先」（自身配置已存在）。 */
	private boolean ownPriority;

	public GolemOwnConfigEditor(AbstractGolemEntity<?, ?> golem, GolemConfigEntry entry) {
		this(golem, entry, golem.hasOwnConfig(), null);
	}

	public GolemOwnConfigEditor(AbstractGolemEntity<?, ?> golem, GolemConfigEntry entry, boolean ownPriority) {
		this(golem, entry, ownPriority, null);
	}

	public GolemOwnConfigEditor(AbstractGolemEntity<?, ?> golem, GolemConfigEntry entry, boolean ownPriority, @Nullable PlayerSlot<?> slot) {
		this.golem = golem;
		this.entry = entry;
		this.entryId = entry.getID() != null ? entry.getID() : golem.getUUID();
		entry.init(entryId, 0);
		this.ownPriority = ownPriority;
		this.slot = slot;
	}

	@Nullable
	public PlayerSlot<?> slot() {
		return slot;
	}

	/**
	 * 物品形态时的源物品（给装备界面的装备 / 数值 / 饰品标签页用：物品界面没有实体，
	 * 这三个标签页需要带着物品本身与所在槽位才能重新定位）。
	 */
	@Nullable
	public ItemStack sourceStack() {
		return slot == null ? null : slot.getItem(Proxy.getClientPlayer());
	}

	/** 物品形态时的源物品（服务端用：Proxy 只能拿到客户端玩家）。 */
	@Nullable
	public ItemStack sourceStack(Player player) {
		return slot == null ? null : slot.getItem(player);
	}

	public boolean isOwnPriority() {
		return ownPriority;
	}

	/** 傀儡是否绑定了配置卡。 */
	public boolean hasCard() {
		return golem.getCardConfigEntry(null) != null;
	}

	/** 该配置项是否仍跟随配置卡（没被玩家改过）。 */
	public boolean isOverridden(int bit) {
		return entry().isOwnOverride(bit);
	}

	/** 掩码对应的配置项中是否有任意一项已改为独立配置（不再跟随配置卡）。 */
	public boolean anyOverridden(int mask) {
		return entry().isOwnOverride(mask);
	}

	/** 攻击目标过滤的某一行是否用自身配置（考虑老存档的整页标记）。 */
	public boolean isTargetRowOverridden(boolean hostile) {
		int m = entry().ownOverrideMask;
		return hostile ? GolemConfigEntry.isTargetHostileOwn(m) : GolemConfigEntry.isTargetFriendlyOwn(m);
	}

	public void setFollow(int bit) {
		entry().ownOverrideMask &= ~bit;
		sync();
	}

	/** 改了该配置项的内容 = 自动转为独立配置（不再跟随配置卡）。 */
	public void markOverride(int bit) {
		entry().ownOverrideMask |= bit;
	}

	/**
	 * 重置攻击目标过滤的某一行：回到「跟随配置卡 / 全局默认」。
	 * <p>
	 * 老存档的整页标记（{@link GolemConfigEntry#OV_TARGET_FILTER}）在这里拆成按行标记，
	 * 这样只重置一行、另一行仍保持独立配置。
	 */
	public void resetTargetRow(boolean hostile) {
		int m = entry().ownOverrideMask;
		if ((m & GolemConfigEntry.OV_TARGET_FILTER) != 0) {
			m &= ~GolemConfigEntry.OV_TARGET_FILTER;
			m |= hostile ? GolemConfigEntry.OV_TARGET_FRIENDLY : GolemConfigEntry.OV_TARGET_HOSTILE;
		}
		m &= hostile ? ~GolemConfigEntry.OV_TARGET_HOSTILE : ~GolemConfigEntry.OV_TARGET_FRIENDLY;
		entry().ownOverrideMask = m;
		sync();
	}

	@Override
	public void setDefaultMode(GolemMode mode) {
		entry().defaultMode = mode.getID();
		entry().ownOverrideMask |= GolemConfigEntry.OV_DEFAULT_MODE;
		sync();
	}

	@Override
	public void setSummonToPosition(boolean bool) {
		entry().summonToPosition = bool;
		entry().ownOverrideMask |= GolemConfigEntry.OV_SUMMON_TO_POSITION;
		sync();
	}

	@Override
	public void setKitingMode(GolemKitingMode mode) {
		entry().kitingMode = mode.getId();
		entry().ownOverrideMask |= GolemConfigEntry.OV_KITING_MODE;
		sync();
	}

	@Override
	public void setScreenShakeMode(GolemScreenShakeMode mode) {
		entry().screenShakeMode = mode.getId();
		entry().ownOverrideMask |= GolemConfigEntry.OV_SCREEN_SHAKE_MODE;
		sync();
	}

	@Override
	public void setTargetingMode(GolemTargetingMode mode) {
		entry().targetingMode = mode.getId();
		entry().ownOverrideMask |= GolemConfigEntry.OV_TARGETING_MODE;
		sync();
	}

	@Override
	public void setFollowDistance(double distance) {
		entry().followDistance = distance;
		entry().ownOverrideMask |= GolemConfigEntry.OV_FOLLOW_DISTANCE;
		sync();
	}

	@Override
	public void setStopDistance(double distance) {
		entry().stopDistance = distance;
		entry().ownOverrideMask |= GolemConfigEntry.OV_STOP_DISTANCE;
		sync();
	}

	@Override
	public void setTeleportDistance(double distance) {
		entry().teleportDistance = distance;
		entry().ownOverrideMask |= GolemConfigEntry.OV_TELEPORT_DISTANCE;
		sync();
	}

	@Override
	public void setWanderRadius(double distance) {
		entry().wanderRadius = distance;
		entry().ownOverrideMask |= GolemConfigEntry.OV_WANDER_RADIUS;
		sync();
	}

	/**
	 * 重置本页：这些配置项回到「跟随配置卡 / 全局默认」。
	 * 只清「跟随 / 独立」标记，own 里已存的值原样保留（以后再切回独立配置，旧值会回来）。
	 */
	public void resetBits(int mask) {
		entry().ownOverrideMask &= ~mask;
		sync();
	}

	/**
	 * 当前生效的配置（只读）：按「跟随 / 独立」标记解析出的临时结果。
	 * 跟随配置卡的项取配置卡的值，独立配置的项取 own 自己的值。
	 */
	@Override
	public GolemConfigEntry view() {
		var card = golem.getCardConfigEntry(null);
		return GolemConfigEntry.resolve(entry(), card != null ? card : GolemConfigEntry.defaultFallback());
	}

	public AbstractGolemEntity<?, ?> golem() {
		return golem;
	}

	/** 通用配置标签页在装备界面用的图标：该傀儡类型的成品傀儡（粘土样式）。 */
	public ItemStack getTabIcon() {
		@SuppressWarnings({"rawtypes", "unchecked"})
		GolemType<?, ?> type = GolemType.getGolemType((EntityType) golem.getType());
		@SuppressWarnings("unchecked")
		var holder = GolemType.getGolemHolder((GolemType) type);
		return holder.getDefaultInstance();
	}

	@Override
	public Level level() {
		return golem.level();
	}

	@Override
	public GolemConfigEntry entry() {
		var stored = GolemConfigStorage.get(level()).getOwnConfig(entryId);
		GolemConfigEntry ans = stored != null ? stored : entry;
		// 配置界面打开期间定期心跳，保持在服务端的同步名单内
		if (level().isClientSide()) ans.clientTick(level(), false);
		return ans;
	}

	/** 编辑的是「傀儡自身配置」：客户端把改动发回服务端；服务端写入世界级存储。 */
	@Override
	public void sync() {
		ownPriority = true;
		var cur = entry();
		if (level().isClientSide()) {
			if (slot != null) GolemOwnConfigItemUpdateToServer.send(slot, cur);
			else GolemOwnConfigUpdateToServer.send(golem.getId(), cur);
		} else {
			if (slot != null) {
				var stored = GolemConfigStorage.get(level()).getOrCreateOwnConfig(cur.getID(), cur.getRawDisplayName());
				copyInto(cur, stored);
				stored.init(cur.getID(), 0);
				stored.syncOwn(level());
			} else {
				golem.setOwnConfig(cur);
				var stored = golem.getOwnConfig();
				if (stored != null) stored.syncOwn(level());
			}
		}
	}

	@Override
	public void openConfigMenu(OpenConfigMenuToServer.Type type) {
		if (slot != null) ModularGolems.HANDLER.toServer(new OpenItemGolemConfigMenuToServer(slot, type));
		else ModularGolems.HANDLER.toServer(new OpenGolemConfigMenuToServer(golem.getId(), type));
	}

	/**
	 * 傀儡自身配置的一份可写副本（原始值，不含配置卡的任何内容）。
	 * ownConfig 不存在时给一份全跟随的空配置：所有项都走配置卡 / 全局默认，直到玩家把某项改成独立配置。
	 */
	public static GolemConfigEntry effectiveCopy(AbstractGolemEntity<?, ?> golem) {
		var own = golem.getOwnConfig();
		if (own != null) return copy(own);
		UUID id = golem.getOwnConfigId();
		return GolemConfigEntry.getDefault(id != null ? id : golem.getUUID(), 0, golem.getDisplayName());
	}

	public static GolemConfigEntry copy(GolemConfigEntry entry) {
		GolemConfigEntry ans = new GolemConfigEntry();
		copyInto(entry, ans);
		return ans;
	}

	/** 把一份配置完整复制到目标对象（包括 TagCodec 容易漏掉的嵌套 ItemStack 列表）。 */
	public static void copyInto(GolemConfigEntry from, GolemConfigEntry to) {
		if (from == to) {
			to.invalidateCache();
			return;
		}
		CompoundTag tag = TagCodec.toTag(new CompoundTag(), from);
		if (tag != null) TagCodec.fromTag(tag, GolemConfigEntry.class, to, e -> true);
		to.pickupFilter.filter.clear();
		to.pickupFilter.filter.addAll(from.pickupFilter.filter);
		to.pickupFilter.blacklist = from.pickupFilter.blacklist;
		to.pickupFilter.matchNBT = from.pickupFilter.matchNBT;
		to.targetFilter.hostileTo.clear();
		to.targetFilter.hostileTo.addAll(from.targetFilter.hostileTo);
		to.targetFilter.friendlyTo.clear();
		to.targetFilter.friendlyTo.addAll(from.targetFilter.friendlyTo);
		to.pathConfig.path.clear();
		to.pathConfig.path.addAll(from.pathConfig.path);
		to.squadConfig.setCaptainId(from.squadConfig.getCaptainId());
		to.squadConfig.setRadius(from.squadConfig.getRadius());
		to.init(from.getID(), from.getColor());
		to.invalidateCache();
	}

	public static GolemConfigEntry readTag(@Nullable CompoundTag tag) {
		GolemConfigEntry ans = new GolemConfigEntry();
		if (tag != null) TagCodec.fromTag(tag, GolemConfigEntry.class, ans, e -> true);
		return ans;
	}

	public static GolemConfigEntry readEntry(FriendlyByteBuf buf) {
		return readTag(buf.readNbt());
	}

	/** 读 GolemConfigMenuPvd 的 writeBuffer：item 模式读 slot，实体模式读 entity id。 */
	public static GolemOwnConfigEditor readFromNetwork(FriendlyByteBuf buf) {
		boolean item = buf.readBoolean();
		PlayerSlot<?> slot = null;
		AbstractGolemEntity<?, ?> golem;
		boolean own;
		UUID ownId;
		if (item) {
			slot = PlayerSlot.read(buf);
			own = buf.readBoolean();
			ownId = buf.readUUID();
			var player = Proxy.getClientPlayer();
			var stack = slot.getItem(player);
			golem = stack.getItem() instanceof GolemHolder<?, ?> holder ? holder.createDummy(stack, player.level()) : null;
			if (golem == null) return null;
			golem.setOwnConfigId(ownId);
			var stored = GolemConfigStorage.get(player.level()).getOwnConfig(ownId);
			var entry = stored != null ? stored : GolemConfigEntry.getDefault(ownId, 0, golem.getDisplayName());
			return new GolemOwnConfigEditor(golem, entry, own, slot);
		}
		int entity = buf.readInt();
		own = buf.readBoolean();
		ownId = buf.readUUID();
		golem = Proxy.getClientWorld() != null && Proxy.getClientWorld().getEntity(entity) instanceof AbstractGolemEntity<?, ?> e ? e : null;
		if (golem == null) return null;
		if (golem.getOwnConfigId() == null && own) golem.setOwnConfigId(ownId);
		var stored = GolemConfigStorage.get(golem.level()).getOwnConfig(ownId);
		var entry = stored != null ? stored : GolemConfigEntry.getDefault(ownId, 0, golem.getDisplayName());
		return new GolemOwnConfigEditor(golem, entry, own, null);
	}

	/** 物品形态：把 entry 写入世界级自身配置存储，物品只保存 UUID 引用。 */
	@Nullable
	public static GolemConfigEntry applyItemConfig(Player player, PlayerSlot<?> slot, @Nullable GolemConfigEntry entry) {
		ItemStack stack = slot.getItem(player);
		if (!(stack.getItem() instanceof GolemHolder<?, ?>)) return null;
		if (entry == null) return null;
		UUID id = GolemHolder.getOwnConfigId(stack);
		if (id == null) id = entry.getID();
		if (id == null) id = UUID.randomUUID();
		GolemHolder.setOwnConfigId(stack, id);
		entry.init(id, 0);
		var storage = GolemConfigStorage.get(player.level());
		var stored = storage.getOrCreateOwnConfig(id, entry.getRawDisplayName());
		copyInto(entry, stored);
		stored.init(id, 0);
		if (!player.level().isClientSide()) {
			player.inventoryMenu.broadcastChanges();
			player.containerMenu.broadcastChanges();
		}
		return stored;
	}

}

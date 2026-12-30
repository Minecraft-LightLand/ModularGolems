package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.UUID;

@SerialClass
public class GolemConfigStorage {

	public static Capability<GolemConfigStorage> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
	});

	private static ServerLevel LAST_LEVEL = null;
	private static GolemConfigStorage LAST_CACHE = null;

	public static GolemConfigStorage get(Level level) {
		if (level instanceof ServerLevel sl) {
			if (LAST_LEVEL == sl.getServer().overworld() && LAST_CACHE != null) {
				return LAST_CACHE;
			}
			LAST_LEVEL = sl.getServer().overworld();
			LAST_CACHE = LAST_LEVEL.getCapability(CAPABILITY).resolve().get();
			return LAST_CACHE;
		} else return getClientCache(level);
	}

	private static GolemConfigStorage CACHE = null;

	private static GolemConfigStorage getClientCache(Level level) {
		if (CACHE == null || CACHE.level != level) {
			CACHE = new GolemConfigStorage(level);
		}
		return CACHE;
	}

	public final Level level;

	@SerialClass.SerialField
	private final HashMap<UUID, GolemConfigEntry[]> storage = new HashMap<>();
	/**
	 * 傀儡自身配置：按傀儡/物品的配置 UUID 索引，与配置卡的 (UUID, 颜色) 存储分开。
	 * 傀儡实体与傀儡物品本身只保存这个 UUID，不再把整份配置写进实体 NBT。
	 */
	@SerialClass.SerialField
	private final HashMap<UUID, GolemConfigEntry> ownStorage = new HashMap<>();
	@SerialClass.SerialField
	private final HashMap<UUID, GolemTracker> tracker = new HashMap<>();

	public GolemConfigStorage(Level level) {
		this.level = level;
	}

	public GolemConfigEntry getOrCreateStorage(UUID id, int color, Component comp) {
		color = color & 15;
		GolemConfigEntry[] entries = storage.computeIfAbsent(id, k -> new GolemConfigEntry[16]);
		if (entries[color] == null) {
			entries[color] = GolemConfigEntry.getDefault(id, color, comp);
		}
		return entries[color].init(id, color);
	}

	public GolemConfigEntry getOrCreateOwnConfig(UUID id, Component comp) {
		return ownStorage.computeIfAbsent(id, k -> GolemConfigEntry.getDefault(id, 0, comp)).init(id, 0);
	}

	@Nullable
	public GolemConfigEntry getOwnConfig(UUID id) {
		var ans = ownStorage.get(id);
		if (ans != null) ans.init(id, 0);
		return ans;
	}

	public void replaceOwnConfig(GolemConfigEntry entry) {
		ownStorage.put(entry.getID(), entry.copyFrom(ownStorage.get(entry.getID())));
	}

	public void removeOwnConfig(UUID id) {
		ownStorage.remove(id);
	}

	public GolemTracker getTracker(UUID id) {
		return tracker.computeIfAbsent(id, k -> new GolemTracker());
	}

	@Nullable
	public GolemConfigEntry getStorage(UUID id, int color) {
		if (color < 0 || color > 15) return null;
		GolemConfigEntry[] entries = storage.computeIfAbsent(id, k -> new GolemConfigEntry[16]);
		var ans = entries[color];
		if (ans == null) return null;
		ans.init(id, color);
		return ans;
	}

	/** 只查询不创建，避免心跳等探测路径在 storage 里留下空数组。 */
	@Nullable
	public GolemConfigEntry getStorageIfPresent(UUID id, int color) {
		if (color < 0 || color > 15) return null;
		GolemConfigEntry[] entries = storage.get(id);
		if (entries == null) return null;
		var ans = entries[color];
		if (ans == null) return null;
		ans.init(id, color);
		return ans;
	}

	public void replaceStorage(GolemConfigEntry entry) {
		GolemConfigEntry[] entries = storage.computeIfAbsent(entry.getID(), k -> new GolemConfigEntry[16]);
		entries[entry.getColor()] = entry.copyFrom(entries[entry.getColor()]);
	}

	public void replaceTracker(UUID id, GolemTracker data) {
		tracker.put(id, data);
	}

	public void init() {

	}

	public static void register() {

	}

}

package dev.xkmc.modulargolems.content.network;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.modulargolems.init.loot.DropPartModifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 把服务端解析出的斩铁巨斧掉落定义同步到客户端，供 JEI 展示。
 * <p>
 * 改用同步而不是在客户端扫资源包：{@code loot_modifiers} 属于 {@code data/}，
 * 而客户端 {@code Minecraft.getResourceManager()} 只挂 {@code assets/}，扫不到数据包内容
 * （连本地存档也会得到空表）。服务端这边的 {@code LootModifierManager} 已经把全部
 * {@code loot_modifiers/*.json} 解析成对象，直接筛选出 {@link DropPartModifier} 发过来即可。
 */
@SerialClass
public class DropPartDataToClient extends SerialPacketBase {

	/**
	 * 客户端缓存：服务端同步过来的全部斩铁巨斧掉落定义。
	 */
	public static List<DropPartModifier> CACHE = new ArrayList<>();

	@SerialClass.SerialField
	public ArrayList<CompoundTag> list = new ArrayList<>();

	@Deprecated
	public DropPartDataToClient() {
	}

	public DropPartDataToClient(List<DropPartModifier> mods) {
		for (var e : mods) {
			var res = IGlobalLootModifier.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, e).result();
			if (res.isPresent() && res.get() instanceof CompoundTag ct) {
				list.add(ct);
			}
		}
	}

	@Override
	public void handle(NetworkEvent.Context context) {
		CACHE = new ArrayList<>();
		for (var ct : list) {
			var ans = IGlobalLootModifier.DIRECT_CODEC.decode(NbtOps.INSTANCE, ct).result();
			if (ans.isEmpty()) continue;
			if (ans.get().getFirst() instanceof DropPartModifier mod) {
				CACHE.add(mod);
			}
		}
	}

}

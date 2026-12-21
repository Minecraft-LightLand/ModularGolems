package dev.xkmc.modulargolems.content.network;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.modulargolems.init.loot.DropPartModifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * 把服务端解析出的斩铁巨斧掉落定义同步到客户端，供 JEI 展示。
 * <p>
 * 改用同步而不是在客户端扫资源包：{@code loot_modifiers} 属于 {@code data/}，
 * 而客户端 {@code Minecraft.getResourceManager()} 只挂 {@code assets/}，扫不到数据包内容
 * （连本地存档也会得到空表）。服务端这边的 {@code LootModifierManager} 已经把全部
 * {@code loot_modifiers/*.json} 解析成对象，筛出 {@link DropPartModifier} 发过来即可。
 * <p>
 * 只传 (entity, material) 两个 id，不走 {@code IGlobalLootModifier.DIRECT_CODEC}：
 * 那套 codec 里的 {@code entity_properties} 条件含 {@code EntityTypePredicate}
 * （{@code RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE)}），必须用带 registry 的
 * {@code RegistryOps}；用裸 {@code NbtOps} 编码会整体失败而 {@code result()} 把错误吞掉，
 * 表现为「服务端筛出 14 条、客户端收到 0 条」。JEI 只需要这两个 id，没必要传条件。
 */
public record DropPartDataToClient(ArrayList<CompoundTag> list) implements SerialPacketBase<DropPartDataToClient> {

	private static final String KEY_ENTITY = "entity";
	private static final String KEY_MATERIAL = "material";

	/** 客户端缓存：(生物, 材料)。 */
	public static List<Entry> CACHE = new ArrayList<>();

	public record Entry(ResourceLocation entity, ResourceLocation material) {
	}

	public static DropPartDataToClient of(List<DropPartModifier> mods) {
		ArrayList<CompoundTag> list = new ArrayList<>();
		for (var e : mods) {
			CompoundTag ct = new CompoundTag();
			ct.putString(KEY_ENTITY, e.entity().toString());
			ct.putString(KEY_MATERIAL, e.material().toString());
			list.add(ct);
		}
		return new DropPartDataToClient(list);
	}

	@Override
	public void handle(Player player) {
		List<Entry> ans = new ArrayList<>();
		for (var ct : list) {
			ResourceLocation entity = ResourceLocation.tryParse(ct.getString(KEY_ENTITY));
			ResourceLocation material = ResourceLocation.tryParse(ct.getString(KEY_MATERIAL));
			if (entity == null || material == null) continue;
			ans.add(new Entry(entity, material));
		}
		CACHE = ans;
	}

}

package dev.xkmc.modulargolems.content.recipe;

import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * 按当前材质配置生成部件熔炼配方，注入 {@link RecipeManager}。
 * <p>
 * 为什么必须运行时生成，而不是 datagen 写死、也不是一条通配配方：
 * <ul>
 * <li>datagen 写死：附属模组或数据包运行时新增的材质不会有配方。</li>
 * <li>一条通配配方：{@code getResultItem(RegistryAccess)} 拿不到当前输入，只能返回空，
 * JEI 会直接过滤掉、其他复用高炉配方的模组也取不到产物。</li>
 * </ul>
 * 按材质逐条生成能同时满足「自动兼容新材料」与「产物可被 JEI 读取」。
 * <p>
 * 两个触发点，缺一不可：
 * <ul>
 * <li>{@link #onDatapackSync}：{@code OnDatapackSyncEvent} 在构造
 * {@code ClientboundUpdateRecipesPacket} <b>之前</b>触发，这里注入的配方才能随包发给客户端，
 * JEI 也才看得到。少了它，服务端能烧、但客户端没有配方，JEI 不显示。</li>
 * <li>{@code ModularGolems#registerRegistrates} 挂的 {@code HANDLER.addAfterReloadListener}：
 * 在 l2library 把所有材质配置合并完成<b>之后</b>执行（字节码顺序：
 * listener_before → 合并配置 → listener_after），此时 {@link GolemMaterialConfig#get()}
 * 一定是本次 reload 的新值。</li>
 * </ul>
 * {@link #inject} 是幂等的，两处都调不会重复。
 * <p>
 * 不要改成 {@code AddReloadListenerEvent} 或 {@code TagsUpdatedEvent}：
 * 前者与材质配置监听器同批、顺序不保证，会读到上一次 reload 的旧配置，
 * 导致按新配置生成的配方与旧材质表错位（表现之一是 JEI 铁砧配方的材料栏显示屏障）；
 * 后者触发时 {@code ServerLifecycleHooks.getCurrentServer()} 还是 null。
 */
@EventBusSubscriber(modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class GolemPartRecipeInjector {

	private static final String SMELTING = "golem_part_smelting/";
	private static final String BLASTING = "golem_part_blasting/";

	private GolemPartRecipeInjector() {
	}

	/**
	 * 玩家加入 / 数据包同步时补一次注入。
	 * <p>
	 * {@code OnDatapackSyncEvent} 在 {@code PlayerList#reloadResources} 里、
	 * <b>构造 {@code ClientboundUpdateRecipesPacket} 之前</b>触发（字节码顺序：
	 * post(OnDatapackSyncEvent) → broadcastAll(tags) → new ClientboundUpdateRecipesPacket(...)），
	 * 所以这里注入的配方能随包发给客户端，JEI 也才看得到。
	 * <p>
	 * 只有 {@code addAfterReloadListener} 不够：那条路在数据包 reload 时跑，
	 * 首次进世界时客户端拿到的仍是注入前的配方表。
	 */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event) {
		inject();
	}

	/** 由 {@code ModularGolems#registerRegistrates} 在材质配置加载完成后回调。 */
	public static void inject() {
		var server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) return;
		if (GolemPart.LIST.isEmpty()) return;

		RecipeManager manager = server.getRecipeManager();
		GolemMaterialConfig config = GolemMaterialConfig.get();
		if (config == null) return;

		List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
		// 去掉上一轮注入的，避免 reload 后重复
		recipes.removeIf(e -> e.value() instanceof GolemPartSmeltingRecipe
				|| e.value() instanceof GolemPartSmeltingRecipe.Blasting);

		for (ResourceLocation mat : config.ingredients.keySet()) {
			ItemStack out = outputFor(config, mat);
			if (out.isEmpty()) continue;
			String name = mat.getNamespace() + "_" + mat.getPath();
			recipes.add(new RecipeHolder<>(ModularGolems.loc(SMELTING + name),
					new GolemPartSmeltingRecipe("",
							CookingBookCategory.MISC, GolemPartSmeltingRecipe.ingredientFor(mat),
							out, 0.1F, 200, mat)));
			recipes.add(new RecipeHolder<>(ModularGolems.loc(BLASTING + name),
					new GolemPartSmeltingRecipe.Blasting("",
							CookingBookCategory.MISC, GolemPartSmeltingRecipe.ingredientFor(mat),
							out, 0.1F, 100, mat)));
		}
		manager.replaceRecipes(recipes);
	}

	/** 某材质的代表产物：取该材质合成配方的第一个物品，与掉落材料的口径一致。 */
	private static ItemStack outputFor(GolemMaterialConfig config, ResourceLocation mat) {
		var items = config.getCraftIngredient(mat).getItems();
		if (items.length == 0) return ItemStack.EMPTY;
		ItemStack ans = items[0].copy();
		ans.setCount(1);
		if (ans.isEmpty() || ans.is(Items.BARRIER)) return ItemStack.EMPTY;
		return ans;
	}

}

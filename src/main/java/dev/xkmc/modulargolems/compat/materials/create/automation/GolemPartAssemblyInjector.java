package dev.xkmc.modulargolems.compat.materials.create.automation;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.xkmc.modulargolems.compat.materials.create.CreateDispatch;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * 按当前材质配置生成傀儡部件的 Create 序列装配配方，注入 {@link RecipeManager}。
 * <p>
 * 与 {@code GolemPartRecipeInjector}（熔炼配方）同一套路，理由也一样：
 * 材质表由 l2library 在运行时从数据包合并，附属模组可以随时新增材质，
 * datagen 时无法枚举完整集合。
 * <p>
 * 之所以能直接构造对象而不写 JSON：{@code SequencedAssemblyRecipeBuilder#build()}
 * 的字节码就是 {@code return this.recipe} —— 它内部一直在内存里拼对象，
 * 不经过序列化。所以 {@code build()} 拿到 {@link SequencedAssemblyRecipe} 后
 * 直接塞进 {@code RecipeManager#replaceRecipes} 即可。
 * <p>
 * 触发时机同熔炼配方，两个点缺一不可，原因见 {@code GolemPartRecipeInjector} 的注释。
 */
@EventBusSubscriber(modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class GolemPartAssemblyInjector {

	/** 注入配方的 ID 前缀，用于和 datagen 落盘的配方区分。 */
	private static final String INJECT_PREFIX = "inject_";

	private GolemPartAssemblyInjector() {
	}

	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event) {
		inject();
	}

	/** 由 {@code ModularGolems#registerRegistrates} 在材质配置加载完成后回调。 */
	public static void inject() {
		if (!ModList.get().isLoaded(CreateDispatch.MODID)) return;
		var server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) return;
		if (GolemPart.LIST.isEmpty()) return;
		GolemMaterialConfig config = GolemMaterialConfig.get();
		if (config == null) return;

		RecipeManager manager = server.getRecipeManager();
		List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
		// 去掉上一轮注入的，避免 reload 后重复。
		// 只删带 INJECT_PREFIX 的：datagen 落盘的那批（Create 自家材质）是同 namespace、
		// 同后缀，靠 namespace 区分不出来，删了它们就彻底没有配方了。
		recipes.removeIf(e -> e.value() instanceof SequencedAssemblyRecipe
				&& e.id().getNamespace().equals(ModularGolems.MODID)
				&& e.id().getPath().startsWith(INJECT_PREFIX));

		int added = 0;
		for (var part : GolemPart.LIST) {
			for (ResourceLocation mat : config.ingredients.keySet()) {
				var recipe = buildOne(part, mat);
				if (recipe == null) continue;
				recipes.add(recipe);
				added++;
			}
		}
		if (added == 0) return;
		manager.replaceRecipes(recipes);
	}

	/**
	 * 为「部件 × 材质」构造一条序列装配配方；该材质不适用时返回 null。
	 * <p>
	 * 跳过判据就是 {@link MGTagGen#SPECIAL_CRAFT} —— 与铁砧制作、装配台界面同一套语义：
	 * 「这个物品不能直接拿来当材料」。这些材质各有自己的产出路径（Create 的走 datagen、
	 * 匠魂的走 casting），不该再有序列装配配方。
	 */
	private static RecipeHolder<?> buildOne(GolemPart<?, ?> part, ResourceLocation mat) {
		var ing = config_ingredient(mat);
		if (ing == null) return null;
		if (isSpecialCraft(ing)) return null;
		var steps = CreateGolemRecipeGen.buildSteps(ing);
		// 1.21 的 SequencedAssemblyRecipeBuilder.build() 已直接返回 RecipeHolder<SequencedAssemblyRecipe>
		return CreateGolemRecipeGen.buildAssembly(part, part.count, mat, steps, INJECT_PREFIX).build();
	}

	/** 该材质的合成材料是否属于「不能直接当材料」的物品（与铁砧/装配台同一判据）。 */
	private static boolean isSpecialCraft(Ingredient ing) {
		for (var stack : ing.getItems()) {
			if (stack.is(MGTagGen.SPECIAL_CRAFT)) return true;
		}
		return false;
	}

	/** 该材质的合成材料；未定义时返回 null（表示这个材质不做序列装配）。 */
	private static Ingredient config_ingredient(ResourceLocation mat) {
		var config = GolemMaterialConfig.get();
		if (config == null) return null;
		var ing = config.getCraftIngredient(mat);
		return ing.isEmpty() ? null : ing;
	}

}

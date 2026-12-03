package dev.xkmc.modulargolems.content.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.PartialNBTIngredient;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 傀儡部件熔炼：任意「带指定材质 NBT 的傀儡部件」在熔炉 / 高炉里熔成该材质对应的物品。
 * <p>
 * 做法是「自定义 {@link RecipeSerializer}，但继承原版配方类」：继承 {@link SmeltingRecipe}
 * 之后 {@code getType()} 就是 {@code RecipeType.SMELTING}，熔炉能识别、JEI 自动归入原版
 * 熔炉分类、其他按 {@code RecipeType} 查询的模组也能直接用，不需要任何自定义 JEI 分类。
 * <p>
 * 配方实例由 {@link GolemPartRecipeInjector} 在数据包 reload 时按已加载的材质配置动态生成，
 * 因此附属模组或数据包新增材质会自动出现对应配方，无需重新 datagen。
 * <p>
 * 每个材质单独一条（而不是一条通配配方）：{@code getResultItem(RegistryAccess)} 拿不到
 * 当前输入，通配配方只能返回空 → JEI 会把这条直接过滤掉、其他复用高炉配方的模组也取不到
 * 产物。按材质分条后产物是具体物品，JEI 与第三方模组都能正常读取。
 */
public class GolemPartSmeltingRecipe extends SmeltingRecipe {

	/** 本条配方对应的材质 id。 */
	private final ResourceLocation material;

	public GolemPartSmeltingRecipe(ResourceLocation id, String group, CookingBookCategory category,
								   Ingredient ingredient, ItemStack result, float exp, int time,
								   ResourceLocation material) {
		super(id, group, category, ingredient, result, exp, time);
		this.material = material;
	}

	public ResourceLocation getMaterial() {
		return material;
	}

	/** 产物。序列化时直接写它，避免依赖 {@code getResultItem}。 */
	public ItemStack getResult() {
		return result;
	}

	private static CookingBookCategory readCategory(JsonObject json) {
		return CookingBookCategory.CODEC.byName(
				GsonHelper.getAsString(json, "category", (String) null), CookingBookCategory.MISC);
	}

	private static ItemStack readResult(JsonObject json) {
		var item = ForgeRegistries.ITEMS.getValue(
				new ResourceLocation(GsonHelper.getAsString(json, "result")));
		if (item == null) throw new JsonSyntaxException("Unknown item in result");
		return new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
	}

	/** 按材质拼出输入：全部傀儡部件 + {@code golem_material} NBT。 */
	public static Ingredient ingredientFor(ResourceLocation material) {
		CompoundTag nbt = new CompoundTag();
		nbt.putString(GolemPart.NBT_KEY, material.toString());
		return PartialNBTIngredient.of(nbt, GolemPart.LIST.toArray(new GolemPart[0]));
	}

	@Override
	public boolean matches(Container cont, Level level) {
		return getIngredients().get(0).test(cont.getItem(0));
	}

	@Override
	public ItemStack assemble(Container cont, RegistryAccess access) {
		return getResultItem(access).copy();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return GolemMiscs.PART_SMELTING.get();
	}

	/** 高炉版本：只换 {@code getType} 与 {@code getSerializer}，其余逻辑共用。 */
	public static class Blasting extends BlastingRecipe {

		private final ResourceLocation material;

		public Blasting(ResourceLocation id, String group, CookingBookCategory category,
						Ingredient ingredient, ItemStack result, float exp, int time,
						ResourceLocation material) {
			super(id, group, category, ingredient, result, exp, time);
			this.material = material;
		}

		public ResourceLocation getMaterial() {
			return material;
		}

		/** 产物。 */
		public ItemStack getResult() {
			return result;
		}

		@Override
		public boolean matches(Container cont, Level level) {
			return getIngredients().get(0).test(cont.getItem(0));
		}

		@Override
		public ItemStack assemble(Container cont, RegistryAccess access) {
			return getResultItem(access).copy();
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return GolemMiscs.PART_BLASTING.get();
		}

	}

	/** 熔炉版序列化器。配方由运行时生成，JSON 路径只为兼容数据包手写。 */
	public static class Serializer implements RecipeSerializer<GolemPartSmeltingRecipe> {

		@Override
		public GolemPartSmeltingRecipe fromJson(ResourceLocation id, JsonObject json) {
			ResourceLocation material = new ResourceLocation(GsonHelper.getAsString(json, "material"));
			return new GolemPartSmeltingRecipe(id,
					GsonHelper.getAsString(json, "group", ""),
					readCategory(json),
					ingredientFor(material),
					readResult(json),
					GsonHelper.getAsFloat(json, "experience", 0.1F),
					GsonHelper.getAsInt(json, "cookingtime", 200),
					material);
		}

		@Override
		public GolemPartSmeltingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
			ResourceLocation material = buf.readResourceLocation();
			return new GolemPartSmeltingRecipe(id, buf.readUtf(),
					buf.readEnum(CookingBookCategory.class),
					Ingredient.fromNetwork(buf), buf.readItem(),
					buf.readFloat(), buf.readVarInt(), material);
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, GolemPartSmeltingRecipe recipe) {
			buf.writeResourceLocation(recipe.getMaterial());
			buf.writeUtf(recipe.getGroup());
			buf.writeEnum(recipe.category());
			recipe.getIngredients().get(0).toNetwork(buf);
			buf.writeItem(recipe.getResult());
			buf.writeFloat(recipe.getExperience());
			buf.writeVarInt(recipe.getCookingTime());
		}

	}

	/** 高炉版序列化器，与熔炉版只差构造出的配方类。 */
	public static class BlastingSerializer implements RecipeSerializer<Blasting> {

		@Override
		public Blasting fromJson(ResourceLocation id, JsonObject json) {
			ResourceLocation material = new ResourceLocation(GsonHelper.getAsString(json, "material"));
			return new Blasting(id,
					GsonHelper.getAsString(json, "group", ""),
					readCategory(json),
					ingredientFor(material),
					readResult(json),
					GsonHelper.getAsFloat(json, "experience", 0.1F),
					GsonHelper.getAsInt(json, "cookingtime", 100),
					material);
		}

		@Override
		public Blasting fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
			ResourceLocation material = buf.readResourceLocation();
			return new Blasting(id, buf.readUtf(),
					buf.readEnum(CookingBookCategory.class),
					Ingredient.fromNetwork(buf), buf.readItem(),
					buf.readFloat(), buf.readVarInt(), material);
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, Blasting recipe) {
			buf.writeResourceLocation(recipe.getMaterial());
			buf.writeUtf(recipe.getGroup());
			buf.writeEnum(recipe.category());
			recipe.getIngredients().get(0).toNetwork(buf);
			buf.writeItem(recipe.getResult());
			buf.writeFloat(recipe.getExperience());
			buf.writeVarInt(recipe.getCookingTime());
		}

	}

}

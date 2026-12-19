package dev.xkmc.modulargolems.content.recipe;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.google.gson.JsonSyntaxException;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.jetbrains.annotations.Nullable;

/**
 * 傀儡部件熔炼：任意「带指定材质数据组件的傀儡部件」在熔炉 / 高炉里熔成该材质对应的物品。
 * <p>
 * 做法是「自定义 {@link RecipeSerializer}，但继承原版配方类」：继承 {@link SmeltingRecipe}
 * 之后 {@code getType()} 就是 {@code RecipeType.SMELTING}，熔炉能识别、JEI 自动归入原版
 * 熔炉分类、其他按 {@code RecipeType} 查询的模组也能直接用，不需要任何自定义 JEI 分类。
 * <p>
 * 配方实例由 {@link GolemPartRecipeInjector} 在数据包 reload 时按已加载的材质配置动态生成，
 * 因此附属模组或数据包新增材质会自动出现对应配方，无需重新 datagen。
 * <p>
 * 每个材质单独一条（而不是一条通配配方）：{@code getResultItem(HolderLookup.Provider)} 拿不到
 * 当前输入，通配配方只能返回空 → JEI 会把这条直接过滤掉、其他复用高炉配方的模组也取不到
 * 产物。按材质分条后产物是具体物品，JEI 与第三方模组都能正常读取。
 */
public class GolemPartSmeltingRecipe extends SmeltingRecipe {

	/** 本条配方对应的材质 id。 */
	private final ResourceLocation material;

	public GolemPartSmeltingRecipe(String group, CookingBookCategory category,
								   Ingredient ingredient, ItemStack result, float exp, int time,
								   ResourceLocation material) {
		super(group, category, ingredient, result, exp, time);
		this.material = material;
	}

	public ResourceLocation getMaterial() {
		return material;
	}

	/** 产物。序列化时直接写它，避免依赖 {@code getResultItem}。 */
	public ItemStack getResult() {
		return result;
	}

	public static CookingBookCategory readCategory(JsonObject json) {
		return CookingBookCategory.CODEC.byName(
				GsonHelper.getAsString(json, "category", (String) null), CookingBookCategory.MISC);
	}

	public static ItemStack readResult(JsonObject json) {
		var item = BuiltInRegistries.ITEM.get(
				ResourceLocation.parse(GsonHelper.getAsString(json, "result")));
		if (item == null) throw new JsonSyntaxException("Unknown item in result");
		return new ItemStack(item, GsonHelper.getAsInt(json, "count", 1));
	}

	public static ResourceLocation readMaterial(JsonObject json) {
		return ResourceLocation.parse(GsonHelper.getAsString(json, "material"));
	}

	public static ResourceLocation readMaterial(FriendlyByteBuf buf) {
		return buf.readResourceLocation();
	}

	/** 按材质拼出输入：全部傀儡部件 + {@code golem_material} 数据组件。 */
	public static Ingredient ingredientFor(ResourceLocation material) {
		return DataComponentIngredient.of(false, GolemItems.DC_PART_MAT.get(),
				material, GolemPart.LIST.toArray(new GolemPart[0]));
	}

	@Override
	public ItemStack assemble(net.minecraft.world.item.crafting.SingleRecipeInput input, HolderLookup.Provider access) {
		return getResultItem(access).copy();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return GolemMiscs.PART_SMELTING.get();
	}

	/** 高炉版本：只换 {@code getType} 与 {@code getSerializer}，其余逻辑共用。 */
	public static class Blasting extends BlastingRecipe {

		private final ResourceLocation material;

		public Blasting(String group, CookingBookCategory category,
						Ingredient ingredient, ItemStack result, float exp, int time,
						ResourceLocation material) {
			super(group, category, ingredient, result, exp, time);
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
		public ItemStack assemble(net.minecraft.world.item.crafting.SingleRecipeInput input, HolderLookup.Provider access) {
			return getResultItem(access).copy();
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return GolemMiscs.PART_BLASTING.get();
		}

	}


	/** 熔炉版序列化器。 */
	public static class Serializer implements RecipeSerializer<GolemPartSmeltingRecipe> {

		public static final MapCodec<GolemPartSmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.STRING.optionalFieldOf("group", "").forGetter(AbstractCookingRecipe::getGroup),
				CookingBookCategory.CODEC.fieldOf("category").orElse(CookingBookCategory.MISC).forGetter(AbstractCookingRecipe::category),
				Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.getIngredients().get(0)),
				ItemStack.STRICT_CODEC.fieldOf("result").forGetter(GolemPartSmeltingRecipe::getResult),
				Codec.FLOAT.fieldOf("experience").orElse(0.0F).forGetter(AbstractCookingRecipe::getExperience),
				Codec.INT.fieldOf("cookingtime").orElse(200).forGetter(AbstractCookingRecipe::getCookingTime),
				ResourceLocation.CODEC.fieldOf("material").forGetter(GolemPartSmeltingRecipe::getMaterial)
		).apply(i, GolemPartSmeltingRecipe::new));

		public static final StreamCodec<RegistryFriendlyByteBuf, GolemPartSmeltingRecipe> STREAM_CODEC =
				StreamCodec.of((buf, r) -> {
					buf.writeUtf(r.getGroup());
					buf.writeEnum(r.category());
					Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.getIngredients().get(0));
					ItemStack.STREAM_CODEC.encode(buf, r.getResult());
					buf.writeFloat(r.getExperience());
					buf.writeVarInt(r.getCookingTime());
					buf.writeResourceLocation(r.getMaterial());
				}, buf -> new GolemPartSmeltingRecipe(buf.readUtf(), buf.readEnum(CookingBookCategory.class),
						Ingredient.CONTENTS_STREAM_CODEC.decode(buf), ItemStack.STREAM_CODEC.decode(buf),
						buf.readFloat(), buf.readVarInt(), buf.readResourceLocation()));

		@Override
		public MapCodec<GolemPartSmeltingRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GolemPartSmeltingRecipe> streamCodec() {
			return STREAM_CODEC;
		}

	}

	/** 高炉版序列化器。 */
	public static class BlastingSerializer implements RecipeSerializer<GolemPartSmeltingRecipe.Blasting> {

		public static final MapCodec<GolemPartSmeltingRecipe.Blasting> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.STRING.optionalFieldOf("group", "").forGetter(AbstractCookingRecipe::getGroup),
				CookingBookCategory.CODEC.fieldOf("category").orElse(CookingBookCategory.MISC).forGetter(AbstractCookingRecipe::category),
				Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.getIngredients().get(0)),
				ItemStack.STRICT_CODEC.fieldOf("result").forGetter(GolemPartSmeltingRecipe.Blasting::getResult),
				Codec.FLOAT.fieldOf("experience").orElse(0.0F).forGetter(AbstractCookingRecipe::getExperience),
				Codec.INT.fieldOf("cookingtime").orElse(100).forGetter(AbstractCookingRecipe::getCookingTime),
				ResourceLocation.CODEC.fieldOf("material").forGetter(GolemPartSmeltingRecipe.Blasting::getMaterial)
		).apply(i, GolemPartSmeltingRecipe.Blasting::new));

		public static final StreamCodec<RegistryFriendlyByteBuf, GolemPartSmeltingRecipe.Blasting> STREAM_CODEC =
				StreamCodec.of((buf, r) -> {
					buf.writeUtf(r.getGroup());
					buf.writeEnum(r.category());
					Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.getIngredients().get(0));
					ItemStack.STREAM_CODEC.encode(buf, r.getResult());
					buf.writeFloat(r.getExperience());
					buf.writeVarInt(r.getCookingTime());
					buf.writeResourceLocation(r.getMaterial());
				}, buf -> new GolemPartSmeltingRecipe.Blasting(buf.readUtf(), buf.readEnum(CookingBookCategory.class),
						Ingredient.CONTENTS_STREAM_CODEC.decode(buf), ItemStack.STREAM_CODEC.decode(buf),
						buf.readFloat(), buf.readVarInt(), buf.readResourceLocation()));

		@Override
		public MapCodec<GolemPartSmeltingRecipe.Blasting> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GolemPartSmeltingRecipe.Blasting> streamCodec() {
			return STREAM_CODEC;
		}

	}

}

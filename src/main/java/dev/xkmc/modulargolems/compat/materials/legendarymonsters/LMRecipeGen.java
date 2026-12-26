package dev.xkmc.modulargolems.compat.materials.legendarymonsters;

import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2library.serial.recipe.ConditionalRecipeWrapper;
import dev.xkmc.modulargolems.init.data.RecipeGen;
import dev.xkmc.modulargolems.init.loot.MGGLMGen;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.miauczel.legendary_monsters.entity.ModEntities;
import net.miauczel.legendary_monsters.item.ModItems;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public class LMRecipeGen {

	public static void genRecipe(RegistrateRecipeProvider pvd) {

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.CLOUD_CUBE, 9)::unlockedBy,
						ModItems.AIR_RUNE.get())
				.pattern("RIR").pattern("IXI").pattern("RIR")
				.define('I', GolemItems.GOLEM_TEMPLATE)
				.define('R', ModItems.CLOUD_ROD.get())
				.define('X', Ingredient.of(ModItems.AIR_RUNE.get(), ModItems.ATMOSPHERIC_BOOTS.get()))
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.ANNIHILATION_CUBE, 9)::unlockedBy,
						ModItems.PORTAL_SHARD.get())
				.pattern("RIR").pattern("GXG").pattern("RIR")
				.define('X', GolemItems.GOLEM_TEMPLATE)
				.define('R', ModItems.ENDIRITIUM_GEM.get())
				.define('I', ModItems.PORTAL_SHARD.get())
				.define('G', ModItems.EYE_CRYSTAL.get())
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.POSESSED_SOUL_CUBE, 9)::unlockedBy,
						ModItems.CORRUPTED_SOUL.get())
				.pattern("RIR").pattern("IXI").pattern("RIR")
				.define('I', GolemItems.GOLEM_TEMPLATE)
				.define('R', ModItems.METAL_DEBRIS.get())
				.define('X', ModItems.CORRUPTED_SOUL.get())
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.UPGRADE_ANNIHILATION_BOMB.get())::unlockedBy,
						ModItems.BOTTLE_OF_ANNIHILATION.get())
				.pattern(" X ").pattern("ROR").pattern(" R ")
				.define('R', ModItems.PORTAL_SHARD.get())
				.define('X', ModItems.BOTTLE_OF_ANNIHILATION.get())
				.define('O', GolemItems.EMPTY_UPGRADE)
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.UPGRADE_THUNDER.get())::unlockedBy,
						ModItems.AIR_RUNE.get())
				.pattern(" X ").pattern("ROR").pattern(" R ")
				.define('R', ModItems.CLOUD_ROD.get())
				.define('X', ModItems.AIR_RUNE.get())
				.define('O', GolemItems.EMPTY_UPGRADE)
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.PALADIN_TEMPLATE.get())::unlockedBy,
						ModItems.CORRUPTED_SOUL.get())
				.pattern("MSM").pattern("STS").pattern("MSM")
				.define('M', ModItems.METAL_DEBRIS.get())
				.define('S', Items.SOUL_TORCH)
				.define('T', Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LMCompatRegistry.CLOUD_TEMPLATE.get())::unlockedBy,
						ModItems.AIR_RUNE.get())
				.pattern("RDR").pattern("DTD").pattern("RDR")
				.define('R', ModItems.CLOUD_ROD.get())
				.define('D', Items.DIAMOND)
				.define('T', Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID));

		armorSmithing(pvd, Ingredient.of(LMCompatRegistry.PALADIN_TEMPLATE.get()), Ingredient.of(ModItems.CORRUPTED_SOUL.get()),
				LMCompatRegistry.PALADIN_HELMET, LMCompatRegistry.PALADIN_CHESTPLATE, LMCompatRegistry.PALADIN_SHINGUARD);
		// 浮云盔甲材料沿用浮云立方的「大气符文 / 大气之靴」二选一
		armorSmithing(pvd, Ingredient.of(LMCompatRegistry.CLOUD_TEMPLATE.get()),
				Ingredient.of(ModItems.AIR_RUNE.get(), ModItems.ATMOSPHERIC_BOOTS.get()),
				LMCompatRegistry.CLOUD_HELMET, LMCompatRegistry.CLOUD_CHESTPLATE, LMCompatRegistry.CLOUD_SHINGUARD);
		// 湮灭盔甲改用本体「湮灭者升级」锻造模板作为模板
		armorSmithing(pvd, Ingredient.of(ModItems.ANNIHILATOR_UPGRADE_TEMPLATE.get()), Ingredient.of(ModItems.PORTAL_SHARD.get()),
				LMCompatRegistry.OBLITERATOR_HELMET, LMCompatRegistry.OBLITERATOR_CHESTPLATE, LMCompatRegistry.OBLITERATOR_SHINGUARD);
	}

	/**
	 * 三件套统一按「模板 + 基础傀儡护甲 + 材料」的锻造台配方生成。
	 */
	private static void armorSmithing(RegistrateRecipeProvider pvd,
			Ingredient template, Ingredient material,
			ItemEntry<? extends Item> helmet,
			ItemEntry<? extends Item> chestplate,
			ItemEntry<? extends Item> shinguard) {
		addArmor(pvd, template, material, helmet, GolemItems.BARBARICFLAMEVANGUARD_HELMET.get());
		addArmor(pvd, template, material, chestplate, GolemItems.BARBARICFLAMEVANGUARD_CHESTPLATE.get());
		addArmor(pvd, template, material, shinguard, GolemItems.BARBARICFLAMEVANGUARD_SHINGUARD.get());
	}

	private static void addArmor(RegistrateRecipeProvider pvd,
			Ingredient template, Ingredient material,
			ItemEntry<? extends Item> result, Item base) {
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						template, Ingredient.of(base), material,
						RecipeCategory.COMBAT, result.get())::unlocks, base)
				.save(ConditionalRecipeWrapper.mod(pvd, LMDispatch.MODID), result.getId());
	}

	public static void genLootModifier(MGGLMGen pvd) {
		pvd.drop(LMDispatch.MODID, ModEntities.Ancient_Guardian.get(), "molten_metal");
		pvd.drop(LMDispatch.MODID, ModEntities.Cloud_golem.get(), "cloud");
		pvd.drop(LMDispatch.MODID, ModEntities.THE_OBLITERATOR.get(), "obliterator");
		pvd.drop(LMDispatch.MODID, ModEntities.Posessed_Paladin.get(), "paladin");
	}

}

package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.eeeab.eeeabsmobs.sever.init.ItemInit;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.l2library.serial.recipe.ConditionalRecipeWrapper;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorRegistry;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.RecipeGen;
import dev.xkmc.modulargolems.init.material.GolemWeaponType;
import dev.xkmc.modulargolems.init.material.VanillaGolemWeaponMaterial;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public class EEEABRecipeGen {

	public static void genRecipe(RegistrateRecipeProvider pvd) {

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EEEABCompatRegistry.REALM_CUBE, 9)::unlockedBy,
						ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.pattern("XXX").pattern("AAA").pattern("XXX")
				.define('A', ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.define('X', ItemInit.BOUNDARY_BRICK.get())
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EEEABCompatRegistry.REALM_CONSTRUCT, 9)::unlockedBy,
						ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.pattern("XXX").pattern("1A2").pattern("XXX")
				.define('1', ItemInit.GUARDIAN_CUBE.get())
				.define('2', ItemInit.CHAIN_GEAR.get())
				.define('A', ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.define('X', EEEABCompatRegistry.REALM_CUBE.get())
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID));

		var sawBase = GolemItems.METALGOLEM_WEAPON[GolemWeaponType.SWORD.ordinal()][VanillaGolemWeaponMaterial.NETHERITE.ordinal()].get();
		var axeBase = GolemItems.METALGOLEM_WEAPON[GolemWeaponType.AXE.ordinal()][VanillaGolemWeaponMaterial.NETHERITE.ordinal()].get();

		// 歼灭刃锯：复用 eeeabsmobs:chainsword 的合成图案，仅把下界合金剑换成 MG 下界合金傀儡大剑
		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, EEEABCompatRegistry.REALM_ANNIHILATION_SAW.get())::unlockedBy,
						ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.pattern(" BA").pattern("BGC").pattern("NC ")
				.define('A', ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.define('B', ItemInit.BOUNDARY_BRICK.get())
				.define('C', Items.CHAIN)
				.define('G', ItemInit.CHAIN_GEAR.get())
				.define('N', sawBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID));

		// 歼灭刃锯：锻造（遗物升级模板 + 下界合金傀儡大剑 + 链齿核心）
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						Ingredient.of(ItemInit.RELICRON_UPGRADE_SMITHING_TEMPLATE.get()),
						Ingredient.of(sawBase),
						Ingredient.of(ItemInit.CHAIN_GEAR.get()),
						RecipeCategory.COMBAT, EEEABCompatRegistry.REALM_ANNIHILATION_SAW.get())::unlocks,
						sawBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID), ModularGolems.loc("realm_annihilation_saw_smithing"));

		// 戍卫战斧：复用 eeeabsmobs:doombolt_battleaxe 的合成图案，仅把下界合金斧换成 MG 下界合金傀儡战斧
		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, EEEABCompatRegistry.REALM_WARDEN_AXE.get())::unlockedBy,
						ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.pattern(" BA").pattern("BGB").pattern("NB ")
				.define('A', ItemInit.ANCIENT_DRIVE_CRYSTAL.get())
				.define('B', ItemInit.BOUNDARY_BRICK.get())
				.define('G', ItemInit.GUARDIAN_CUBE.get())
				.define('N', axeBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID));

		// 戍卫战斧：锻造（遗物升级模板 + 下界合金傀儡战斧 + 守卫核心）
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						Ingredient.of(ItemInit.RELICRON_UPGRADE_SMITHING_TEMPLATE.get()),
						Ingredient.of(axeBase),
						Ingredient.of(ItemInit.GUARDIAN_CUBE.get()),
						RecipeCategory.COMBAT, EEEABCompatRegistry.REALM_WARDEN_AXE.get())::unlocks,
						axeBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID), ModularGolems.loc("realm_warden_axe_smithing"));

		// 界域盔甲三件套：锻造。模板复用戍卫战斧的遗物升级模板，材料二选一（链齿核心/守卫核心），
		// 基材取上位的蛮荒傀儡护甲（对应战斧用下界合金傀儡战斧作基材）。
		var realmHelmBase = GolemItems.BARBARICFLAMEVANGUARD_HELMET.get();
		var realmChestBase = GolemItems.BARBARICFLAMEVANGUARD_CHESTPLATE.get();
		var realmShinBase = GolemItems.BARBARICFLAMEVANGUARD_SHINGUARD.get();
		// 材料二选一：链齿核心或守卫核心（同远古金属套装的二选一写法）。
		Ingredient realmMaterial = Ingredient.of(ItemInit.CHAIN_GEAR.get(), ItemInit.GUARDIAN_CUBE.get());
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						Ingredient.of(ItemInit.RELICRON_UPGRADE_SMITHING_TEMPLATE.get()),
						Ingredient.of(realmHelmBase),
						realmMaterial,
						RecipeCategory.COMBAT, RealmArmorRegistry.REALM_HELMET.get())::unlocks,
						realmHelmBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID), ModularGolems.loc("realm_helmet_smithing"));
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						Ingredient.of(ItemInit.RELICRON_UPGRADE_SMITHING_TEMPLATE.get()),
						Ingredient.of(realmChestBase),
						realmMaterial,
						RecipeCategory.COMBAT, RealmArmorRegistry.REALM_CHESTPLATE.get())::unlocks,
						realmChestBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID), ModularGolems.loc("realm_chestplate_smithing"));
		RecipeGen.unlock(pvd, SmithingTransformRecipeBuilder.smithing(
						Ingredient.of(ItemInit.RELICRON_UPGRADE_SMITHING_TEMPLATE.get()),
						Ingredient.of(realmShinBase),
						realmMaterial,
						RecipeCategory.COMBAT, RealmArmorRegistry.REALM_SHINGUARD.get())::unlocks,
						realmShinBase)
				.save(ConditionalRecipeWrapper.mod(pvd, EEEABDispatch.MODID), ModularGolems.loc("realm_shinguard_smithing"));
	}

}

package dev.xkmc.modulargolems.compat.materials.cataclysm;

import com.github.L_Ender.cataclysm.init.ModEntities;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import dev.xkmc.mob_weapon_api.integration.cataclysm.WeaponStates;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.IgnisArmorItem;
import dev.xkmc.modulargolems.compat.materials.common.ModDispatch;
import dev.xkmc.modulargolems.content.entity.common.GolemFormAppearance;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.loot.MGGLMGen;
import net.minecraft.data.DataGenerator;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;

public class CataDispatch extends ModDispatch {

	public static final String MODID = "cataclysm";

	public CataDispatch() {
		super(() -> CataClient::new);
		CataCompatRegistry.register();
		// 冲锋伤害的灾变护甲加成（怪物胸甲）：注册到冲锋基类的可选钩子，
		// 各冲锋技能只调 chargeDamageMult，不再直接引用 CataArmorHelper。
		ChargeHelper.registerChargeDamageBonus(golem ->
				CataArmorHelper.monstrosityChest(golem) ? MGConfig.COMMON.monstrosityChargeBonus.get().floatValue() : 0F);
		MinecraftForge.EVENT_BUS.register(CataEventHandler.class);
		// 把腾炎（ignis）状态判定交给 mob_weapon_api：炎葬法阵的蓝焰形态等需要它
		// 注意用 visualFinal 而不是 ignisBlue：外观模式（初始/最终/跟随血量）会影响技能特效配色，
		// 其它 ignis 技能全都走 visualFinal，这里若直接用真实判定，切成「最终形态」时武器特效不会跟着变蓝。
		WeaponStates.setIgnisBlue(
				e -> GolemFormAppearance.visualFinal(
						e, CataDispatch.ignisBlue(e), CataArmorHelper.TWO_THIRDS));
		// 调试：记录灾变 Boss 每次切换 attackState（用于识别招式）
		MinecraftForge.EVENT_BUS.addListener(CataBossDebug::onLivingTick);
	}

	public void genLang(RegistrateLangProvider pvd) {
		pvd.add("golem_material." + MODID + ".ignitium", "Ignitium");
		pvd.add("golem_material." + MODID + ".witherite", "Witherite");
		pvd.add("golem_material." + MODID + ".cursium", "Cursium");
		pvd.add("golem_material." + MODID + ".storm", "Storm");
		pvd.add("golem_material." + MODID + ".ender_guardian", "Ender Guardian");
		pvd.add("golem_material." + MODID + ".ancient_metal", "Ancient Metal");
	}

	@Override
	public void genRecipe(RegistrateRecipeProvider pvd) {
		CataRecipGen.genRecipe(pvd);
	}

	@Override
	public ConfigDataProvider getDataGen(DataGenerator gen) {
		return new CataConfigGen(gen);
	}

	@Override
	public void genLootModifier(MGGLMGen pvd) {
		pvd.drop(MODID, ModEntities.IGNIS.get(), "ignitium");
		pvd.drop(MODID, ModEntities.THE_HARBINGER.get(), "witherite");
		pvd.drop(MODID, ModEntities.MALEDICTUS.get(), "cursium");
		pvd.drop(ModularGolems.MODID, ModEntities.NETHERITE_MONSTROSITY.get(), "netherite");
		pvd.drop(MODID, ModEntities.ENDER_GUARDIAN.get(), "ender_guardian");
		pvd.drop(MODID, ModEntities.SCYLLA.get(), "storm");
		pvd.drop(MODID, ModEntities.ANCIENT_REMNANT.get(), "ancient_metal");
	}

	/**
	 * Whether the golem is in Ignis' soul form: at or below 2/3 health, or wearing the ignitium chestplate
	 * (which pins it there). Shares the same threshold as every other ignis skill.
	 */
	public static boolean ignisBlue(LivingEntity e) {
		return e.getHealth() <= e.getMaxHealth() * 2f / 3f
				|| e.getItemBySlot(EquipmentSlot.CHEST).is(CataCompatRegistry.IGNIS_CHESTPLATE.get());
	}

	public static void stackBlazingBrand(LivingEntity golem, LivingEntity target, float dmg, int min) {
		if (golem.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof IgnisArmorItem) min++;
		if (golem.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof IgnisArmorItem) min++;
		if (golem.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof IgnisArmorItem) min++;
		GolemCataProxy.stackBlazingBrand(golem, target, dmg, min);
	}

}

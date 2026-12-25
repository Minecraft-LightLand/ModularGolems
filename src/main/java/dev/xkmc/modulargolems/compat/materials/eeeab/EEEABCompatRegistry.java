package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.tterrag.registrate.util.entry.EntityEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.modulargolems.compat.materials.eeeab.annihilator.AnnihilatorLaserModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.item.RealmAnnihilationSaw;
import dev.xkmc.modulargolems.compat.materials.eeeab.item.RealmWardenAxe;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.AnnihilationMissileModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.RealmWardenBladeModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.RealmWardenJumpSmashModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorRegistry;
import dev.xkmc.modulargolems.content.item.upgrade.CraftMaterialItem;
import dev.xkmc.modulargolems.content.item.upgrade.RepairMaterialItem;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;
import dev.xkmc.modulargolems.content.core.StatFilterType;

public class EEEABCompatRegistry {

	/**
	 * The relic's beam, reimplemented so the golem owns its emitter. Registered here rather than in
	 * GolemMiscEntities because it only exists to carry EEEAB's visuals; MG's own beam is the beacon laser.
	 */
	public static final EntityEntry<MGGuardianLaserEntity> GUARDIAN_LASER = ModularGolems.REGISTRATE
			.<MGGuardianLaserEntity>entity("eeeab_guardian_laser", MGGuardianLaserEntity::new, MobCategory.MISC)
			.properties(p -> p.fireImmune().noSave().noSummon().sized(0, 0))
			.renderer(() -> MGGuardianLaserRenderer::new)
			.register();

	public static final ItemEntry<RealmWardenAxe> REALM_WARDEN_AXE;
	public static final ItemEntry<RealmAnnihilationSaw> REALM_ANNIHILATION_SAW;

	public static final ItemEntry<RepairMaterialItem> REALM_CUBE;
	public static final ItemEntry<CraftMaterialItem> REALM_CONSTRUCT;

	public static final RegistryEntry<AnnihilationMissileModifier> ANNIHILATION_MISSILE;
	public static final RegistryEntry<AnnihilatorLaserModifier> ANNIHILATOR_LASER;
	public static final RegistryEntry<RealmWardenJumpSmashModifier> REALM_WARDEN_JUMP_SMASH;
	public static final RegistryEntry<RealmWardenBladeModifier> REALM_WARDEN_BLADE;

	/*
	public static final RegistryEntry<SimpleUpgradeItem> UPGRADE_ANNIHILATOR_MISSILE;
	public static final RegistryEntry<SimpleUpgradeItem> UPGRADE_ANNIHILATOR_LASER;

	 */

	static {
		// 界域联动：大型傀儡专属武器。注册在本模组的 compat registry 里，
		// 而不是 GolemItems —— 它们只在 eeeabsmobs 加载时存在。
		REALM_WARDEN_AXE = ModularGolems.REGISTRATE.item("realm_warden_axe", p -> new RealmWardenAxe(p.stacksTo(1).fireResistant()))
				.model((ctx, pvd) -> pvd.getBuilder(ctx.getName())
						.guiLight(BlockModel.GuiLight.FRONT)
						.customLoader(SeparateTransformsModelBuilder::begin)
						.base(new ItemModelBuilder(null, pvd.existingFileHelper)
								.parent(new ModelFile.UncheckedModelFile(ModularGolems.loc("custom/" + ctx.getName()))))
						.perspective(ItemDisplayContext.GUI, new ItemModelBuilder(null, pvd.existingFileHelper)
								.parent(pvd.getExistingFile(pvd.mcLoc("item/generated")))
								.texture("layer0", pvd.modLoc("item/equipments/" + ctx.getName() + "_icon"))))
				.defaultLang().register();
		REALM_ANNIHILATION_SAW = ModularGolems.REGISTRATE.item("realm_annihilation_saw", p -> new RealmAnnihilationSaw(p.stacksTo(1).fireResistant()))
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/equipments/" + ctx.getName() + "_icon")))
				.defaultLang().register();
		REALM_CUBE = GolemItems.item(EEEABDispatch.MODID, "realm_cube", RepairMaterialItem::new);
		REALM_CONSTRUCT = GolemItems.item(EEEABDispatch.MODID, "realm_construct", CraftMaterialItem::new);

		ANNIHILATION_MISSILE = reg("annihilation_missile", () -> new AnnihilationMissileModifier(StatFilterType.ATTACK, 3),
				"Annihilation Missile", "Fire %s annihilation missiles at multiple targets. Missiles explode and apply electrified effect. Below %s of max health, fires %s instead");
		ANNIHILATOR_LASER = reg("annihilator_laser", () -> new AnnihilatorLaserModifier(StatFilterType.HEAD, 1),
				"Annihilator Laser", "Fire infrared-guided laser at single target. Deals continuous beam damage");
		REALM_WARDEN_BLADE = reg("realm_warden_blade", () -> new RealmWardenBladeModifier(StatFilterType.ATTACK, 2),
				"Realm Warden's Blade", "When health is below %s of max, gain %s attack damage, and melee hits stack electrified on the target. Deals increased damage to electrified targets");
		REALM_WARDEN_JUMP_SMASH = reg("realm_warden_jump_smash", () -> new RealmWardenJumpSmashModifier(StatFilterType.MOVEMENT, 1),
				"Realm Warden Leap Smash", "Leap to the target and hover, marking the landing spot before crashing down. The landing deals shieldable damage and disables blocking, then armor and shield ignoring damage follows shortly after. Damaged while leaping is reduced by %s. Below %s of max health, several surges follow");
/*
		UPGRADE_ANNIHILATOR_MISSILE = regModUpgrade("annihilator_missile", () -> ANNIHILATOR_MISSILE, EEEABDispatch.MODID)
				.lang("Annihilator Missile Upgrade").register();
		UPGRADE_ANNIHILATOR_LASER = regModUpgrade("annihilator_laser", () -> ANNIHILATOR_LASER, EEEABDispatch.MODID)
				.lang("Annihilator Laser Upgrade").register();

 */
	}

	public static void register() {
		// 触发界域盔甲三件套的静态初始化。
		RealmArmorRegistry.register();
		// 戍卫战斧属于破盾武器：与 GolemWeaponType 里非剑类武器同一处理。
		// tag 决定两件事——MetalGolemWeaponItem#appendHoverText 是否显示「破盾」描述，
		// 以及 #canDisableShield 是否真的能破盾。
		MGTagGen.OPTIONAL_ITEM.add(pvd -> pvd.addTag(MGTagGen.SHIELD_BREAKER_WEAPONS)
				.addOptional(REALM_WARDEN_AXE.getId()));
	}

}

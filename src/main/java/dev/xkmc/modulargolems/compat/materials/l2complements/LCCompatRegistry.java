package dev.xkmc.modulargolems.compat.materials.l2complements;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.l2complements.init.registrate.LCEffects;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.item.upgrade.SimpleUpgradeItem;
import dev.xkmc.modulargolems.content.modifier.base.PotionAttackModifier;
import dev.xkmc.modulargolems.content.modifier.base.PotionDefenseModifier;
import dev.xkmc.modulargolems.content.modifier.base.TargetBonusModifier;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemModifiers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.MobType;

import static dev.xkmc.modulargolems.init.registrate.GolemItems.regModUpgrade;
import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

public class LCCompatRegistry {

	public static final RegistryEntry<ConduitModifier> CONDUIT;
	public static final RegistryEntry<PoseidonRiptideModifier> RIPTIDE;
	public static final RegistryEntry<FreezingModifier> FREEZE;
	public static final RegistryEntry<SoulFlameModifier> FLAME;
	public static final RegistryEntry<EnderTeleportModifier> TELEPORT;
	public static final RegistryEntry<PotionAttackModifier> CURSE, INCARCERATE;
	public static final RegistryEntry<CleanseModifier> CLEANSE;
	public static final RegistryEntry<TargetBonusModifier> POSEIDITE, TOTEMIC_GOLD;
	public static final RegistryEntry<SuperBodyModifier> SUPER_BODY;

	public static final ItemEntry<SimpleUpgradeItem> FORCE_FIELD, FREEZE_UP, FLAME_UP, TELEPORT_UP, ATK_UP, SPEED_UP,
			UPGRADE_CURSE, UPGRADE_INCARCERATE, UPGRADE_CLEANSE, UPGRADE_SUPER_BODY;

	static {
		CONDUIT = reg("conduit", () -> new ConduitModifier(StatFilterType.MASS, 4), "When in water: Reduce damage taken to %s. Every %s seconds, deal %s conduit damage to target in water/rain remotely. Boost following stats:");
		RIPTIDE = reg("poseidon_riptide", () -> new PoseidonRiptideModifier(StatFilterType.HEAD, 1), "Poseidon Riptide",
				"When in water or in rain, charge toward a distant target, damaging all targets in the path. Damage taken is reduced by %s while charging.");
		FREEZE = reg("freezing", () -> new FreezingModifier(StatFilterType.MASS, 3), "Potion Upgrade: Freezing", "Get Ice Blade and Ice Thorn enchantment effects. Immune to freezing damage.");
		FLAME = reg("soul_flame", () -> new SoulFlameModifier(StatFilterType.MASS, 3), "Potion Upgrade: Soul Flame", "Get Soul Flame Blade and Soul Flame Thorn enchantment effects. Immune to soul flame damage.");
		TELEPORT = reg("teleport", () -> new EnderTeleportModifier(StatFilterType.HEALTH, 1), "Teleport randomly to avoid physical damage. Teleport toward target when attacking. Teleport has %ss cool down.");

		CURSE = reg("curse", () -> new PotionAttackModifier(StatFilterType.MASS, 3,
				i -> new MobEffectInstance(LCEffects.CURSE.get(), 60 * i)), "Potion Upgrade: Curse", null);
		INCARCERATE = reg("incarcerate", () -> new PotionAttackModifier(StatFilterType.MASS, 3,
				i -> new MobEffectInstance(LCEffects.STONE_CAGE.get(), 20 * i)), "Potion Upgrade: Incarceration", null);

		POSEIDITE = reg("poseidite", () -> new TargetBonusModifier(e -> e.isSensitiveToWater() || e.getMobType() == MobType.WATER),
				"Deal %s more damage to mobs sensitive to water or water based mobs");
		TOTEMIC_GOLD = reg("totemic_gold", () -> new TargetBonusModifier(e -> e.getMobType() == MobType.UNDEAD),
				"Deal %s more damage to undead mobs");
		CLEANSE = reg("cleanse", CleanseModifier::new, "Potion Upgrade: Cleanse", null);
		SUPER_BODY = reg("super_body", SuperBodyModifier::new, "Super Armor", "Immune to common control effects.");

		FORCE_FIELD = regModUpgrade("force_field", () -> GolemModifiers.PROJECTILE_REJECT, LCDispatch.MODID).lang("Wither Armor Upgrade").register();
		FREEZE_UP = regModUpgrade("freezing", () -> FREEZE, LCDispatch.MODID).lang("Potion Upgrade: Freezing").register();
		FLAME_UP = regModUpgrade("soul_flame", () -> FLAME, LCDispatch.MODID).lang("Potion Upgrade: Soul Flame").register();
		TELEPORT_UP = regModUpgrade("teleport", () -> TELEPORT, LCDispatch.MODID).lang("Teleport Upgrade").register();
		ATK_UP = regModUpgrade("attack_high", () -> GolemModifiers.DAMAGE, 5, true, LCDispatch.MODID).lang("Attack Upgrade V").register();
		SPEED_UP = regModUpgrade("speed_high", () -> GolemModifiers.SPEED, 5, true, LCDispatch.MODID).lang("Speed Upgrade V").register();
		UPGRADE_CURSE = regModUpgrade("curse", () -> CURSE, LCDispatch.MODID).lang("Potion Upgrade: Curse").register();
		UPGRADE_INCARCERATE = regModUpgrade("incarcerate", () -> INCARCERATE, LCDispatch.MODID).lang("Potion Upgrade: Incarceration").register();
		UPGRADE_CLEANSE = regModUpgrade("cleanse", () -> CLEANSE, LCDispatch.MODID).lang("Potion Upgrade: Cleanse").register();
		UPGRADE_SUPER_BODY = regModUpgrade("super_body", () -> SUPER_BODY, LCDispatch.MODID).lang("Super Armor Upgrade").register();
	}

	public static void register() {
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.POTION_UPGRADES)
				.addOptional(FLAME_UP.getId())
				.addOptional(FREEZE_UP.getId())
				.addOptional(UPGRADE_CURSE.getId())
				.addOptional(UPGRADE_INCARCERATE.getId()));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.RED_UPGRADES)
				.addOptional(ATK_UP.getId()));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.YELLOW_UPGRADES)
				.addOptional(TELEPORT_UP.getId())
				.addOptional(SPEED_UP.getId()));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.BLUE_UPGRADES)
				.addOptional(UPGRADE_CLEANSE.getId()));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.GREEN_UPGRADES)
				.addOptional(FORCE_FIELD.getId())
				.addOptional(UPGRADE_SUPER_BODY.getId()));
	}

}

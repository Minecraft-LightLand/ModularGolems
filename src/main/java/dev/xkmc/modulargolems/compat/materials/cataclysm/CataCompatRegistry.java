package dev.xkmc.modulargolems.compat.materials.cataclysm;

import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.xkmc.l2complements.init.L2Complements;
import dev.xkmc.l2complements.init.data.LCTagGen;
import dev.xkmc.l2core.init.reg.registrate.SimpleEntry;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.*;
import dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers.*;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.item.upgrade.CraftMaterialItem;
import dev.xkmc.modulargolems.content.item.upgrade.RepairMaterialItem;
import dev.xkmc.modulargolems.content.item.upgrade.SimpleUpgradeItem;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;

import static dev.xkmc.modulargolems.init.ModularGolems.REGISTRATE;
import static dev.xkmc.modulargolems.init.registrate.GolemItems.regModUpgrade;
import static dev.xkmc.modulargolems.init.registrate.GolemItems.regMultiModUpgrade;
import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

import java.util.List;

public class CataCompatRegistry {

	public static final ItemEntry<Item> HARBINGER_TEMPLATE, MONSTROSITY_TEMPLATE;
	public static final ItemEntry<HarbingerArmorItem> HARBINGER_HELMET, HARBINGER_CHESTPLATE, HARBINGER_SHINGUARD;
	public static final ItemEntry<MonstrosityArmorItem> MONSTROSITY_HELMET, MONSTROSITY_CHESTPLATE, MONSTROSITY_SHINGUARD;
	public static final ItemEntry<IgnisArmorItem> IGNIS_HELMET, IGNIS_CHESTPLATE, IGNIS_SHINGUARD;
	public static final ItemEntry<MaledictusArmorItem> MALEDICTUS_HELMET, MALEDICTUS_CHESTPLATE, MALEDICTUS_SHINGUARD;

	public static final ItemEntry<Item> ENDER_GUARDIAN_TEMPLATE, ANCIENT_METAL_TEMPLATE, STORM_TEMPLATE;
	public static final ItemEntry<EnderGuardianArmorItem> ENDER_GUARDIAN_HELMET, ENDER_GUARDIAN_CHESTPLATE, ENDER_GUARDIAN_SHINGUARD;
	public static final ItemEntry<AncientMetalArmorItem> ANCIENT_METAL_HELMET, ANCIENT_METAL_CHESTPLATE, ANCIENT_METAL_SHINGUARD;
	public static final ItemEntry<StormArmorItem> STORM_HELMET, STORM_CHESTPLATE, STORM_SHINGUARD;

	public static final Val<IgnisFireballModifier> IGNIS_FIREBALL;
	public static final Val<IgnisJumpModifier> IGNIS_JUMP;
	public static final Val<IgnisCounterModifier> IGNIS_COUNTER;
	public static final Val<IgnisAttackModifier> IGNIS_ATTACK;
	public static final Val<HarbingerDeathBeamModifier> HARBINGER_BEAM;
	public static final Val<HarbingerHomingMissileModifier> HARBINGER_MISSILE;
	public static final Val<LeviathanBlastPortalModifier> PORTAL;
	public static final Val<EnderGuardianVoidRuneModifier> RUNE;
	public static final Val<NetheriteMonstrosityEarthquakeModifier> EARTHQUAKE;
	public static final Val<AncientRemnantSandstormModifier> SANDSTORM;
	public static final Val<AncientMeltdownModifier> ANCIENT_MELTDOWN;
	public static final Val<MaledictusEarthquakeModifier> EARTHQUAKE_SPEAR;
	public static final Val<MaledictusAttackModifier> MALEDICTUS_ATTACK;
	public static final Val<ScyllaLightningModifier> SCYLLA_LIGHTNING;
	public static final Val<ScyllaWaveModifier> SCYLLA_WAVE;
	public static final Val<IgnisChargeModifier> IGNIS_CHARGE;
	public static final Val<HarbingerHowitzerModifier> HARBINGER_HOWITZER;
	public static final Val<HarbingerMissileModifier> HARBINGER_WITHER_MISSILE;
	public static final Val<HarbingerChargeModifier> HARBINGER_CHARGE;
	public static final Val<AncientRemnantSteleModifier> ANCIENT_RENANT_STELE;
	public static final Val<MaledictusArrowModifier> MALEDICTUS_ARROW;
	public static final Val<ScyllaLightningStormModifier> SCYLLA_STORM;
	public static final Val<ScyllaWaterBoltModifier> SCYLLA_WATER_BOLT;
	public static final Val<ScyllaLineLightningModifier> SCYLLA_LINE;
	public static final Val<EnderGuardianHugModifier> GUARDIAN_HUG;
	public static final Val<AncientRemnantLeapModifier> ANCIENT_RENANT_LEAP;
	public static final Val<AncientRemnantChargeModifier> ANCIENT_RENANT_CHARGE;
	public static final Val<AncientRemnantStompModifier> ANCIENT_RENANT_STOMP;
	public static final Val<MaledictusChargeModifier> MALEDICTUS_CHARGE;
	public static final Val<MaledictusHalberdFanModifier> MALEDICTUS_HALBERD_FAN;
	public static final Val<ScyllaAnchorSlamModifier> SCYLLA_ANCHOR_SLAM;
	public static final Val<EnderGuardianTeleportSlamModifier> GUARDIAN_TELEPORT_SLAM;
	public static final Val<ScyllaSpinChargeModifier> SCYLLA_SPIN;
	public static final Val<EnderGuardianRocketPunchModifier> GUARDIAN_ROCKET;
	public static final SimpleEntry<MobEffect> EFF_FORCE;
	public static final ItemEntry<SimpleUpgradeItem> LEVIATHAN, ENDER_GUARDIAN, MONSTROSITY, ANCIENT_REMNANT, SCYLLA;
	public static final ItemEntry<RepairMaterialItem> VOID_CUBE, AZURE_CUBE;
	public static final ItemEntry<CraftMaterialItem> VOID_CONSTRUCT, STORM_CONSTRUCT;
	public static final Val<HarbingerForceFieldModifier> HARBINGER_FORCE_FIELD;

	static {

		HARBINGER_TEMPLATE = REGISTRATE.item("harbinger_upgrade_template", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/" + ctx.getName())))
				.register();

		MONSTROSITY_TEMPLATE = REGISTRATE.item("monstrosity_upgrade_template", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/" + ctx.getName())))
				.register();

		ENDER_GUARDIAN_TEMPLATE = REGISTRATE.item("ender_guardian_upgrade_template", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/" + ctx.getName())))
				.register();
		ANCIENT_METAL_TEMPLATE = REGISTRATE.item("ancient_metal_upgrade_template", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/" + ctx.getName())))
				.register();
		STORM_TEMPLATE = REGISTRATE.item("storm_upgrade_template", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/" + ctx.getName())))
				.register();

		HARBINGER_HELMET = REGISTRATE.item("harbinger_helmet", p -> new HarbingerArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.2F, CataArmorPaths.WITHERITE_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE)
				.defaultLang().register();
		HARBINGER_CHESTPLATE = REGISTRATE.item("harbinger_chestplate", p -> new HarbingerArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.2F, CataArmorPaths.WITHERITE_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE)
				.defaultLang().register();
		HARBINGER_SHINGUARD = REGISTRATE.item("harbinger_shinguard", p -> new HarbingerArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.2F, CataArmorPaths.WITHERITE_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE)
				.defaultLang().register();

		MONSTROSITY_HELMET = REGISTRATE.item("monstrosity_helmet", p -> new MonstrosityArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.3F, CataArmorPaths.MONSTROSITY_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE)
				.defaultLang().register();
		MONSTROSITY_CHESTPLATE = REGISTRATE.item("monstrosity_chestplate", p -> new MonstrosityArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.3F, CataArmorPaths.MONSTROSITY_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE)
				.defaultLang().register();
		MONSTROSITY_SHINGUARD = REGISTRATE.item("monstrosity_shinguard", p -> new MonstrosityArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.3F, CataArmorPaths.MONSTROSITY_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE)
				.defaultLang().register();

		IGNIS_HELMET = REGISTRATE.item("ignis_helmet", p -> new IgnisArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.3F, CataArmorPaths.IGNIS_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE)
				.lang("Ignitium Golem Helmet").register();
		IGNIS_CHESTPLATE = REGISTRATE.item("ignis_chestplate", p -> new IgnisArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.3F, CataArmorPaths.IGNIS_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE)
				.lang("Ignitium Golem Chestplate").register();
		IGNIS_SHINGUARD = REGISTRATE.item("ignis_shinguard", p -> new IgnisArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.3F, CataArmorPaths.IGNIS_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE)
				.lang("Ignitium Golem Shinguard").register();

		MALEDICTUS_HELMET = REGISTRATE.item("maledictus_helmet", p -> new MaledictusArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.1F, CataArmorPaths.MALEDICTUS_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE)
				.lang("Cursium Golem Helmet").register();
		MALEDICTUS_CHESTPLATE = REGISTRATE.item("maledictus_chestplate", p -> new MaledictusArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.1F, CataArmorPaths.MALEDICTUS_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE)
				.lang("Cursium Golem Chestplate").register();
		MALEDICTUS_SHINGUARD = REGISTRATE.item("maledictus_shinguard", p -> new MaledictusArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.1F, CataArmorPaths.MALEDICTUS_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE)
				.lang("Cursium Golem Shinguard").register();

		ENDER_GUARDIAN_HELMET = REGISTRATE.item("ender_guardian_helmet", p -> new EnderGuardianArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.3F, CataArmorPaths.ENDER_GUARDIAN_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE).defaultLang().register();
		ENDER_GUARDIAN_CHESTPLATE = REGISTRATE.item("ender_guardian_chestplate", p -> new EnderGuardianArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.3F, CataArmorPaths.ENDER_GUARDIAN_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE).defaultLang().register();
		ENDER_GUARDIAN_SHINGUARD = REGISTRATE.item("ender_guardian_shinguard", p -> new EnderGuardianArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.3F, CataArmorPaths.ENDER_GUARDIAN_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE).defaultLang().register();

		ANCIENT_METAL_HELMET = REGISTRATE.item("ancient_metal_helmet", p -> new AncientMetalArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.3F, CataArmorPaths.ANCIENT_METAL_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE).defaultLang().register();
		ANCIENT_METAL_CHESTPLATE = REGISTRATE.item("ancient_metal_chestplate", p -> new AncientMetalArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.3F, CataArmorPaths.ANCIENT_METAL_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE).defaultLang().register();
		ANCIENT_METAL_SHINGUARD = REGISTRATE.item("ancient_metal_shinguard", p -> new AncientMetalArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.3F, CataArmorPaths.ANCIENT_METAL_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE).defaultLang().register();

		STORM_HELMET = REGISTRATE.item("storm_helmet", p -> new StormArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.1F, CataArmorPaths.STORM_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.HEAD_ARMOR_ENCHANTABLE).defaultLang().register();
		STORM_CHESTPLATE = REGISTRATE.item("storm_chestplate", p -> new StormArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.1F, CataArmorPaths.STORM_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.CHEST_ARMOR_ENCHANTABLE).defaultLang().register();
		STORM_SHINGUARD = REGISTRATE.item("storm_shinguard", p -> new StormArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.1F, CataArmorPaths.STORM_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, cataLoc("item/equipments/" + ctx.getName())))
				.asOptional().tag(ItemTags.ARMOR_ENCHANTABLE, ItemTags.LEG_ARMOR_ENCHANTABLE).defaultLang().register();

		VOID_CUBE = GolemItems.item(CataDispatch.MODID, "void_cube", RepairMaterialItem::new);
		VOID_CONSTRUCT = GolemItems.item(CataDispatch.MODID, "void_construct", CraftMaterialItem::new);

		AZURE_CUBE = GolemItems.item(CataDispatch.MODID, "azure_cube", RepairMaterialItem::new);
		STORM_CONSTRUCT = GolemItems.item(CataDispatch.MODID, "storm_construct", CraftMaterialItem::new);

		IGNIS_FIREBALL = reg("ignis_fireball", () -> new IgnisFireballModifier(StatFilterType.HEAD, 2),
				"Blazing Fireball", "Summon ignis fireballs and shoot them toward the target.");

		IGNIS_JUMP = reg("ignis_jump", () -> new IgnisJumpModifier(StatFilterType.MOVEMENT, 1),
				"Blazing Strike", "Jump toward the target. On landing, perform a blazing strike at all nearby targets. Damage taken is reduced by %s while leaping.");
		IGNIS_COUNTER = reg("ignis_counter", () -> new IgnisCounterModifier(StatFilterType.HEAD, 1),
				"Flame Counter", "Within %s seconds, after being hit %s times, stun all nearby targets and release a fan-shaped shockwave toward the target.");

		IGNIS_ATTACK = reg("ignis_attack", () -> new IgnisAttackModifier(StatFilterType.ATTACK, 2),
				"Ignis Blade", "Stack Blazing Brand effect and regenerate health when hitting the target. When health is lower than %s, damage bypasses armor.");

		HARBINGER_BEAM = reg("harbinger_death_beam", () -> new HarbingerDeathBeamModifier(StatFilterType.HEAD, 1),
				"Death Beam", "Shoot a death beam toward the target.");

		HARBINGER_MISSILE = reg("harbinger_missile", () -> new HarbingerHomingMissileModifier(StatFilterType.ATTACK, 2),
				"Harbinger Homing Missile", "Shoot homing missiles toward the target, continuously tracking the target.");

		PORTAL = reg("leviathan_blast_portal", () -> new LeviathanBlastPortalModifier(StatFilterType.MASS, 3),
				"Abyssal Blast Portal", "Unleash abyssal blast portals at multiple target positions.");
		RUNE = reg("ender_guardian_void_rune", () -> new EnderGuardianVoidRuneModifier(StatFilterType.ATTACK, 3),
				"Void Rune", "Summon void runes around itself and toward the target, and spawn a void vortex at the target's feet. Below %s of max HP, summons %s times in a row.");
		EARTHQUAKE = reg("netherite_monstrosity_earthquake", NetheriteMonstrosityEarthquakeModifier::new,
				"Jump and cause earthquake on landing. Damage taken is reduced by %s while leaping.");
		SANDSTORM = reg("ancient_remnant_sandstorm", () -> new AncientRemnantSandstormModifier(StatFilterType.ATTACK, 3),
				"Ancient Sandstorm", "Summon a sandstorm around itself in melee mode, or at the target position in ranged mode. Deal more damage to targets afflicted with the Curse of Desert.");
		ANCIENT_MELTDOWN = reg("ancient_remnant_reformation", () -> new AncientMeltdownModifier(StatFilterType.HEAD, 1),
				"Remnant Reformation", "Reforge: consume body material to restore health, at the cost of reduced max health and smaller size. Restorable with repair material.");
		EARTHQUAKE_SPEAR = reg("maledictus_earthquake", () -> new MaledictusEarthquakeModifier(StatFilterType.MOVEMENT, 1),
				"Phantom Halberd Jump Attack", "Jump and cause area damage on landing, summoning phantom halberds. Damage taken is reduced by %s while leaping.");
		MALEDICTUS_ATTACK = reg("maledictus_attack", () -> new MaledictusAttackModifier(StatFilterType.ATTACK, 2),
				"Cursed Blade", "Golem melee damage bypasses armor. Deal increased damage after dealing damage, stacking up to %s layers.");
		MALEDICTUS_ARROW = reg("maledictus_arrow", () -> new MaledictusArrowModifier(StatFilterType.ATTACK, 2),
				"Cursed Arrow", "When the target is faraway, shoot homing phantom arrows toward it.");

		HARBINGER_CHARGE = reg("harbinger_charge", () -> new HarbingerChargeModifier(StatFilterType.HEAD, 1),
				"Harbinger Charge", "Charge toward a distant target, damaging all targets in the path. Damage taken is reduced by %s while charging, up to %s dashes. Below %s of max HP, its cooldown is halved.");

		HARBINGER_FORCE_FIELD = reg("harbinger_force_field", () -> new HarbingerForceFieldModifier(StatFilterType.HEALTH, 1),
				"Harbinger Force Field", "Immune to fire damage and wither effect. Heals %s HP per second, and %s HP on kill. Below %s of max HP, immune to projectiles and reflects them back.");


		ANCIENT_RENANT_LEAP = reg("ancient_remnant_leap", () -> new AncientRemnantLeapModifier(StatFilterType.MOVEMENT, 1),
				"Ancient Leap", "Jump toward the target. On landing, deal area damage to nearby targets and release earthquake shock waves. Damage taken is reduced by %s while leaping. Below %s of max HP, its cooldown is halved.");
		ANCIENT_RENANT_STOMP = reg("ancient_remnant_stomp", () -> new AncientRemnantStompModifier(StatFilterType.MOVEMENT, 1),
				"Ground Stomp", "Stomp the ground to release a fan-shaped shockwave toward the target. Below %s of max HP, stomps %s times in a row and its cooldown is halved.");
		ANCIENT_RENANT_CHARGE = reg("ancient_remnant_charge", () -> new AncientRemnantChargeModifier(StatFilterType.HEAD, 1),
				"Rage Charge", "Charge toward a distant target, damaging all targets in the path. Damage taken is reduced by %s while charging. Below %s of max HP, its cooldown is halved.");
		MALEDICTUS_CHARGE = reg("maledictus_charge", () -> new MaledictusChargeModifier(StatFilterType.HEAD, 1),
				"Cursed Charge", "Charge toward a distant target, damaging all targets in the path. Damage taken is reduced by %s while charging, up to %s dashes.");

		MALEDICTUS_HALBERD_FAN = reg("maledictus_halberd_fan", () -> new MaledictusHalberdFanModifier(StatFilterType.HEAD, 1),
				"Halberd Fan", "Summon a large number of phantom halberds in a fan-shaped area in front.");
		SCYLLA_LIGHTNING = reg("scylla_lightning", () -> new ScyllaLightningModifier(StatFilterType.ATTACK, 3),
				"Thunder Lance", "Fire %s lightning spears at nearby targets. Below %s of max HP, fires %s instead.");
		SCYLLA_WAVE = reg("scylla_wave", () -> new ScyllaWaveModifier(StatFilterType.HEAD, 1),
				"Tidal Anchor", "When attacked, block all attacks for %s seconds, then summon waves to push attackers away.");

		IGNIS_CHARGE = reg("ignis_charge", () -> new IgnisChargeModifier(StatFilterType.HEAD, 1),
				"Raging Charge", "Charge toward a distant target, damaging and stunning all targets in the path. Damage taken is reduced by %s while charging.");
		HARBINGER_HOWITZER = reg("harbinger_howitzer", () -> new HarbingerHowitzerModifier(StatFilterType.ATTACK, 2),
				"Harbinger Howitzer", "Launch wither howitzers toward the target, leaving wither smoke.");
		HARBINGER_WITHER_MISSILE = reg("harbinger_wither_missile", () -> new HarbingerMissileModifier(StatFilterType.ATTACK, 2),
				"Harbinger Wither Missile", "Shoot wither missiles toward the target, inflicting wither on hit.");
		ANCIENT_RENANT_STELE = reg("ancient_remnant_desert_stele", () -> new AncientRemnantSteleModifier(StatFilterType.HEAD, 1),
				"Desert Stele", "Summon many desert steles from above in front of and around itself, smashing them into the ground.");
		SCYLLA_STORM = reg("scylla_lightning_storm", () -> new ScyllaLightningStormModifier(StatFilterType.HEAD, 1),
				"Storm Fury", "Gather storm clouds to release many lightning spears and water spears at the target. Below %s of max HP, summons %s Phantom Serpents; below %s, summons %s instead.");
		SCYLLA_WATER_BOLT = reg("scylla_water_bolt", () -> new ScyllaWaterBoltModifier(StatFilterType.ATTACK, 3),
				"Tidal Spike", "Fire water spikes at nearby targets. The lower the health, the more of them are fired, up to %s spikes.");
		SCYLLA_LINE = reg("scylla_line_lightning", () -> new ScyllaLineLightningModifier(StatFilterType.ATTACK, 2),
				"Line Lightning", "Summon two rows of lightning strikes in succession at the target position.");
		GUARDIAN_HUG = reg("ender_guardian_hug", () -> new EnderGuardianHugModifier(StatFilterType.ATTACK, 2),
				"Rocket Fist", "Teleport to the predicted target position and unleash heavy damage.");
		SCYLLA_ANCHOR_SLAM = reg("scylla_anchor_slam", () -> new ScyllaAnchorSlamModifier(StatFilterType.MOVEMENT, 1),
				"Thunder Slam", "Jump toward the target. On landing, deal area damage and create multiple sparks. Damage taken is reduced by %s while leaping. Below %s of max HP, also triggers a heavy lightning smash.");
		GUARDIAN_TELEPORT_SLAM = reg("ender_guardian_teleport_slam", () -> new EnderGuardianTeleportSlamModifier(StatFilterType.MOVEMENT, 1),
				"Teleport Slam", "Teleport above the target and slam down, dealing area damage and summoning void runes. Damage taken is reduced by %s while leaping.");
		SCYLLA_SPIN = reg("scylla_spin_charge", () -> new ScyllaSpinChargeModifier(StatFilterType.HEAD, 1),
				"Storm Spin Charge", "Charge toward a distant target while spinning, periodically releasing storm strikes around itself. Damage taken is reduced by %s while charging.");
		GUARDIAN_ROCKET = reg("ender_guardian_rocket_punch", () -> new EnderGuardianRocketPunchModifier(StatFilterType.HEAD, 1),
				"Gravity Charge", "Charge toward a distant target while firing a row of ender bullets, damaging all targets in the path, drawing nearby targets in, and reducing damage taken by %s while charging.");

		EFF_FORCE = genEffect("maledictus_rage", () -> new RageEffect(MobEffectCategory.BENEFICIAL, 0xffffffff),
				"Increase golem attack damage");

		LEVIATHAN = regModUpgrade("leviathan_blast_portal", () -> PORTAL, CataDispatch.MODID)
				.lang("Leviathan Upgrade").register();
		ENDER_GUARDIAN = regModUpgrade("ender_guardian_void_rune", () -> RUNE, CataDispatch.MODID)
				.lang("Ender Guardian Upgrade").register();
		MONSTROSITY = regModUpgrade("netherite_monstrosity_earthquake", () -> EARTHQUAKE, CataDispatch.MODID)
				.lang("Netherite Monstrosity Upgrade").register();
		ANCIENT_REMNANT = regModUpgrade("ancient_remnant_sandstorm", () -> SANDSTORM, CataDispatch.MODID)
				.lang("Ancient Remnant Upgrade").register();
		SCYLLA = regMultiModUpgrade("scylla_lightning_upgrade", List.of(() -> SCYLLA_LIGHTNING, () -> SCYLLA_WATER_BOLT), CataDispatch.MODID)
				.lang("Scylla Upgrade").register();

	}

	private static <T extends MobEffect> SimpleEntry<MobEffect> genEffect(String name, NonNullSupplier<T> sup, String desc) {
		return new SimpleEntry<>(ModularGolems.REGISTRATE.effect(name, sup, desc).lang(MobEffect::getDescriptionId).register());
	}

	public static void register() {
		if (ModList.get().isLoaded(L2Complements.MODID)) {
			MGTagGen.OPTIONAL_EFF.add(e -> e.addTag(LCTagGen.SKILL_EFFECT)
					.addOptional(EFF_FORCE.val().getId()));
			MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.TOUGH_ITEM)
					.addOptional(IGNIS_HELMET.getId())
					.addOptional(IGNIS_CHESTPLATE.getId())
					.addOptional(IGNIS_SHINGUARD.getId())
					.addOptional(HARBINGER_HELMET.getId())
					.addOptional(HARBINGER_CHESTPLATE.getId())
					.addOptional(HARBINGER_SHINGUARD.getId())
					.addOptional(MONSTROSITY_HELMET.getId())
					.addOptional(MONSTROSITY_CHESTPLATE.getId())
					.addOptional(MONSTROSITY_SHINGUARD.getId())
			);
			MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.RED_UPGRADES)
					.addOptional(LEVIATHAN.getId())
					.addOptional(ENDER_GUARDIAN.getId())
					.addOptional(MONSTROSITY.getId())
					.addOptional(ANCIENT_REMNANT.getId())
					.addOptional(SCYLLA.getId()));
		}

	}

	public static ResourceLocation cataLoc(String id) {
		return ResourceLocation.fromNamespaceAndPath(CataDispatch.MODID, id);
	}

}

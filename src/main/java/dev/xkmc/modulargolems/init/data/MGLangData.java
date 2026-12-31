package dev.xkmc.modulargolems.init.data;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import dev.xkmc.modulargolems.compat.materials.common.CompatManager;
import dev.xkmc.modulargolems.compat.misc.PatchouliLang;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemPartType;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemPartType;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;
import java.util.Locale;

public enum MGLangData {
	UI_GOLEM_NAME("ui.golem_name", "Name", 0, null),
	UI_DEFAULT("ui.default", "Default", 0, ChatFormatting.AQUA),
	HEALTH("tooltip.health", "Health: %s/%s", 2, null),
	SLOT("tooltip.slot", "Remaining Upgrade Slot: %s", 1, null),
	BOUND_GOLEM("tooltip.bound_golem", "Bound to: %s", 1, ChatFormatting.GRAY),
	SHIFT("tooltip.shift", "Press SHIFT to show modifier details", 0, ChatFormatting.GRAY),
	POTION_ATTACK("tooltip.potion_attack", "Inflict %s to enemies attacking or attacked.", 1, ChatFormatting.GREEN),
	POTION_DEFENSE("tooltip.potion_defense", "Golem gain %s.", 1, ChatFormatting.GREEN),
	GOLEM_EQUIPMENT("tooltip.golem_equipment", "Only effective on %s", 1, ChatFormatting.LIGHT_PURPLE),
	UPGRADE_COUNT("tooltip.modifier", "Total %s modifiers from %s upgrades", 2, ChatFormatting.LIGHT_PURPLE),
	MELTDOWN("tooltip.meltdown", "Meltdown: %s", 1, ChatFormatting.RED),
	CRAFT_MAT("tooltip.craft_material", "Golem crafting material", 0, ChatFormatting.GRAY),
	REPAIR_MAT("tooltip.repair_material", "Golem repair material", 0, ChatFormatting.GRAY),
	SHIELD_BREAK("tooltip.shield_break", "Shield Breaker", 0, ChatFormatting.GRAY),
	SLICING_GOLEM("tooltip.slicing_golem", "When metal golem kill golems of other players with this axe, drop all parts and each upgrade has %s chance to drop", 1, ChatFormatting.GRAY),
	SLICING_ENEMY("tooltip.slicing_enemy", "When metal golem kill certain enemies with this axe, drop one random metal golem part", 0, ChatFormatting.GRAY),
	REALM_WARDEN("tooltip.realm_warden", "When used by a golem with a Realm part, melee damage bypasses armor and deals more damage to electrified targets", 0, ChatFormatting.GRAY),
	BEACON_BOOTS("tooltip.beacon_boots", "Heal and apply %s, %s to all nearby allies.", 2, ChatFormatting.GRAY),
	BOW_STIFFNESS("tooltip.bow_stiffness", "Bow Stiffness: %s", 1, ChatFormatting.GRAY),
	BOW_PIERCE("tooltip.bow_pierce", "Arrow pierces %s targets", 1, ChatFormatting.GRAY),
	MULTI_SHOT("tooltip.multi_shot", "Shoots %s targets at once", 1, ChatFormatting.GRAY),
	SHOULDER_WEAPON("tooltip.shoulder_weapon", "Mounts on Metal Golem Shoulders", 0, ChatFormatting.YELLOW),
	GOLEM_SADDLE("tooltip.golem_saddle", "Allows riding a large golem. The rider is less likely to be targeted by enemies.", 0, ChatFormatting.GRAY),
	BEACON_CANNON("tooltip.beacon_cannon", "Shoots beacon beam to inflict magic damage", 0, ChatFormatting.GRAY),
	SONIC_CANNON("tooltip.sonic_cannon", "Shoots 3 sonic booms to inflict abyss echo damage", 0, ChatFormatting.GRAY),
	SONIC_CANNON_RESONANCE("tooltip.sonic_cannon_resonance", "Stronger when paired with Sculk golem material", 0, ChatFormatting.GRAY),
	MECHANICAL_ARM("tooltip.mechanical_arm", "Repairs golem with materials automatically", 0, ChatFormatting.GRAY),
	MECHANICAL_ENGINE_BOOST("tooltip.mechanical_engine_boost", "Can be powered by %s", 1, ChatFormatting.GRAY),
	FLAMETHROWER("tooltip.flamethrower", "Has 3 forms of attack depending on available ammunition:", 0, ChatFormatting.GRAY),
	FLAMETHROWER_TNT("tooltip.flamethrower_tnt", "- Launches TNT toward target.", 0, ChatFormatting.GRAY),
	FLAMETHROWER_FIRECHARGE("tooltip.flamethrower_firecharge", "- Shoots fire charge that causes explosion.", 0, ChatFormatting.GRAY),
	FLAMETHROWER_FLAME("tooltip.flamethrower_flame", "- Consumes blaze powder to shoot 16 blaze flames. Supports Infinity enchantment.", 0, ChatFormatting.GRAY),

	MONSTROSITY_BOOST_CHARGE("tooltip.cataclysm.monstrosity_armor_charge", "+%s Charge Damage", 1, ChatFormatting.GRAY),
	MALEDICTUS_BYPASS_CD("tooltip.cataclysm.maledictus_bypass_cd", "Phantom Halberds summoned by golem skills bypass enemy invulnerable frames", 0, ChatFormatting.GRAY),
	MALEDICTUS_FAST_SKILL("tooltip.cataclysm.maledictus_fast_skill", "Halves %s and %s cooldown", 2, ChatFormatting.GRAY),
	SCYLLA_BYPASS_INVULNERABLE("tooltip.cataclysm.scylla_armor_bypass", "Thunder Lance and Tidal Spike damage bypass enemy invulnerable frames, including those summoned by Storm Fury", 0, ChatFormatting.GRAY),
	SCYLLA_SERPENT("tooltip.cataclysm.scylla_armor_serpent", "+%s Phantom Serpent attack range, and their damage bypasses enemy invulnerable frames", 1, ChatFormatting.GRAY),
	SCYLLA_SPARK_BOOST("tooltip.cataclysm.scylla_armor_spark", "+%s Spark Damage", 1, ChatFormatting.GRAY),
	SCYLLA_SLAM_RANGE("tooltip.cataclysm.scylla_armor_slam_range", "+%s %s attack range, and its damage bypasses enemy invulnerable frames", 2, ChatFormatting.GRAY),
	ANCIENT_SANDSTORM_BOOST("tooltip.cataclysm.ancient_armor_sandstorm", "+%s %s movement speed, and %s and %s damage bypass enemy invulnerable frames", 4, ChatFormatting.GRAY),
	ANCIENT_SHOCKWAVE_BOOST("tooltip.cataclysm.ancient_armor_shockwave", "Shockwaves track their targets until they connect, and their damage bypasses enemy invulnerable frames. When a target is hit by multiple shockwaves of the same wave, subsequent shockwaves deal damage reduced to %s", 1, ChatFormatting.GRAY),
	GUARDIAN_RUNE_BYPASS("tooltip.cataclysm.guardian_armor_rune_bypass", "Void Runes summoned by golem skills bypass enemy invulnerable frames", 0, ChatFormatting.GRAY),
	IGNIS_FIREBALL_BOOST("tooltip.cataclysm.ignis_armor_fireball", "+%s %s Damage, with a %s larger explosion radius, and it keeps homing in on the target", 3, ChatFormatting.GRAY),
	IGNIS_CHARGE_BOOST("tooltip.cataclysm.ignis_armor_charge", "+%s %s and %s Damage, and the Flame Strike lasts %s longer", 4, ChatFormatting.GRAY),
	GUARDIAN_GRAVITY_BOOST("tooltip.cataclysm.guardian_armor_gravity", "+%s %s and Void Vortex Damage, with a %s larger pull radius and strength", 3, ChatFormatting.GRAY),
	LM_OBL_HEAD("tooltip.legendary_monsters.obliterator_helmet", "Annihilation bombs keep tracking the target, and their damage bypasses enemy invulnerable frames. When a target is hit by multiple annihilation bombs of the same wave, subsequent bombs deal damage reduced to %s", 1, ChatFormatting.GRAY),
	SKILL_BYPASS("tooltip.skill_bypass", "%s damage bypasses enemy invulnerable frames", 1, ChatFormatting.GRAY),
	LM_CLOUD_CHEST("tooltip.legendary_monsters.cloud_chest", "%s fully blocks damage, then summons fierce waves around; the summoned fierce waves keep tracking the target", 1, ChatFormatting.GRAY),
	LM_PAL_HEAD("tooltip.legendary_monsters.paladin_helmet", "The launched %s keep tracking the target", 1, ChatFormatting.GRAY),
	SKILL_DAMAGE_BOOST("tooltip.skill_damage_boost", "+%s %s Damage", 2, ChatFormatting.GRAY),
	REALM_HEAD("tooltip.eeeab.realm_helmet", "+%s %s and %s damage, which bypasses enemy invulnerable frames, and %s tracks the target better", 4, ChatFormatting.GRAY),
	SKILL_HEALTH_GATE("tooltip.skill_health_gate", "Can only be used below %s of max HP", 1, ChatFormatting.GRAY),
	SKILL_HEALTH_GATE_ABOVE("tooltip.skill_health_gate_above", "Can only be used above %s of max HP", 1, ChatFormatting.GRAY),
	SKILL_CD_REDUCTION("tooltip.skill_cd_reduction", "Casting %s shortens the cooldown by %s seconds", 2, ChatFormatting.GRAY),
	SKILL_IGNORE_HEALTH("tooltip.skill_ignore_health", "Ignores health requirement: directly activates %s's final form", 1, ChatFormatting.GRAY),
	FORM_APPEARANCE_TITLE("tooltip.form_appearance_title", "Switch Form Appearance", 0, ChatFormatting.WHITE),
	FORM_APPEARANCE_DESC("tooltip.form_appearance_desc", "Click to switch the appearance shown once wearing equipment that unleashes full power", 0, ChatFormatting.GRAY),
	FORM_APPEARANCE_CURRENT("tooltip.form_appearance_current", "Current appearance: %s", 1, ChatFormatting.GREEN),
	FORM_APPEARANCE_INITIAL("tooltip.form_appearance_initial", "Always Initial Form", 0, ChatFormatting.AQUA),
	FORM_APPEARANCE_FINAL("tooltip.form_appearance_final", "Always Final Form", 0, ChatFormatting.AQUA),
	FORM_APPEARANCE_FOLLOW("tooltip.form_appearance_follow", "Follow Health", 0, ChatFormatting.AQUA),
	SKILL_CD("msg.skill_cd", "Skill Cooldowns:", 0, ChatFormatting.GRAY),
	SKILL_CD_SECOND("msg.skill_cd_second", "s", 0, ChatFormatting.GRAY),
	SKILL_CD_CASTING("msg.skill_cd_casting", "Casting", 0, ChatFormatting.AQUA),
	SKILL_CD_PREPARING("msg.skill_cd_preparing", "Preparing", 0, ChatFormatting.YELLOW),
	MALEDICTUS_REVIVE("tooltip.cataclysm.maledictus_revive", "Revive Golem at %s%% HP on fatal hit, with cool down of %s seconds", 2, ChatFormatting.GRAY),
	MALEDICTUS_REVIVE_CD("tooltip.cataclysm.maledictus_revive_cd", " Each piece of other cursium armor or part reduce cooldown by %s seconds and increase revived HP by %s%%.", 2, ChatFormatting.GRAY),
	MALEDICTUS_REVIVE_ACTUAL_CD("tooltip.cataclysm.maledictus_revive_actual_cd", "Actual Cooldown: %s seconds.", 1, ChatFormatting.GRAY),
	MALEDICTUS_REVIVE_IN_CD("tooltip.cataclysm.maledictus_revive_in_cd", "On Cooldown: %s seconds remaining.", 1, ChatFormatting.GRAY),
	APOCALYPTIUM_ARMOR("tooltip.revelation.soul_boost", "+%s%% Soul Repair Efficiency", 1, ChatFormatting.GRAY),
	APOCALYPTIUM_SWORD("tooltip.revelation.soul_reap", "Deal true damage. Gain soul on dealing damage", 0, ChatFormatting.GRAY),
	APOCALYPTIUM_DASH("tooltip.revelation.dash", "Golem can charge against target to perform dash attack", 0, ChatFormatting.GRAY),

	TARGET_UUID_ADD("tooltip.target.uuid_add", "Right click entity to add entity UUID to the list", 0, ChatFormatting.GRAY),
	TARGET_UUID_REMOVE("tooltip.target.uuid_remove", "Sneak right click entity to remove entity UUID from the list", 0, ChatFormatting.GRAY),
	TARGET_TYPE_ADD("tooltip.target.type_add", "Right click entity to add entity type to the list", 0, ChatFormatting.GRAY),
	TARGET_TYPE_REMOVE("tooltip.target.type_remove", "Sneak right click entity to remove entity type from the list", 0, ChatFormatting.GRAY),
	TARGET_NAME("tooltip.target.name", "Rename the item and right click to add the name as entity type or entity type tag to the list", 0, ChatFormatting.GRAY),
	TARGET_DEFAULT("tooltip.target.default", "Default Iron Golem hostile targets: all enemies except creeper.", 0, ChatFormatting.GRAY),
	TARGET_REMOVE("tooltip.target.remove", "Sneak right click to remove last entry from the list", 0, ChatFormatting.GRAY),
	TARGET_SHIFT("tooltip.target.shift", "Press SHIFT to show usage", 0, ChatFormatting.GRAY),
	TARGET_MSG_ADDED("msg.add_target", "Add %s to filter", 1, null),
	TARGET_MSG_REMOVED("msg.remove_target", "Remove %s from filter", 1, null),

	MODE_FOLLOW("tooltip.follow", "Follow", 0, ChatFormatting.AQUA),
	MODE_GUARD("tooltip.guard", "Wander", 0, ChatFormatting.AQUA),
	MODE_STAND("tooltip.stand", "Stand", 0, ChatFormatting.AQUA),
	MODE_WANDER("tooltip.wander", "Wander", 0, ChatFormatting.AQUA),
	MODE_SQUAD("tooltip.squad", "Squad", 0, ChatFormatting.AQUA),
	MODE_PATROL("tooltip.patrol", "Patrol", 0, ChatFormatting.AQUA),
	MODE_FOLLOWING("tooltip.following", "Golem will follow you", 0, ChatFormatting.AQUA),
	MODE_GUARDING("tooltip.guarding", "Golem will wander around (%s, %s, %s)", 3, ChatFormatting.AQUA),
	MODE_STANDING("tooltip.standing", "Golem will stay at (%s, %s, %s)", 3, ChatFormatting.AQUA),
	MODE_WANDERING("tooltip.wandering", "Golem will move freely", 0, ChatFormatting.AQUA),
	MODE_TEAMING("tooltip.team_up", "Golem will follow their captain", 0, ChatFormatting.AQUA),
	MODE_PATROLLING("tooltip.patrolling", "Golem will patrol in a designated way", 0, ChatFormatting.AQUA),
	WAND_SWITCH("wand.switch", "Scroll or use up/down arrow key to switch between modes", 0, ChatFormatting.GRAY),
	WAND_MODE("wand.mode", "Current Mode: %s", 1, ChatFormatting.GOLD),
	WAND_RIGHT("wand.right_click", "On right click:", 0, ChatFormatting.YELLOW),
	WAND_SHIFT("wand.shift_click", "On sneak right click:", 0, ChatFormatting.YELLOW),
	WAND_RETRIEVE_RIGHT("wand.retrieve_right", "Target a faraway golem to retrieve it.", 0, ChatFormatting.GRAY),
	WAND_RETRIEVE_SHIFT("wand.retrieve_shift", "Retrieve all your surrounding golems.", 0, ChatFormatting.GRAY),
	WAND_COMMAND_RIGHT("wand.command_right", "Target a golem to switch modes. Target entity to command nearby golems to attack it.", 0, ChatFormatting.GRAY),
	WAND_COMMAND_SHIFT("wand.command_shift", "Click golem to configure inventory and view stats.", 0, ChatFormatting.GRAY),
	WAND_SUMMON_RIGHT("wand.summon_right", "Summon one golem to a faraway position pointed by the wand.", 0, ChatFormatting.GRAY),
	WAND_SUMMON_SHIFT("wand.summon_shift", "Summon all golems from your inventory.", 0, ChatFormatting.GRAY),
	WAND_RIDER("wand.rider", "Target your dog golem to ride on it. If it's not your golem, you can ride when its owner is riding. When mounted, right click anything to dismount.", 0, ChatFormatting.GRAY),
	WAND_SQUAD("wand.squad", "Click a golem with config to set it as captain. Click a captain to remove its captain status.", 0, ChatFormatting.GRAY),
	CONFIG_CARD("wand.config", "Right click golem to set config. Right click again to remove. When in offhand, wands would only target golems having this config.", 0, ChatFormatting.GRAY),
	CONFIG_INIT("wand.config_init", "Right click to initialize config", 0, ChatFormatting.GRAY),
	CONFIG_OTHER("wand.config_other", "Not your card. You cannot edit it", 0, ChatFormatting.RED),
	PATH("wand.path_record", "Right click block to add to path, right click again to remove. Shift right click to clear. Path forms a cycle.", 0, ChatFormatting.GRAY),
	PATH_ADD("wand.add_node", "Added node to path", 0, null),
	PATH_REMOVE("wand.remove_node", "Removed node from path", 0, null),
	PATH_CLEAR("wand.clear_node", "Removed all nodes from path", 0, null),
	PATH_ERR_DIM("wand.err_dim", "You cannot add nodes across dimension", 0, ChatFormatting.RED),
	PATH_ERR_DIST("wand.err_dist", "You cannot add nodes more than 16 blocks apart", 0, ChatFormatting.RED),
	PATH_COUNT("wand.node_count", "Path has %s nodes", 1, ChatFormatting.GRAY),

	DESTROY_ITEM("msg.destroy_item", "Golem %s destroyed %s items because it finds no place to store.", 2, ChatFormatting.RED),
	DESTROY_EXP("msg.destroy_exp", "Golem %s destroyed %s experience because it finds no place to store.", 2, ChatFormatting.RED),
	CALL_ATTACK("msg.call_attack", "%s Golems will attack %s", 2, null),

	LOADING("config.loading", "Loading...", 0, ChatFormatting.GRAY),
	NO_CONFIG("config.no", "No config card assigned", 0, ChatFormatting.GRAY),
	SUMMON_FAILED("msg.summon_failed", "Failed to summon %s, as target position is too far", 1, ChatFormatting.RED),
	SUMMON_FAR("msg.summon_far", "Summoned %s, at (%s,%s,%s)", 4, ChatFormatting.GOLD),
	RECALL_FAIL("msg.recall_fail", "Golem not found or cannot be recalled now", 0, ChatFormatting.RED),
	RECALL("tooltip.recall", "Recall Golem", 0, null),
	OPEN_EQUIPMENT("tooltip.open_equipment", "Click to open golem equipment", 0, null),

	SLOT_MAIN("slot.main", "Main Hand Slot", 0, ChatFormatting.YELLOW),
	SLOT_OFF("slot.off", "Off Hand Slot", 0, ChatFormatting.YELLOW),
	SLOT_BACKUP("slot.backup", "Secondary Weapon Slot", 0, ChatFormatting.YELLOW),
	SLOT_ARROW("slot.arrow", "Arrow Slot", 0, ChatFormatting.YELLOW),
	SLOT_SHOULDER("slot.shoulder", "Shoulder Equipment Slot", 0, ChatFormatting.YELLOW),
	SLOT_MAIN_DESC("slot.main_desc", "Place weapon here. Accepts anything.", 0, ChatFormatting.GRAY),
	SLOT_MAIN_DESC_METAL("slot.main_desc_metal", "Place metal golem weapon here.", 0, ChatFormatting.GRAY),
	SLOT_BACKUP_DESC("slot.backup_desc", "Place secondary weapons here.", 0, ChatFormatting.GRAY),
	SLOT_BACKUP_INFO("slot.backup_info", "If you have bow and sword, one in main hand and one in backup slot, your golem can switch between them depending on distance to enemies.", 0, ChatFormatting.GRAY),
	SLOT_ARROW_DESC("slot.arrow_desc", "Place arrows here to free up off hand for shields", 0, ChatFormatting.GRAY),
	SLOT_ARMOR("slot.armor", "Armor Slot", 0, ChatFormatting.YELLOW),
	SLOT_SHOULDER_DESC("slot.shoulder_desc", "Place golem shoulder equipment here for a chance to attack on its own.", 0, ChatFormatting.GRAY),
	SLOT_BANNER("slot.banner", "Banner Slot", 0, ChatFormatting.YELLOW),
	SLOT_BANNER_DESC("slot.banner_desc", "Place a banner here to display it on the golem.", 0, ChatFormatting.GRAY),
	SLOT_SKIN("slot.skin", "Skin Slot", 0, ChatFormatting.YELLOW),
	SLOT_SKIN_DESC("slot.skin_desc", "Place a golem skin here to change how the golem looks.", 0, ChatFormatting.GRAY),
	SLOT_ROUTE("slot.route", "Patrol Path Slot", 0, ChatFormatting.YELLOW),
	SLOT_ROUTE_DESC("slot.route_desc", "Place a patrol recorder here to make the golem follow a fixed route.", 0, ChatFormatting.GRAY),
	SLOT_DOG_ARMOR("slot.dog_armor", "Dog Armor Slot", 0, ChatFormatting.YELLOW),
	SLOT_DOG_ARMOR_DESC("slot.dog_armor_desc", "Place dog armor here.", 0, ChatFormatting.GRAY),
	SLOT_ARMOR_DESC("slot.armor_desc", "Place armor here.", 0, ChatFormatting.GRAY),
	SLOT_ARMOR_DESC_METAL("slot.armor_desc_metal", "Place metal golem armor here.", 0, ChatFormatting.GRAY),
	SLOT_OFF_DESC("slot.off_desc", "Place shields or other items here. Also used when dual wielding.", 0, ChatFormatting.GRAY),
	SLOT_OFF_DESC_METAL("slot.off_desc_metal", "Place shields or other items here. Shields are also effective when dual wielding.", 0, ChatFormatting.GRAY),

	CONFIG_SET("config.set", "Golems inserted here will be bound to this config card", 0, null),
	CONFIG_MODE("config.mode", "Default Mode", 0, null),
	CONFIG_POS("config.pos", "Summon to", 0, null),
	CONFIG_LOCK("config.lock", "Lock Interaction", 0, null),
	CONFIG_FOLLOW_DISTANCE("config.follow_distance", "Follow Distance", 0, null),
	CONFIG_STOP_DISTANCE("config.stop_distance", "Stop Distance", 0, null),
	CONFIG_TELEPORT_DISTANCE("config.teleport_distance", "Teleport Back Distance", 0, null),
	CONFIG_WANDER_RADIUS("config.wander_radius", "Wander Radius", 0, null),
	CONFIG_DEFAULT_VALUE("config.default_value", "Default: %s", 1, null),
	CONFIG_FOLLOW_DISTANCE_TOOLTIP("config.follow_distance_tooltip", "Distance at which the golem starts following its follow target.", 0, null),
	CONFIG_STOP_DISTANCE_TOOLTIP("config.stop_distance_tooltip", "Distance at which the golem stops approaching its follow target.", 0, null),
	CONFIG_TELEPORT_DISTANCE_TOOLTIP("config.teleport_distance_tooltip", "If the golem is farther than this from its follow target, it teleports back to the target.", 0, null),
	CONFIG_WANDER_RADIUS_TOOLTIP("config.wander_radius_tooltip", "Activity radius before the golem wanders back to its origin in wander mode.", 0, null),
	CONFIG_LOCK_TOOLTIP("config.lock_tooltip", "Once locked, the golem cannot be interacted with", 0, null),
	CONFIG_TO_POSITION("config.pos_original", "Original Position", 0, ChatFormatting.AQUA),
	CONFIG_TO_TARGET("config.pos_target", "Pointed Position", 0, ChatFormatting.AQUA),
	CONFIG_MODE_TOOLTIP("config.mode_tooltip", "The default mode golem will take when summoned. Does not affect golem in world already. Retrieved golems will take this mode instead of old mode when summoned.", 0, null),
	CONFIG_TO_POSITION_TOOLTIP("config.pos_original_tooltip", "If golem is retrieved, summon this golem to the original position. It would not take effect if the golem is fresh. If the original position is too far away, summon would fail.", 0, null),
	CONFIG_TO_TARGET_TOOLTIP("config.pos_target_tooltip", "Summon golem to the position player points to.", 0, null),
	CONFIG_INDEPENDENT("config.independent", "Independent Config", 0, ChatFormatting.AQUA),
	CONFIG_STATE_HEAD("config.state", "Current state: %s", 1, null),
	CONFIG_STATE_HAS_CARD("config.state_has_card", "Bound: %s", 1, null),
	CONFIG_STATE_NO_CARD("config.state_no_card", "No config card bound", 0, null),
	CONFIG_STATE_CHANGED("config.state_changed", "Changed", 0, null),
	CONFIG_STATE_UNCHANGED("config.state_unchanged", "Unchanged", 0, null),
	CONFIG_CHOICE("config.choice", "Config Choice", 0, null),
	CONFIG_FOLLOW_CARD("config.follow_card", "Follow Config Card", 0, ChatFormatting.AQUA),
	CONFIG_FOLLOW_CARD_TOOLTIP("config.follow_card_tooltip", "No change; follow the config card's setting", 0, null),
	CONFIG_KITING_MODE("config.kiting_mode", "Kiting Mode", 0, null),
	CONFIG_KITING_ALWAYS("config.kiting_always", "Always", 0, ChatFormatting.AQUA),
	CONFIG_KITING_DISABLED("config.kiting_disabled", "Disabled", 0, ChatFormatting.AQUA),
	CONFIG_KITING_DEFAULT_TOOLTIP("config.kiting_default_tooltip", "Keep distance from the target when the golem's entity reach is long enough, otherwise do not kite.", 0, null),
	CONFIG_KITING_ALWAYS_TOOLTIP("config.kiting_always_tooltip", "Always keep distance from the target.", 0, null),
	CONFIG_KITING_DISABLED_TOOLTIP("config.kiting_disabled_tooltip", "Never kite under any circumstances. Fight to the death.", 0, null),
	CONFIG_TARGETING_MODE("config.targeting_mode", "Targeting Mode", 0, null),
	CONFIG_TARGETING_SELF("config.targeting_self", "Nearest to Golem", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_OWNER("config.targeting_owner", "Nearest to Owner", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_HIGHEST_HEALTH("config.targeting_highest_health", "Highest Health", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_LOWEST_HEALTH("config.targeting_lowest_health", "Lowest Health", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_BOSS("config.targeting_boss", "Boss Priority", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_NON_BOSS("config.targeting_non_boss", "Non-Boss Priority", 0, ChatFormatting.AQUA),
	CONFIG_TARGETING_DEFAULT_TOOLTIP("config.targeting_default_tooltip", "Default golem targeting", 0, null),
	CONFIG_TARGETING_SELF_TOOLTIP("config.targeting_self_tooltip", "Prioritize the target closest to the golem", 0, null),
	CONFIG_TARGETING_OWNER_TOOLTIP("config.targeting_owner_tooltip", "Prioritize the target closest to the golem's owner", 0, null),
	CONFIG_TARGETING_HIGHEST_HEALTH_TOOLTIP("config.targeting_highest_health_tooltip", "Prioritize the target with the highest current health", 0, null),
	CONFIG_TARGETING_LOWEST_HEALTH_TOOLTIP("config.targeting_lowest_health_tooltip", "Prioritize the target with the lowest current health", 0, null),
	CONFIG_TARGETING_BOSS_TOOLTIP("config.targeting_boss_tooltip", "Prioritize boss targets", 0, null),
	CONFIG_TARGETING_NON_BOSS_TOOLTIP("config.targeting_non_boss_tooltip", "Prioritize non-boss targets", 0, null),
	CONFIG_SCREEN_SHAKE("config.screen_shake", "Screen Shake", 0, null),
	CONFIG_SCREEN_SHAKE_REDUCED("config.screen_shake_reduced", "Reduced", 0, ChatFormatting.AQUA),
	CONFIG_SCREEN_SHAKE_OFF("config.screen_shake_off", "Off", 0, ChatFormatting.AQUA),
	CONFIG_SCREEN_SHAKE_TOOLTIP("config.screen_shake_tooltip", "Screen shake amplitude caused by golem skills", 0, null),

	UI_WHITELIST("config.whitelist", "Using whitelist. Click to switch to blacklist.", 0, null),
	UI_BLACKLIST("config.blacklist", "Using blacklist. Click to switch to whitelist.", 0, null),
	UI_MATCH_ITEM("config.match_item", "Match item only. Click to match NBT.", 0, null),
	UI_MATCH_TAG("config.match_tag", "Match item and NBT. Click to match item only.", 0, null),
	UI_TARGET_HOSTILE("config.hostile", "Hostile List", 0, null),
	UI_TARGET_FRIENDLY("config.friendly", "Friendly List", 0, null),
	UI_TARGET_RESET("config.reset", "Reset", 0, null),
	CONFIG_ROUTE_HINT_LINE1("config.route_hint_line1", "Drag: rotate · Right: pan", 0, null),
	CONFIG_ROUTE_HINT_LINE2("config.route_hint_line2", "Wheel: zoom · Middle: reset", 0, null),

	TAB_TOGGLE("tab.toggle", "General Config", 0, null),
	TAB_PARAM("tab.param", "Parameter Config", 0, null),
	TAB_PICKUP("tab.pickup", "Pickup Filter Config", 0, null),
	TAB_TARGET("tab.target", "Target Filter Config", 0, null),
	TAB_PATH("tab.path", "Patrol Path Config", 0, null),
	TAB_EQUIPMENT("tab.equipment", "Golem Equipments", 0, null),
	TAB_ATTRIBUTE("tab.attribute", "Golem Attributes", 0, null),

	TAB_UPGRADES("tab.upgrades", "Golem Upgrades", 0, null),
	TAB_DISINTEGRATE("tab.disintegrate", "Substitute & Disassemble", 0, null),
	TAB_DISINTEGRATE_SIMPLE("tab.disintegrate_simple", "Part Substitute", 0, null),
	TAB_ASSEMBLE("tab.assemble", "Craft & Assemble", 0, null),
	UI_BATCH_ON("tooltip.batch_on", "Batch Craft: ON (Shift-click crafts until materials are used up)", 0, null),
	UI_BATCH_OFF("tooltip.batch_off", "Batch Craft: OFF (Shift-click crafts one at a time)", 0, null),
	UI_PUT_GOLEM("gui.hint.put_golem", "Place golem here", 0, null),
	UI_PUT_TEMPLATE("gui.hint.put_template", "Place golem template here", 0, null),
	UI_PUT_PART("gui.hint.put_part", "Place golem part here", 0, null),
	UI_PUT_PART_MAT("gui.hint.put_part_mat", "Place golem part or material here", 0, null),
	UI_PUT_UPGRADE("gui.hint.put_upgrade", "Place upgrade here", 0, null),
	UI_NO_UPGRADE("gui.no_upgrade", "No upgrades", 0, null),
	UI_SKILL_TITLE("gui.skill_title", "Golem Skills / Upgrades", 0, null),
	UI_SUB_TEMPLATE("tooltip.sub_template", "Insufficient golem templates", 0, ChatFormatting.RED),
	UI_SUB_MAT("tooltip.sub_material", "Insufficient material", 0, ChatFormatting.RED),
	UI_NO_SLOT("tooltip.no_slot", "Removing this upgrade will result in insufficient slot", 0, ChatFormatting.RED),
	UI_SIMPLE_NO_TAKE("tooltip.no_take_upgrade", "This table does not allow removing upgrades", 0, ChatFormatting.RED),
	UI_REMOVE_TEMPLATE("tooltip.remove_template", "Upgrade Template cannot be removed here", 0, ChatFormatting.RED),
	UI_DISINTEGRATE("tooltip.disintegrate", "Disassemble the Golem", 0, null),
	UI_RETURN_ITEMS("tooltip.return_items", "Returns the following items on disassembly:", 0, null),
	UI_RETURN_MANY("tooltip.return_many", "Returns %s items on disassembly", 1, null),
	UI_FIX_FIRST("tooltip.fix_first", "Fix the golem before disassembly!", 0, ChatFormatting.RED),
	UI_SUB_SLOT("tooltip.sub_slot", "Insufficient slot on part replacement", 0, ChatFormatting.RED),
	UI_SUB_INGOT("tooltip.sub_ingot", "On body replacement, each expansion template costs 1 body material. Requires:", 0, null),
	UI_DIFF_STAT("tooltip.diff_stat", "Stat/Modifier Diff:", 0, null),

	TAB_ALIVE("tab.tracker_alive", "Golems in World", 0, null),
	TAB_DEAD("tab.tracker_dead", "Golem Death Record", 0, null),
	TAB_RETRIEVE("tab.tracker_retrieve", "Returned to Inventory", 0, null),

	BOT_MANA("msg.botania_mana", "Mana: %s/%s", 2, null),
	BOT_NO_RING("msg.botania_no_ring", "No Band of Mana Equipped", 0, null),

	TRACKER_PRESENT("tracker.present", "Loaded", 0, null),
	TRACKER_TIME("tracker.time", "Unloaded", 0, null),
	TRACKER_DIM("tracker.dim", "Dimension: %s", 1, null),
	TRACKER_POS("tracker.pos", "Position: (%s,%s,%s)", 3, null),
	TRACKER_ALIVE("tracker.alive", "Alive", 0, null),
	TRACKER_RETRIEVED("tracker.retrieved", "Retrieved", 0, null),
	TRACKER_RETRIEVED_OTHER("tracker.retrieved_other", "Retrieved by %s", 1, null),
	TRACKER_KILLED("tracker.killed", "Killed by %s", 1, null),
	TRACKER_RECYCLE_KILLED("tracker.recycle_killed", "Killed by %s (with recycle upgrade)", 1, null),
	TRACKER_DIED("tracker.dead", "Dead", 0, null),
	TRACKER_RECYCLE_DIED("tracker.recycle_dead", "Dead (with recycle upgrade)", 0, null),
	TRACKER_INVENTORY("tracker.inventory", "To Inventory", 0, null),
	TRACKER_ENDER("tracker.ender", "To Ender Backpack", 0, null),
	TRACKER_DIMENSIONAL("tracker.dimensional", "To Dimensional Backpack", 0, null),
	TRACKER_DIST("tracker.dist", "Distance: %s blocks", 1, null),
	TRACKER_RIDDEN_BY("tracker.ridden_by", "Ridden by:", 0, null),
	TRACKER_RIDING("tracker.riding", "Riding: %s", 1, null),

	MAID_SKIN_BUTTON("tooltip.maid_skin_button", "Change skin: Maid (Right-click to reset)", 0, null),
	MAID_SOUND_BUTTON("tooltip.maid_sound_button", "Change maid sound pack (Right-click to reset)", 0, null),
	PLAYER_SKIN_BUTTON("tooltip.player_skin_button", "Change skin: Player/Texture (Right-click to reset)", 0, null),
	PLAYER_SKIN_TITLE("gui.player_skin", "Player/Skin Texture", 0, null),
	PLAYER_SKIN_CONFIRM("gui.player_skin.confirm", "Confirm", 0, null),
	PLAYER_SKIN_CANCEL("gui.player_skin.cancel", "Cancel", 0, null),
	PLAYER_SKIN_HINT("gui.player_skin.hint", "Enter player name or resource pack texture path", 0, null),
	;

	private final String key, def;
	private final int arg;
	private final ChatFormatting format;


	MGLangData(String key, String def, int arg, @Nullable ChatFormatting format) {
		this.key = ModularGolems.MODID + "." + key;
		this.def = def;
		this.arg = arg;
		this.format = format;
	}

	public String key() {
		return key;
	}

	public static String asId(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	public static MutableComponent getTranslate(String s) {
		return Component.translatable(ModularGolems.MODID + "." + s);
	}

	public MutableComponent get(Object... args) {
		if (args.length != arg)
			throw new IllegalArgumentException("for " + name() + ": expect " + arg + " parameters, got " + args.length);
		MutableComponent ans = Component.translatable(key, args);
		if (format != null) {
			return ans.withStyle(format);
		}
		return ans;
	}

	public static void genLang(RegistrateLangProvider pvd) {
		for (MGLangData lang : MGLangData.values()) {
			pvd.add(lang.key, lang.def);
		}
		pvd.add("attribute.name.golem_regen", "Golem Regen");
		pvd.add("attribute.name.golem_sweep", "Sweep Range");
		pvd.add("attribute.name.golem_size", "Golem Size");
		pvd.add("attribute.name.golem_jump", "Golem Jump Strength");
		pvd.add("attribute.name.dynamic_reduction", "Dynamic Reduction Time");
		pvd.add("attribute.name.charge_damage", "Charge Damage");

		// 音效字幕（英文本惯用半角 ": "）
		pvd.add("subtitles.modulargolems.golem_summon", "Golem: Summon");
		pvd.add("subtitles.modulargolems.golem_idle", "Golem: Idle");

		pvd.add("golem_material." + ModularGolems.MODID + ".copper", "Copper");
		pvd.add("golem_material." + ModularGolems.MODID + ".iron", "Iron");
		pvd.add("golem_material." + ModularGolems.MODID + ".gold", "Gold");
		pvd.add("golem_material." + ModularGolems.MODID + ".netherite", "Netherite");
		pvd.add("golem_material." + ModularGolems.MODID + ".sculk", "Sculk");

		// unprefixed on purpose: GolemType#describeByMaterial builds "golem_type.<ns>.<path>.named"
		// without the modid, same as the golem_type entries above. The enum constructor prepends
		// the modid to every key, so these must stay out of the enum or they end up doubled.
		pvd.add("golem_type." + ModularGolems.MODID + ".metal_golem.named", "%s Golem");
		pvd.add("golem_type." + ModularGolems.MODID + ".humanoid_golem.named", "%s Humanoid Golem");
		pvd.add("golem_type." + ModularGolems.MODID + ".dog_golem.named", "%s Dog Golem");

		pvd.add("curios.identifier.golem_skin", "Humanoid Golem Skin");
		pvd.add("curios.identifier.golem_route", "Golem Patrol Path");

		CompatManager.dispatchGenLang(pvd);

		for (var type : MetalGolemPartType.values()) {
			String name = type.name().toLowerCase(Locale.ROOT);
			pvd.add("golem_part.metal_golem." + name, RegistrateLangProvider.toEnglishName(name) + ": %s");
			String text = RegistrateLangProvider.toEnglishName(name);
			if (type == MetalGolemPartType.LEFT || type == MetalGolemPartType.RIGHT)
				text = "Arm";
			pvd.add("golem_part_name.metal_golem." + name, " " + text);
		}
		for (var type : HumanoidGolemPartType.values()) {
			String name = type.name().toLowerCase(Locale.ROOT);
			pvd.add("golem_part.humanoid_golem." + name, RegistrateLangProvider.toEnglishName(name) + ": %s");
			pvd.add("golem_part_name.humanoid_golem." + name, " " + RegistrateLangProvider.toEnglishName(name));
		}
		for (var type : DogGolemPartType.values()) {
			String name = type.name().toLowerCase(Locale.ROOT);
			pvd.add("golem_part.dog_golem." + name, RegistrateLangProvider.toEnglishName(name) + ": %s");
			pvd.add("golem_part_name.dog_golem." + name, " " + RegistrateLangProvider.toEnglishName(name));
		}

		PatchouliLang.genLang(pvd);

		pvd.add("task.modulargolems.summon_golems", "Golem Summoner");
		pvd.add("task.modulargolems.summon_golems.desc", "Maid will summon golems to attack surrounding hostile mobs");
		pvd.add("task.modulargolems.summon_golems.condition.has_golem_wand", "Hold Omnipotent Wand");

		pvd.add("top." + ModularGolems.MODID + ".maid_model", "Maid Skin: %s");
		pvd.add("config.jade.plugin_" + ModularGolems.MODID + ".maid_model", "Maid Skin");

		pvd.add("top." + ModularGolems.MODID + ".player_skin", "Player Skin: %s");
		pvd.add("top." + ModularGolems.MODID + ".file_skin", "File Skin: %s");
		pvd.add("config.jade.plugin_" + ModularGolems.MODID + ".player_skin", "Player/File Skin");

		pvd.add("jei.modulargolems.golem_part_drop", "Golem Part Drops");
		pvd.add("golem_material.modulargolems.empty", "Blank");

		pvd.add("key.categories.modulargolems", "Modular Golems");
		pvd.add("key.modulargolems.omni_wand_key.command", "Omnipotent Wand: Command");
		pvd.add("key.modulargolems.omni_wand_key.retrieval", "Omnipotent Wand: Retrieval");
		pvd.add("key.modulargolems.omni_wand_key.summon", "Omnipotent Wand: Summon");
		pvd.add("key.modulargolems.omni_wand_key.rider", "Omnipotent Wand: Rider");
		pvd.add("key.modulargolems.omni_wand_key.squad", "Omnipotent Wand: Squad");

	}

}

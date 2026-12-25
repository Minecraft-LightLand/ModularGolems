package dev.xkmc.modulargolems.compat.materials.botania;

import com.tterrag.registrate.util.entry.RegistryEntry;

import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;
import dev.xkmc.modulargolems.content.core.StatFilterType;

public class BotCompatRegistry {
	public static final RegistryEntry<ManaMendingModifier> MANA_MENDING;
	public static final RegistryEntry<ManaBoostModifier> MANA_BOOSTING;
	public static final RegistryEntry<ManaProductionModifier> MANA_PRODUCTION;
	public static final RegistryEntry<ManaBurstModifier> MANA_BURST;
	public static final RegistryEntry<PixieAttackModifier> PIXIE_ATTACK;
	public static final RegistryEntry<PixieCounterattackModifier> PIXIE_COUNTERATTACK;

	static {
		MANA_MENDING = reg("mana_mending", () -> new ManaMendingModifier(StatFilterType.HEALTH, ManaMendingModifier.MAX_LEVEL), "Get %s regeneration at a %s mana/hp efficiency");
		MANA_BOOSTING = reg("mana_boosting", () -> new ManaBoostModifier(StatFilterType.ATTACK, ManaBoostModifier.MAX_LEVEL), "Deal %s extra damage costing %s mana");
		MANA_PRODUCTION = reg("mana_production", () -> new ManaProductionModifier(StatFilterType.HEALTH, ManaProductionModifier.MAX_LEVEL), "Generate %s mana per second");
		MANA_BURST = reg("mana_burst", () -> new ManaBurstModifier(StatFilterType.ATTACK, ManaBurstModifier.MAX_LEVEL), "Shoot mana burst toward faraway targets dealing %s attack damage, costing %s mana");
		PIXIE_ATTACK = reg("pixie_attack", () -> new PixieAttackModifier(StatFilterType.ATTACK, PixieAttackModifier.MAX_LEVEL), "Summon a pixie with a %s chance when attacking. Pixie damage +%s.");
		PIXIE_COUNTERATTACK = reg("pixie_counterattack", () -> new PixieCounterattackModifier(StatFilterType.HEALTH, PixieCounterattackModifier.MAX_LEVEL), "Summon a pixie with a %s chance when attacked.");
	}

	public static void register() {
	}

}

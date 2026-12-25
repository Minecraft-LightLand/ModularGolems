package dev.xkmc.modulargolems.compat.materials.blazegear;

import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.modulargolems.content.core.StatFilterType;

import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

public class BGCompatRegistry {

	public static final RegistryEntry<BlazingModifier> BLAZING;

	static {
		BLAZING = reg("blazing", () -> new BlazingModifier(StatFilterType.MASS, 3), "Shoot fireballs when approaching target.");
	}

	public static void register() {

	}

}

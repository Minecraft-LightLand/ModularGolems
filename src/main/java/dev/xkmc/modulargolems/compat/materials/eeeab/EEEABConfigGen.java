package dev.xkmc.modulargolems.compat.materials.eeeab;

import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemModifiers;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.data.DataGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

public class EEEABConfigGen extends ConfigDataProvider {

	public EEEABConfigGen(DataGenerator generator) {
		super(generator, "Golem Config for EEEAB");
	}

	@Override
	public void add(Collector map) {
		map.add(ModularGolems.MATERIALS, new ResourceLocation(EEEABDispatch.MODID, "realm"), new GolemMaterialConfig()
				.addMaterial(new ResourceLocation(EEEABDispatch.MODID, "realm"),
						Ingredient.of(EEEABCompatRegistry.REALM_CONSTRUCT.get()),
						Ingredient.of(EEEABCompatRegistry.REALM_CUBE.get()))
				.addStat(GolemTypes.STAT_HEALTH.get(), 400)
				.addStat(GolemTypes.STAT_ATTACK.get(), 20)
				.addStat(GolemTypes.STAT_SWEEP.get(), 2)
				.addStat(GolemTypes.STAT_ATKKB.get(), 1)
				.addStat(GolemTypes.STAT_DR.get(), 2)
				.addStat(GolemTypes.STAT_KBRES.get(), 1.5)
				.addModifier(GolemModifiers.DYNAMIC_REDUCTION.get(), 1)
				.addModifier(GolemModifiers.FIRE_IMMUNE.get(), 1)
				.addModifier(GolemModifiers.DAMAGE_CAP.get(), 2)
				.addModifier(EEEABCompatRegistry.ANNIHILATION_MISSILE.get(), 1)
				// Annihilator Laser 属于 Annihilator 傀儡；Annihilator 傀儡未实装，暂时给界域傀儡使用
				.addModifier(EEEABCompatRegistry.ANNIHILATOR_LASER.get(), 1)
				.addModifier(EEEABCompatRegistry.REALM_WARDEN_BLADE.get(), 1)
				.addModifier(EEEABCompatRegistry.REALM_WARDEN_JUMP_SMASH.get(), 1)
				.end()

		);
	}

}
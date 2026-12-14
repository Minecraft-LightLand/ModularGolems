package dev.xkmc.modulargolems.compat.materials.create.modifier;

import dev.xkmc.l2library.base.effects.api.InherentEffect;
import dev.xkmc.l2library.util.math.MathHelper;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

public class MechMobileEffect extends InherentEffect {

	public static final UUID UUID = MathHelper.getUUIDFromString("modulargolems:mech_mobility");

	public MechMobileEffect(MobEffectCategory category, int color) {
		super(category, color);
		addAttributeModifier(Attributes.MOVEMENT_SPEED, UUID.toString(), 0.2, AttributeModifier.Operation.MULTIPLY_BASE);
	}

	@Override
	public double getAttributeModifierValue(int lv, AttributeModifier val) {
		return MGConfig.COMMON.mechSpeed.get() * (lv + 1);
	}

}

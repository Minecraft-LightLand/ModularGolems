package dev.xkmc.modulargolems.mixin.compat.legendary;

import net.miauczel.legendary_monsters.entity.AnimatedMonster.Projectile.Tornado;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(Tornado.class)
public abstract class TornadoStepMixin {

	public float maxUpStep() {
		return 1.0F;
	}

}

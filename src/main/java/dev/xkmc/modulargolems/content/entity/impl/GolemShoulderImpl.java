package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.item.ranged.CannonPoseUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.phys.Vec3;

public interface GolemShoulderImpl extends GolemImplBase, NeutralMob {

	/**
	 * Where a shoulder mounted weapon should aim at, as an offset from this entity. Golem types
	 * tracking their own aim point override this, otherwise it falls back to the current target.
	 */
	default Vec3 getTargetAimPos() {
		LivingEntity target = getTarget();
		if (target == null) return Vec3.ZERO;
		return target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(asGolem().position());
	}

	/**
	 * Tick count of the shoulder weapon deploy animation, or a negative value when it is not
	 * deploying. Golem types with a shoulder weapon drive this from their own anim state.
	 */
	default int getShoulderAnimStarting() {
		return -1;
	}

	/**
	 * Tick count of the shoulder weapon retract animation, or a negative value when it is not
	 * retracting.
	 */
	default int getShoulderAnimEnding() {
		return -1;
	}

	/**
	 * Aim pose for a shoulder cannon using the given base pose. Golem types that mount the weapon
	 * differently override this with their own pose.
	 */
	default CannonPoseUtil getCannonPose(CannonPoseUtil base) {
		return base;
	}


}

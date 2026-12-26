package dev.xkmc.modulargolems.compat.materials.eeeab;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;

/**
 * Proxy wrapping all EEEAB calls with try-catch.
 * Golem modifiers should only call this class, never {@code com.eeeab.*} directly.
 * Reference: {@code LMProxy} / {@code LMProxyImpl}
 * <p>
 * Failures are logged rather than swallowed: every call here reaches an optional dependency across a
 * version boundary, so a silent catch turns "the version changed" into "the skill silently does
 * nothing" with nothing in the log to point at it.
 */
public class EEEABProxy {

	private static final Logger LOGGER = LogManager.getLogger(EEEABProxy.class);

	private static void failed(String call, Throwable t) {
		LOGGER.warn("EEEAB call {} failed, EEEAB version or mapping changed", call, t);
	}

	public static void spawnGuardianBladeBurst(LivingEntity golem) {
		try {
			EEEABProxyImpl.spawnGuardianBladeBurst(golem);
		} catch (Throwable t) {
			failed("spawnGuardianBladeBurst", t);
		}
	}

	@Nullable
	public static Entity spawnGuardianLaser(LivingEntity golem, int lv) {
		try {
			return EEEABProxyImpl.spawnGuardianLaser(golem, lv);
		} catch (Throwable t) {
			failed("spawnGuardianLaser", t);
			return null;
		}
	}

	public static void shootAnnihilatorMissileOne(LivingEntity golem, LivingEntity target, boolean right) {
		try {
			EEEABProxyImpl.shootAnnihilatorMissileOne(golem, target, right);
		} catch (Throwable t) {
			failed("shootAnnihilatorMissileOne", t);
		}
	}

	/** 界域头盔：接管已发射导弹的追踪（照腾炎头盔对火球的做法）。 */
	public static void steerAnnihilationMissiles(AbstractGolemEntity<?, ?> golem, LivingEntity main) {
		try {
			EEEABProxyImpl.steerAnnihilationMissiles(golem, main);
		} catch (Throwable t) {
			failed("steerAnnihilationMissiles", t);
		}
	}

	/** 该实体是不是界域戍卫射出的歼灭导弹。 */
	public static boolean isAnnihilationMissile(Entity e) {
		try {
			return EEEABProxyImpl.isAnnihilationMissile(e);
		} catch (Throwable t) {
			failed("isAnnihilationMissile", t);
			return false;
		}
	}

	@Nullable
	public static Entity spawnAnnihilatorLaser(LivingEntity golem) {
		try {
			return EEEABProxyImpl.spawnAnnihilatorLaser(golem);
		} catch (Throwable t) {
			failed("spawnAnnihilatorLaser", t);
			return null;
		}
	}

	public static void spawnElectromagneticBurst(LivingEntity caster, LivingEntity anchor, int lv) {
		try {
			EEEABProxyImpl.spawnElectromagneticBurst(caster, anchor, lv);
		} catch (Throwable t) {
			failed("spawnElectromagneticBurst", t);
		}
	}

	public static void realmWardenJumpSmashServerEffect(LivingEntity golem, Vec3 pos, float scale, boolean secondPhase) {
		try {
			EEEABProxyImpl.realmWardenJumpSmashServerEffect(golem, pos, scale, secondPhase);
		} catch (Throwable t) {
			failed("realmWardenJumpSmashServerEffect", t);
		}
	}

	public static void realmWardenJumpSmashClientEffect(LivingEntity golem, Vec3 pos, float scale, float yBlockPtcScale,
			boolean dust, boolean ring, double[] angles, boolean secondPhase) {
		try {
			EEEABProxyImpl.realmWardenJumpSmashClientEffect(golem, pos, scale, yBlockPtcScale, dust, ring, angles, secondPhase);
		} catch (Throwable t) {
			failed("realmWardenJumpSmashClientEffect", t);
		}
	}

	public static void realmWardenJumpSmashDerivedEffect(LivingEntity golem, Vec3 pos) {
		try {
			EEEABProxyImpl.realmWardenJumpSmashDerivedEffect(golem, pos);
		} catch (Throwable t) {
			failed("realmWardenJumpSmashDerivedEffect", t);
		}
	}

	@Nullable
	public static Entity realmWardenLeapTelegraph(LivingEntity golem, Vec3 pos, boolean secondPhase, float radius, float scale) {
		try {
			return EEEABProxyImpl.realmWardenLeapTelegraph(golem, pos, secondPhase, radius, scale);
		} catch (Throwable t) {
			failed("realmWardenLeapTelegraph", t);
			return null;
		}
	}

	public static void realmWardenLeapImpactEffect(LivingEntity golem, boolean slam) {
		try {
			EEEABProxyImpl.realmWardenLeapImpactEffect(golem, slam);
		} catch (Throwable t) {
			failed("realmWardenLeapImpactEffect", t);
		}
	}

	public static void realmWardenLeapLandingFull(LivingEntity golem, float scale, float dustSpeed, float effectScale,
			double[] angles, boolean secondPhase) {
		try {
			EEEABProxyImpl.realmWardenLeapLandingFull(golem, scale, dustSpeed, effectScale, angles, secondPhase);
		} catch (Throwable t) {
			failed("realmWardenLeapLandingFull", t);
		}
	}

	public static void realmWardenLeapLandingEffect(LivingEntity golem, boolean secondPhase, boolean slam) {
		try {
			EEEABProxyImpl.realmWardenLeapLandingEffect(golem, secondPhase, slam);
		} catch (Throwable t) {
			failed("realmWardenLeapLandingEffect", t);
		}
	}

	public static void realmWardenLeapShock(LivingEntity golem) {
		try {
			EEEABProxyImpl.realmWardenLeapShock(golem);
		} catch (Throwable t) {
			failed("realmWardenLeapShock", t);
		}
	}

	public static void realmWardenLeapRingShockWave(LivingEntity golem) {
		realmWardenLeapRingShockWave(golem, golem);
	}

	public static void realmWardenLeapRingShockWave(LivingEntity caster, LivingEntity anchor) {
		try {
			EEEABProxyImpl.realmWardenLeapRingShockWave(caster, anchor);
		} catch (Throwable t) {
			failed("realmWardenLeapRingShockWave", t);
		}
	}

	@Nullable
	public static Entity annihilatorInfraredRay(LivingEntity golem) {
		try {
			return EEEABProxyImpl.annihilatorInfraredRay(golem);
		} catch (Throwable t) {
			failed("annihilatorInfraredRay", t);
			return null;
		}
	}

	public static void annihilatorInfraredRayUpdate(Entity ray, LivingEntity golem) {
		try {
			EEEABProxyImpl.annihilatorInfraredRayUpdate(ray, golem);
		} catch (Throwable t) {
			failed("annihilatorInfraredRayUpdate", t);
		}
	}

	public static void realmWardenLeapExplosion(LivingEntity golem, boolean secondPhase) {
		try {
			EEEABProxyImpl.realmWardenLeapExplosion(golem, secondPhase);
		} catch (Throwable t) {
			failed("realmWardenLeapExplosion", t);
		}
	}

	public static void realmWardenLeapSurgeRing(LivingEntity golem) {
		try {
			EEEABProxyImpl.realmWardenLeapSurgeRing(golem);
		} catch (Throwable t) {
			failed("realmWardenLeapSurgeRing", t);
		}
	}

	public static void realmWardenLeapImpactDamage(LivingEntity golem, LivingEntity target, float damage,
			int disableShieldTime, boolean bypassArmor, boolean secondPhase) {
		try {
			EEEABProxyImpl.realmWardenLeapImpactDamage(golem, target, damage, disableShieldTime, bypassArmor, secondPhase);
		} catch (Throwable t) {
			failed("realmWardenLeapImpactDamage", t);
		}
	}

	/** 歼击者锯刃的命中音效 + 斩击粒子（{@code CHAINSWORD_HIT_CUT} / {@code HIT_CUT}）。 */
	public static void chainswordHitEffect(LivingEntity golem, Vec3 pos, float speed) {
		try {
			EEEABProxyImpl.chainswordHitEffect(golem, pos, speed);
		} catch (Throwable t) {
			failed("chainswordHitEffect", t);
		}
	}

	/** 谴雷战斧的「左键近战命中」音效（{@code giant_axe_hit}）。 */
	public static void giantAxeHitSound(LivingEntity golem, Vec3 pos) {
		try {
			EEEABProxyImpl.giantAxeHitSound(golem, pos);
		} catch (Throwable t) {
			failed("giantAxeHitSound", t);
		}
	}

}
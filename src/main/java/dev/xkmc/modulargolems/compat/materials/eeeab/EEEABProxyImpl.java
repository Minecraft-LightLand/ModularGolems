package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.eeeab.eeeabsmobs.sever.entity.effect.EntityCameraShake;
import dev.xkmc.modulargolems.content.capability.GolemScreenShakeMode;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntityElectromagnetic;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntityGuardianBlade;
import dev.xkmc.modulargolems.mixin.compat.AnnihilatorMissileTargetAccessor;
import dev.xkmc.modulargolems.compat.materials.eeeab.client.EEEABClientFx;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntityInfraredRay;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntitySurge;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntityTelegraph;
import com.eeeab.eeeabsmobs.sever.entity.util.ModEntityUtils;
import com.eeeab.eeeabsmobs.sever.entity.effect.projectile.EntityAnnihilatorMissile;
import com.eeeab.eeeabsmobs.sever.entity.util.damage.ModDamageSource;
import com.eeeab.eeeabsmobs.sever.entity.util.ShockWaveUtils;
import com.eeeab.eeeabsmobs.sever.init.EffectInit;
import com.eeeab.eeeabsmobs.sever.init.ParticleInit;
import com.eeeab.eeeabsmobs.sever.init.SoundInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;


/**
 * Actual EEEAB implementations. All direct references to {@code com.eeeab.*} must stay here.
 * Called via {@link EEEABProxy} with try-catch.
 * Reference: {@code LMProxyImpl} for legendarymonsters.
 * <p>
 * This class runs on the server, so it must never mention a {@code com.eeeab.eeeabsmobs.client.*}
 * type inside a method body: the dedicated server has no {@code net.minecraft.client.*}.
 * type inside a method body: the dedicated server has no {@code net.minecraft.client.*} and the
 * first such call throws. Client side visuals live in {@link EEEABClientFx} and are reached through
 * an {@code isClientSide} check that returns before the call.
 */
public class EEEABProxyImpl {

	/**
	 * 歼击者锯刃命中：在命中点播放 {@code item.chainsword.cut_hit} 音效并喷 {@code HIT_CUT} 粒子。
	 * 参数对齐 eeeab 的 {@code ServerEventHandler}：音量 0.5、音调 0.9（对应撕裂 0 层），
	 * 粒子用 count=0 + 三个方向速度 1.0（此处的 count 为 0 时方向参数表示速度）。
	 * <p>
	 * 音效播在命中点而非傀儡身上：锯刃的打击点在目标处，玩家听到的方位才对。
	 */
	public static void chainswordHitEffect(LivingEntity golem, Vec3 pos, float speed) {
		Level level = golem.level();
		if (level.isClientSide) return;
		level.playSound(null, pos.x, pos.y, pos.z, SoundInit.CHAINSWORD_HIT_CUT.get(),
				SoundSource.PLAYERS, 0.5F, 0.9F);
		if (level instanceof ServerLevel sl) {
			sl.sendParticles(ParticleInit.HIT_CUT.get(), pos.x, pos.y, pos.z,
					0, 1.0D, 1.0D, 1.0D, speed);
		}
	}

	/**
	 * 谴雷战斧「左键近战命中」音效：{@code giant_axe_hit}（实际素材是
	 * {@code eeeabsmobs:effect/anvil_land}，靠 0.2 的低音调压成沉闷的巨斧砸击感）。
	 * <p>
	 * 参数对齐 eeeab 的 {@code ItemDoomboltAxe#hurtEnemy}：音量 1.0、音调 0.2。
	 * 注意不要用 {@code DOOMBOLTAXE_HIT}——那是投掷出去的斧头命中目标时的穿刺音
	 * （{@code EntityThrownDoomboltAxe} 专用），不是近战挥砍。
	 */
	public static void giantAxeHitSound(LivingEntity golem, Vec3 pos) {
		Level level = golem.level();
		if (level.isClientSide) return;
		level.playSound(null, pos.x, pos.y, pos.z, SoundInit.GIANT_AXE_HIT.get(),
				SoundSource.PLAYERS, 1.0F, 0.2F);
	}

	private static final double MISSILE_POD_HEIGHT_FACTOR = 0.65;
	private static final Vec3 UP = new Vec3(0, 1, 0);

	/** 头盔接管追踪时的索敌半径（格）。 */
	private static final double HOMING_RANGE = 32.0D;

	public static void spawnGuardianBladeBurst(LivingEntity golem) {
		if (golem.level().isClientSide) return;
		double y = golem.getY();
		float offset = (float) Math.toRadians(golem.getRandom().nextFloat() * 360.0F - 180.0F);
		for (int i = 0; i < 8; i++) {
			float f1 = (float) (golem.getYRot() + (i + offset) * Math.PI * 0.25);
			double x = golem.getX() + Mth.sin(f1) * 3.0;
			double z = golem.getZ() + Mth.cos(f1) * 3.0;
			EntityGuardianBlade blade = new EntityGuardianBlade(golem.level(), golem, x, y, z, f1, true);
			golem.level().addFreshEntity(blade);
		}
	}

	@Nullable
	public static Entity spawnGuardianLaser(LivingEntity golem, int lv) {
		if (golem.level().isClientSide) return null;
		int duration = 70; // original GuardianShootLaserGoal 70
		float base = (float) golem.getAttributeValue(Attributes.ATTACK_DAMAGE);
		MGGuardianLaserEntity laser = new MGGuardianLaserEntity(EEEABCompatRegistry.GUARDIAN_LASER.get(),
				golem.level(), golem, duration, base / 3.0F * (1 + 0.2F * (lv - 1)), 0);
		golem.level().addFreshEntity(laser);
		return laser;
	}

	/** 完整复刻 {@code EntityRealmWarden.spawnAnnihilatorMissiles}（界域戍卫后跳齐射）。 */
	/** 常态每侧导弹数。 */
	public static final int MISSILE_COUNT_BASE = 4;

	/** 解放状态下每侧导弹数。 */
	public static final int MISSILE_COUNT_UNLEASHED = 5;

	/** 导弹初速里向上的权重，越大越接近垂直上抛。 */
	private static final double UP_WEIGHT = 2.5D;


	/**
	 * 单发歼灭导弹。由 {@code AnnihilationMissileAttackGoal#fire} 逐发调用，
	 * 目标由 {@code BurstRangedGoal} 分配（多目标时各锁各的，不够时循环重复）。
	 *
	 * @param right {@code true} 从右侧发射架射出，否则左侧
	 */
	public static void shootAnnihilatorMissileOne(LivingEntity golem, LivingEntity target, boolean right) {
		if (golem.level().isClientSide) return;
		// 只有装了歼灭导弹的那一侧手臂才发；两侧都装时基类把导弹交替分到左右，即齐射。
		if (golem instanceof AbstractGolemEntity<?, ?> g && !RealmArmorHelper.missileArm(g, right)) return;
		// 用 yBodyRot 直接算前/侧两个单位向量，与灾变先行者导弹同一套写法
		// （{@code HarbingerHomingMissileAttackGoal#addMissile}），不用叉积。
		// MC 的 yaw：0° 朝 +Z，90° 朝 -X。
		double yaw = golem.yBodyRot * Mth.DEG_TO_RAD;
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));    // 前
		// 注意方向：模型里 right_arm 的 box 在 X 负侧、left_arm 在 X 正侧
		// （GolemEquipmentModels: right_arm addBox(-13,...), left_arm addBox(+9,...)），
		// 而 MetalGolemPartType.RIGHT 就是那个 right_arm。
		// 所以「RIGHT 手臂所在的那一侧」对应的是 -rgt，不是 +rgt。
		Vec3 rgt = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));     // +rgt 指向 left_arm 一侧
		Vec3 side = right ? rgt.scale(-1) : rgt;
		Vec3 look = golem.getLookAngle();
		Vec3 targetPos = golem.position().add(look.scale(12 + golem.getRandom().nextDouble() * 3));
		// 发射架在背部两侧：沿 -fwd 退到身后，再沿 side 左右分开。
		double back = golem.getBbWidth() * 0.5 - 0.6;
		double apart = golem.getBbWidth() * 0.35 + 0.1;
		double podHeight = golem.getBbHeight() * MISSILE_POD_HEIGHT_FACTOR;
		Vec3 spawn = golem.position()
				.add(fwd.scale(-back))
				.add(side.scale(apart))
				.add(0, podHeight, 0);
		// 初速朝斜上外侧甩出；穿界域头盔时弹体会先飞 0.5 秒再开始追踪（见 shootMissile）。
		Vec3 baseDir = side.add(UP.scale(UP_WEIGHT)).normalize();
		golem.playSound(SoundInit.REALM_WARDEN_LAUNCH.get(), 1.5F, 1F);
		shootMissile(golem, target, spawn, targetPos, baseDir);
	}
	/** 该实体是不是界域戍卫射出的歼灭导弹。 */
	public static boolean isAnnihilationMissile(Entity e) {
		return e instanceof EntityAnnihilatorMissile;
	}

	/**
	 * 界域头盔：让已发射的导弹持续咬住它锁定的目标。
	 * <p>
	 * <b>只更新 {@code targetPos}，不动速度</b>：弹体自身在 {@code tickCount > trackingDelayTime}
	 * 后会每 tick 把方向朝 {@code targetPos} 掰 {@code turnFactor} 并逐步加速 ——
	 * 那套逻辑自带弧度。在外面 {@code setDeltaMovement} 会跳过插值，
	 * 表现为直冲 + 抽搐（已踩过）。
	 * <p>
	 * <b>锁定要持久化到弹体上</b>（{@code target} 字段），不能每 tick 按距离重排后取
	 * {@code targets.get(i % n)}：那样导弹飞近某个目标时列表顺序一变，它就突然改追别人 ——
	 * 表现为「接近目标时突然转向」。只有原目标死亡/移除时才重新分配。
	 */
	public static void steerAnnihilationMissiles(AbstractGolemEntity<?, ?> golem, @Nullable LivingEntity main) {
		var list = golem.level().getEntitiesOfClass(EntityAnnihilatorMissile.class,
				golem.getBoundingBox().inflate(64));
		if (list.isEmpty()) return;
		list.removeIf(m -> m.getOwner() != golem);
		if (list.isEmpty()) return;
		// 按 ID 稳定排序，保证同一个 tick 内遍历顺序固定。
		list.sort(Comparator.comparingInt(Entity::getId));
		int total = Math.max(1, list.size());
		List<LivingEntity> targets = new ArrayList<>();
		if (main != null && main.isAlive()) {
			GolemTargetUtil.collect(golem, main, HOMING_RANGE, total, targets);
		}
		if (targets.isEmpty() && main != null && main.isAlive()) targets.add(main);
		int i = 0;
		for (var missile : list) {
			var acc = (AnnihilatorMissileTargetAccessor) missile;
			LivingEntity aim = acc.getLockedTarget();
			// 只在锁定失效时重新分配：目标死了/没了/跑出范围。
			if (aim == null || !aim.isAlive() || aim.isRemoved()
					|| aim.distanceToSqr(golem) > HOMING_RANGE * HOMING_RANGE) {
				if (targets.isEmpty()) {
					i++;
					continue;
				}
				aim = targets.get(i % targets.size());
				acc.setLockedTarget(aim);
			}
			i++;
			if (aim == null || !aim.isAlive()) continue;
			// 取目标身体中心，不加随机偏移 —— 每 tick 随机会让目标点乱跳、导弹反复改向。
			Vec3 aimPos = aim.position().add(0, aim.getBbHeight() * 0.5D, 0);
			acc.setTargetPosVec(aimPos);
		}
	}
	private static Vec3 horizontalForward(LivingEntity entity) {
		Vec3 look = entity.getForward();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		return flat.lengthSqr() < 1.0E-8F ? new Vec3(0, 0, 1) : flat.normalize();
	}

	/**
	 * 生成一枚歼灭导弹。
	 * <p>
	 * 追踪完全交给弹体自己（{@code EntityAnnihilatorMissile} 的 {@code tick()} 里有
	 * 平滑转向 + 加速：{@code turnFactor=0.16}，{@code trackingDelayTime} 之后开始修正）。
	 * <b>不要在外面每 tick 改 {@code setDeltaMovement}</b> —— 会和弹体自身的转向叠加，
	 * 表现为左右抽搐（已踩过）。
	 * <p>
	 * 追踪延迟保持弹体原版（3~10 tick）。界域头盔的加强在
	 * {@code AnnihilatorMissileTrackingMixin} 里改转向系数。
	 */
	private static void shootMissile(LivingEntity golem, LivingEntity target, Vec3 spawnPos, Vec3 targetPos, Vec3 motion) {
		float speed = (float) (0.14 + golem.getRandom().nextDouble() * 0.02);
		EntityAnnihilatorMissile missile = new EntityAnnihilatorMissile(golem.level(), golem,
				EntityAnnihilatorMissile.ElementType.SPARKFERNO);
		// 偏移取 2.25（原版 tick 里用的 ±4.5/2），5F 会让初始目标点偏得太远。
		missile.setTargetPos(target, targetPos.offsetRandom(golem.getRandom(), 2.25F));
		missile.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
		missile.shoot(motion.x, motion.y, motion.z, speed, 10F);
		golem.level().addFreshEntity(missile);
	}

	@Nullable
	public static Entity annihilatorInfraredRay(LivingEntity golem) {
		if (golem.level().isClientSide) return null;
		double[] o = infraredOrigin(golem);
		EntityInfraredRay ray = new EntityInfraredRay(golem.level(), golem, o[0], o[1], o[2], 29);
		golem.level().addFreshEntity(ray);
		return ray;
	}

	/** EntityInfraredRay 只跟随 EntityRelicAnnihilator，这里手动移动使其跟随傀儡。 */
	public static void annihilatorInfraredRayUpdate(Entity ray, LivingEntity golem) {
		if (ray instanceof EntityInfraredRay r) {
			double[] o = infraredOrigin(golem);
			r.setPos(o[0], o[1], o[2]);
			r.setYaw((float) Math.toRadians(golem.yHeadRot + 90));
			r.setPitch((float) Math.toRadians(-golem.getXRot()));
		}
	}

	/** 预警线起点：眼睛位置沿朝向前移，和激光发射点同量（MGGuardianLaserEntity.MUZZLE_FORWARD）。 */
	private static double[] infraredOrigin(LivingEntity golem) {
		double yaw = Math.toRadians(golem.yHeadRot + 90);
		double pitch = Math.toRadians(-golem.getXRot());
		double f = MGGuardianLaserEntity.MUZZLE_FORWARD;
		return new double[]{
				golem.getX() + Math.cos(yaw) * Math.cos(pitch) * f,
				golem.getEyeY() + Math.sin(pitch) * f,
				golem.getZ() + Math.sin(yaw) * Math.cos(pitch) * f
		};
	}

	@Nullable
	public static Entity spawnAnnihilatorLaser(LivingEntity golem) {
		if (golem.level().isClientSide) return null;
		MGGuardianLaserEntity laser = new MGGuardianLaserEntity(EEEABCompatRegistry.GUARDIAN_LASER.get(),
				golem.level(), golem, 20, (float) golem.getAttributeValue(Attributes.ATTACK_DAMAGE), 0);
		golem.level().addFreshEntity(laser);
		golem.playSound(SoundInit.RELIC_ANNIHILATOR_SHOOT_LASER.get(), 1.5F, golem.getVoicePitch());
		return laser;
	}

	/** caster 决定弹体归属与伤害来源；anchor（最底层坐骑）决定位置与朝向。 */
	public static void spawnElectromagneticBurst(LivingEntity caster, LivingEntity anchor, int lv) {
		if (caster.level().isClientSide) return;
		anchor.playSound(SoundInit.REALM_WARDEN_SHAKE_GROUND.get(), 1.2F, 1.2F);
		Vec3 look = anchor.getForward().normalize();
		Vec3 poundPos = anchor.position().add(look.scale(2.25)).add(0, 0.2, 0);
		float offset = (float) Math.toRadians(anchor.getRandom().nextFloat() * 360.0F - 180.0F);
		int n = 4 + lv * 2;
		for (int i = 0; i < n; i++) {
			float f1 = (float) (anchor.getYRot() + (i + offset) * Math.PI * 2 / n);
			Vec3 spawnPos = new Vec3(poundPos.x, poundPos.y, poundPos.z);
			float yawDeg = f1 * Mth.RAD_TO_DEG - 90.0F;
			EntityElectromagnetic.shoot(anchor.level(), caster, spawnPos, 2.0F, 10, 5, yawDeg, false);
		}
	}

	public static void realmWardenJumpSmashServerEffect(LivingEntity golem, Vec3 pos, float scale, boolean secondPhase) {
		if (golem.level().isClientSide) return;
		golem.playSound(SoundInit.REALM_WARDEN_SHAKE_GROUND.get(), 1.2F, 1.2F);
		if (secondPhase) golem.playSound(SoundInit.REALM_WARDEN_SHOCK.get(), 1F, 1.3F);
		float factor = GolemScreenShakeMode.factorOf(golem);
		if (factor > 0) EntityCameraShake.cameraShake(golem.level(), pos, 24, 0.2F * scale * factor, 4, 6);
	}

	public static void realmWardenJumpSmashClientEffect(LivingEntity golem, Vec3 pos, float scale, float yBlockPtcScale,
			boolean dust, boolean ring, @Nullable double[] angles, boolean secondPhase) {
		if (golem.level().isClientSide) EEEABClientFx.jumpSmash(golem, pos, scale, yBlockPtcScale, dust, ring, angles, secondPhase);
	}

	public static void realmWardenJumpSmashDerivedEffect(LivingEntity golem, Vec3 pos) {
		if (golem.level().isClientSide) EEEABClientFx.jumpSmashDerived(golem, pos);
	}

	@Nullable
	public static Entity realmWardenLeapTelegraph(LivingEntity golem, Vec3 pos, boolean secondPhase, float radius, float scale) {
		if (golem.level().isClientSide) return null;
		EntityTelegraph t = new EntityTelegraph(golem.level(), pos, (int) radius,
				secondPhase ? 0xFF0080FF : 0xFFFF2020, scale);
		golem.level().addFreshEntity(t);
		return t;
	}

	public static void realmWardenLeapImpactEffect(LivingEntity golem, boolean slam) {
		Level level = golem.level();
		if (level.isClientSide) {
			EEEABClientFx.leapImpact(golem, slam);
			return;
		}
		float factor = GolemScreenShakeMode.factorOf(golem);
		if (slam) {
			golem.playSound(SoundInit.REALM_WARDEN_ATTACK.get(), 1.5F, 1F);
			if (factor > 0) EntityCameraShake.cameraShake(level, golem.position(), 24, 0.2F * factor, 6, 5);
		} else {
			golem.playSound(SoundInit.REALM_WARDEN_LANDING.get());
			golem.playSound(SoundInit.REALM_WARDEN_SHAKE_GROUND.get(), 1.5F, 1.2F);
			if (factor > 0) EntityCameraShake.cameraShake(level, golem.position(), 24, 0.2F * factor, 4, 6);
		}
	}

	public static void realmWardenLeapLandingEffect(LivingEntity golem, boolean secondPhase, boolean slam) {
		if (golem.level().isClientSide) EEEABClientFx.leapLanding(golem, secondPhase, slam);
	}

	/** exact {@code doLeapLandingEffect(scale, dustSpeed, effectScale, angles)} of the boss. */
	public static void realmWardenLeapLandingFull(LivingEntity golem, float scale, float dustSpeed, float effectScale,
			double[] angles, boolean secondPhase) {
		if (golem.level().isClientSide) EEEABClientFx.leapLandingFull(golem, scale, dustSpeed, effectScale, angles, secondPhase);
	}

	public static void realmWardenLeapShock(LivingEntity golem) {
		// the sound plays for everyone; the bolt geometry has its own event, see realmWardenLeapExplosion
		golem.playSound(SoundInit.REALM_WARDEN_SHOCK.get(), 1.5F, 1.2F);
		if (golem.level().isClientSide) EEEABClientFx.leapShock(golem);
	}

	/**
	 * The client half of the landing explosion, fired once per tick for the four ticks the original runs it
	 * on, so the burst keeps feeding instead of arriving as a single frame.
	 */
	public static void realmWardenLeapExplosion(LivingEntity golem, boolean secondPhase) {
		if (golem.level().isClientSide) EEEABClientFx.leapLandingExplosion(golem, secondPhase);
	}

	/**
	 * Server half of the landing explosion: three concentric rings of {@code EntitySurge} at radius 4, 8
	 * and 12, four, seven and ten of them. Each ring is offset in angle and staggered by a warm-up delay,
	 * so the damage walks outward rather than landing all at once.
	 */
	public static void realmWardenLeapSurgeRing(LivingEntity golem) {
		if (golem.level().isClientSide) return;
		RandomSource random = golem.getRandom();
		Vec3 center = golem.position();
		double angleStepBase = random.nextFloat() * Math.PI;
		for (int layer = 0; layer < 3; layer++) {
			double radius = 4 + layer * 4;
			int count = 4 + layer * 3;
			double step = 2 * Math.PI / count;
			double offset = layer * angleStepBase;
			for (int i = 0; i < count; i++) {
				float angle = (float) (offset + i * step);
				double x = center.x + Math.cos(angle) * radius;
				double z = center.z + Math.sin(angle) * radius;
				// drop onto whatever surface is under the spot so the surge does not hang in the air
				Vec3 point = ModEntityUtils.checkSummonEntityPointNullable(golem.level(), x, z, center.y - 2, center.y + 2);
				if (point == null) point = new Vec3(x, golem.getY(), z);
				int warmup = layer * 7 + random.nextInt(15);
				golem.level().addFreshEntity(new EntitySurge(golem.level(), point.x, point.y, point.z, angle, warmup, golem));
			}
		}
	}

	/**
	 * The ring of ground blocks the leap throws up on landing. The original runs it on both feet,
	 * offsetting by {@code getBbWidth()} to either side of {@code yBodyRot}, which is what makes it read as
	 * two overlapping rings rather than one.
	 * <p>
	 * Server side only: it spawns real {@code EntityFallingBlock} entities, and the damage is the caller's
	 * business, so the returned entity list is deliberately ignored exactly as the original ignores it.
	 */
	/** caster 定伤害来源与攻击力；anchor（最底层坐骑）定位置与朝向。 */
	public static void realmWardenLeapRingShockWave(LivingEntity caster, LivingEntity anchor) {
		if (caster.level().isClientSide) return;
		double yaw = Math.toRadians(anchor.yBodyRot);
		double x = Math.cos(yaw) * anchor.getBbWidth(), z = Math.sin(yaw) * anchor.getBbWidth();
		ShockWaveUtils.doRingShockWave(caster, anchor.position().add(x, 0, z), 2, 0.05F, false, 10);
		ShockWaveUtils.doRingShockWave(caster, anchor.position().subtract(x, 0, z), 2, 0.05F, false, 10);
	}

	public static void realmWardenLeapImpactDamage(LivingEntity golem, LivingEntity target, float damage,
			int disableShieldTime, boolean bypassArmor, boolean secondPhase) {
		DamageSource source = bypassArmor ? ModDamageSource.bypassArmor(golem) : golem.damageSources().mobAttack(golem);
		// 界域护腿：飞跃重砸的所有伤害 +50%。落地伤害与破甲冲击波都走这个入口，
		// 所以加成放这里就能一次覆盖整招（与腾炎护腿对所有招式统一加成同构）。
		if (golem instanceof AbstractGolemEntity<?, ?> g) damage *= RealmArmorHelper.legsMult(g);
		if (secondPhase && target.hasEffect(EffectInit.ELECTRIFIED_EFFECT.get())) {
			MobEffectInstance effect = target.getEffect(EffectInit.ELECTRIFIED_EFFECT.get());
			damage += Mth.clamp((effect.getAmplifier() + 1) * 0.05F, 0F, 0.5F);
		}
		boolean hurt = target.hurt(source, damage);
		if (!hurt && disableShieldTime > 0 && target instanceof Player player && player.isBlocking()) {
			player.getCooldowns().addCooldown(player.getUseItem().getItem(), disableShieldTime);
			player.stopUsingItem();
			player.level().broadcastEntityEvent(player, (byte) 30);
		}
	}

	}
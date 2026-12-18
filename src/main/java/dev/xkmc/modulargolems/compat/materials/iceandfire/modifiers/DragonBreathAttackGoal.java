package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy;
import dev.xkmc.modulargolems.compat.materials.iceandfire.IAFCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 龙息：蓄力后持续喷吐，复刻冰火龙的 {@code SCORCH_STREAM} / {@code tryScorchTarget()}。
 * <p>
 * 原版每 tick 从头部朝目标调 {@code stimulateFire(...)}，沿路径撒粒子；
 * 伤害由 {@code IafDragonDestructionManager.destroyAreaBreath} 在命中点半径内结算，
 * 公式 {@code stage × config}（火 2.0 / 冰 2.5 / 雷 3.5），并附点燃 / 冻结 / 击退。
 * <p>
 * 与原子吐息同样基于 {@link BaseLaserAttackGoal}（无光束实体的持续技能）：
 * 蓄力 → 持续 N tick → 结束才进冷却。
 */
public class DragonBreathAttackGoal extends BaseLaserAttackGoal {

	private final DragonBreathModifier mod;
	private final DragonKind kind;

	private int breathTicks;
	/** 剩余蓄力 tick；-1 = 未在蓄力。 */
	private int chargeTicks = -1;
	/** 本次吐息是否已经开始过。 */
	private boolean breathStarted;
	/** 吐息已经走完、等下一次 performLaserAttack 收尾返回 true。 */
	private boolean breathDone;

	public DragonBreathAttackGoal(AbstractGolemEntity<?, ?> golem, int lv, DragonBreathModifier mod) {
		super(DragonBreathModifier.COOLDOWN, DragonBreathModifier.MIN_RANGE, DragonBreathModifier.MAX_RANGE, golem, lv);
		this.mod = mod;
		this.kind = mod.kind();
	}

	/** 吐息持续期间不占用其它技能的公共短锁。 */
	@Override
	protected boolean firingPhase() {
		return breathStarted;
	}

	/**
	 * 吐息开始后，即使目标中途丢失也要把剩下这段吐完、照常进冷却。
	 * <p>
	 * <b>{@code breathDone} 必须算在内：</b>吐息走完的那一 tick {@code breathStarted} 已置 false、
	 * {@code breathDone} 置 true，此时若目标已丢失，{@link BaseLaserAttackGoal#canContinueToUse()}
	 * 的三个条件（awaitingBeam / beamAlive / isCasting）全为 false，只剩
	 * {@code super.canContinueToUse()} 里的 {@code canUse()}（要求目标存活且在射程内）→ Goal 当场
	 * 被 stop()、{@code breathDone} 被清掉，于是「已经吐完却永远不写冷却」，还能立刻再放一次。
	 * <p>
	 * 蓄力期（{@code breathStarted == false && breathDone == false}）仍然返回 false：
	 * 那时还没造成伤害，目标丢失就该中止且不进冷却。
	 */
	@Override
	protected boolean finishEvenIfTargetGone() {
		return breathStarted || breathDone;
	}

	/** 准备阶段还没造成伤害，收回不进冷却；吐息开始后才算释放中。 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return breathStarted;
	}

	@Override
	protected boolean isPreparing() {
		return breathStarted;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		chargeTicks = -1;
		breathStarted = false;
		breathDone = false;
		if (golem.isDragonBreath()) golem.clearDragonBreath();
		super.stop();
	}

	@Override
	public void tick() {
		// 客户端不跑 Goal 的 tick（goalSelector 只在 serverAiStep 里 tick），
		// 粒子由 DragonBreathModifier.onClientTick 负责，这里只管服务端逻辑。
		if (breathStarted) {
			this.breathTicks++;
			if (this.breathTicks >= DragonBreathModifier.DURATION) {
				breathStarted = false;
				breathDone = true;
				golem.clearDragonBreath();
			} else {
				LivingEntity target = golem.getTarget();
				if (target != null) golem.getLookControl().setLookAt(target, 30, 90);
				if (this.breathTicks % DragonBreathModifier.DAMAGE_INTERVAL == 0) {
					breathTick();
				}
			}
		}
		super.tick();
	}

	@Override
	protected boolean performLaserAttack(LivingEntity target) {
		// 吐息进行中：只报告「还没结束」，否则会掉进下面的蓄力分支每 tick 重新起手。
		if (breathStarted) return false;
		// 吐息已结束：本招完成，放行让基类写冷却。
		// 少了这一条会永远返回 false —— 技能永不结束，也就永不进冷却。
		if (breathDone) {
			breathDone = false;
			return true;
		}
		// 起手：第一次进入蓄力时播一次吐息音。
		if (chargeTicks < 0) {
			chargeTicks = DragonBreathModifier.CHARGE_TICKS;
			playBreathSound();
		}
		if (chargeTicks > 0) {
			chargeTicks--;
			golem.getLookControl().setLookAt(target, 30, 90);
			return false; // 准备中：不发射、不扣冷却
		}
		chargeTicks = -1;
		startBreath();
		// 不在这里返回 true：要等吐息持续时间结束才算释放完毕，冷却据此延后。
		return false;
	}


	/** 生成一条从嘴部到命中点的闪电束（雷龙专用）。 */
	private void spawnLightningBeam(Vec3 from, Vec3 to) {
		golem.level().addFreshEntity(new DragonLightningEntity(
				IAFCompatRegistry.DRAGON_LIGHTNING.get(), golem.level(), from, to, 4, golem.getScale()));
	}

	private void startBreath() {
		this.breathTicks = 0;
		breathStarted = true;
		// 用同步的 DRAGON_BREATH 标志驱动客户端粒子：Goal 在客户端也会 tick，
		// 但 breathStarted 是本地字段、客户端不会为真，粒子就永远撒不出来。
		// 注意不能用 BREATH_ATTACK —— 那会触发原子吐息的光束渲染器。
		golem.setDragonBreath(kind.ordinal());
	}

	/**
	 * 一次吐息结算：从嘴部沿视线射线，在命中点半径内对每个可见实体造成伤害并附加效果。
	 * 复刻 {@code destroyAreaBreath} 的「命中点 AABB + 视线检查」判定。
	 */
	private void breathTick() {
		Vec3 from = golem.getBeamOrigin();
		// 朝目标位置直接算方向，而不是用自身的 lookVector：
		// setLookAt 只是设置期望朝向、转身是渐进的，吐息开头几 tick 傀儡还没转过来，
		// 用当前朝向会把射线打偏、完全打不到人。原版 stimulateFire 也是拿目标坐标算的。
		LivingEntity target = golem.getTarget();
		Vec3 aim = target != null ? target.getEyePosition() : from.add(golem.getLookAngle().scale(DragonBreathModifier.MAX_RANGE));
		Vec3 dir = aim.subtract(from).normalize();
		Vec3 to = from.add(dir.scale(DragonBreathModifier.MAX_RANGE));
		Vec3 hit = golem.level().clip(new net.minecraft.world.level.ClipContext(from, to,
				net.minecraft.world.level.ClipContext.Block.COLLIDER,
				net.minecraft.world.level.ClipContext.Fluid.NONE, golem)).getLocation();
		// 沿整条射线逐点结算：原版 stimulateFire 每 tick 都在射线上循环，
		// 每个位置都可能触发 destroyAreaBreath —— 所以龙息是「扫过一整片」，不是只打落点。
		// 粒子由 DragonBreathModifier.onClientTick 在客户端画，这里只管伤害。
		double dist = from.distanceTo(hit);
		for (double walked = 1.0D; walked <= dist; walked += DragonBreathModifier.WALK_STEP) {
			Vec3 p = from.add(dir.scale(Math.min(walked, dist)));
			hurtAround(p);
		}
		// 落点再补一次，保证端点（含贴墙处）也被覆盖。
		hurtAround(hit);
		// 雷龙吐息是闪电束（原版用 setHasLightningTarget 驱动渲染），这里生成等效实体。
		if (kind == DragonKind.LIGHTNING) {
			spawnLightningBeam(from, hit);
		}
	}

	private void hurtAround(Vec3 center) {
		double radius = DragonBreathModifier.RADIUS;
		int stage = DragonBreathModifier.stage(golem);
		float damage = (float) (stage * mod.damageFactor());
		DamageSource source = IAFProxy.get().breathDamage(golem, kind);
		var aabb = new AABB(center.x - radius, center.y - radius, center.z - radius,
				center.x + radius, center.y + radius, center.z + radius);
		for (LivingEntity living : golem.level().getEntitiesOfClass(LivingEntity.class, aabb)) {
			if (living == golem) continue;
			if (living instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
			if (!GolemTargetUtil.canTarget(golem, living)) continue;
			// 复刻原版 destroyAreaBreath 的 hasLineOfSight 过滤。
			if (!golem.hasLineOfSight(living)) continue;
			if (!living.hurt(source, damage)) continue;
			IAFProxy.get().breathEffect(living, golem, kind, stage);
		}
	}

	private void playBreathSound() {
		var sound = IAFProxy.get().breathSound(kind);
		if (sound != null) golem.playSound(sound, 4.0F, 1.0F);
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}

}
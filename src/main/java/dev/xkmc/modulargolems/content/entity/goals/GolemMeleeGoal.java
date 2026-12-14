package dev.xkmc.modulargolems.content.entity.goals;

import dev.xkmc.mob_weapon_api.api.ai.IWeaponHolder;
import dev.xkmc.mob_weapon_api.api.goals.IMeleeGoal;
import dev.xkmc.mob_weapon_api.registry.WeaponRegistry;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeMod;

import java.util.EnumSet;

public class GolemMeleeGoal extends Goal implements IMeleeGoal {

	private static double getDistance(double a0, double a1, double b0, double b1) {
		if (a1 < b0) {
			return b0 - a1;
		} else if (b1 < a0) {
			return a0 - b1;
		}
		return 0;
	}

	public static double calculateDistSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		AABB aabb0 = golem.getBoundingBox();
		AABB aabb1 = target.getBoundingBox();
		double x = getDistance(aabb0.minX, aabb0.maxX, aabb1.minX, aabb1.maxX);
		double y = getDistance(aabb0.minY, aabb0.maxY, aabb1.minY, aabb1.maxY);
		double z = getDistance(aabb0.minZ, aabb0.maxZ, aabb1.minZ, aabb1.maxZ);
		return x * x + y * y + z * z;
	}

	public static int getTargetResetTime() {
		return MGConfig.COMMON.targetResetTime.get();
	}

	public static double getTargetDistanceDelta() {
		return MGConfig.COMMON.targetResetNoMovementRange.get();
	}

	private final double speedModifier;
	private final boolean pathingTarget;
	private Path path;
	private double pathedX;
	private double pathedY;
	private double pathedZ;
	private int repathDelay;
	private int ticksUntilNextAttack;
	private long lastCanUseCheck;
	private int failureDelay = 0;
	private boolean canPenalize = false;
	/**
	 * 技能互斥锁：离地类技能（大跳砸地、后撤步、冲锋）占用期间，其它同类技能不能起手。
	 * 不序列化、不同步，纯运行时状态。
	 */
	private boolean skillBusy;

	@Override
	public boolean isBusy() {
		return skillBusy;
	}

	public void setBusy(boolean on) {
		skillBusy = on;
	}

	private final AbstractGolemEntity<?, ?> golem;

	private double lastDist;
	private double timeNoMovement;

	private final JumpAttackHelper jump;

	private int activeRepathTime = 0;

	public GolemMeleeGoal(AbstractGolemEntity<?, ?> entity) {
		golem = entity;
		speedModifier = 1;
		pathingTarget = true;
		jump = new JumpAttackHelper(entity);
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	public boolean canUse() {
		if (yieldsToHoldGoal()) return false;
		long i = golem.level().getGameTime();
		if (i - this.lastCanUseCheck < 20L) {
			return false;
		} else {
			this.lastCanUseCheck = i;
			LivingEntity livingentity = golem.getTarget();
			if (livingentity == null) {
				return false;
			} else if (!livingentity.isAlive()) {
				return false;
			} else {
				if (canPenalize) {
					if (--this.repathDelay <= 0) {
						this.path = golem.getNavigation().createPath(livingentity, 0);
						this.repathDelay = 4 + golem.getRandom().nextInt(7);
						return this.path != null;
					} else {
						return true;
					}
				}
				this.path = golem.getNavigation().createPath(livingentity, 0);
				if (this.path != null) {
					return true;
				} else {
					return this.getAttackReachSqr(livingentity) >= golem.distanceToSqr(livingentity.getX(), livingentity.getY(), livingentity.getZ());
				}
			}
		}
	}

	/** 手持近战型 HOLD 武器且目标已进入其（边缘）射程时，让位给 weapon goal（开转/切割），避免用近战 goal 从远处挥击。 */
	private boolean yieldsToHoldGoal() {
		LivingEntity target = golem.getTarget();
		return target != null && target.isAlive() && shouldYieldToHold(target);
	}

	private boolean shouldYieldToHold(LivingEntity target) {
		// 大跳 / 冲锋 / 后撤进行中先让它完成：注意落地那一帧 canContinueToUse 先于 tick，
		// 必须靠 jump.isJumping() 挡住，否则掉地震结算。
		// <p>
		// 判据用技能占用锁（jump.isJumping() / isBusy()），<b>不要</b>用 {@code !onGround()}：
		// 后者会把「被坐骑驮着 / 被击飞 / 走空 / 游泳」这些真滞空也误判成「技能进行中」，
		// 让近战永不让位给 HOLD goal（骑乘时 HOLD 类武器完全不工作）。
		if (jump.isJumping() || EarthquakeHelper.isBusy(golem)) return false;
		ItemStack stack = golem.getMainHandItem();
		var status = WeaponRegistry.HOLD.getProperties(stack);
		if (status.isEmpty() || !status.get().isMelee()) return false;
		// 只有「纯近战型」（MELEE 且非 RANGED，如绞肉锯）才让位：它靠持续旋转输出，不能让近战 goal 抢。
		// OFFENSIVE（神怒长槊 / 擎雷巨锤 / 漩涡护手 / 断魂战戟 / 守卫者护手）带远程形态，
		// 近战射程内必须让近战 goal 活着 —— 大跳在 doRealAttack 里、冲锋 Goal 也依赖近战 goal，
		// 让位就等于把跳斩和冲锋全禁掉（这正是之前「只能冲锋、不会大跳」的原因）。
		if (status.get().isRanged()) return false;
		// 让位前还要确认这把 HOLD 武器「现在真的能用」：歼灭战锤/献祭者需要副手持同一件武器，
		// 且长冷却期间也不该让位，否则近战 goal 一让位、hold goal 又激活不了，傀儡只会原地拉扯/后退。
		var behavior = WeaponRegistry.HOLD.get(golem, stack);
		if (behavior.isEmpty() || !(golem instanceof IWeaponHolder holder)) return false;
		if (!behavior.get().isValid(holder.toUser(), stack)) return false;
		// 贴身就该出手的武器（守卫者护手）：近战射程内不让位，交给 melee 打
		if (behavior.get().preferMeleeWhenClose() && getAttackReachSqr(target) >= golem.distanceToSqr(target)) return false;
		// 只要 melee 够得着就让位：任何会「挥击」的距离都改成开转，避免最边缘拉扯+挥击
		return getAttackReachSqr(target) >= golem.distanceToSqr(target);
	}

	public boolean canContinueToUse() {
		LivingEntity livingentity = golem.getTarget();
		if (livingentity != null && livingentity.isAlive() && shouldYieldToHold(livingentity)) return false;
		if (livingentity == null) {
			return false;
		} else if (!livingentity.isAlive()) {
			return false;
		} else if (!this.pathingTarget) {
			return !golem.getNavigation().isDone();
		} else if (!golem.isWithinRestriction(livingentity.blockPosition())) {
			return false;
		} else {
			return !(livingentity instanceof Player) || !livingentity.isSpectator() && !((Player) livingentity).isCreative();
		}
	}

	public void start() {
		golem.getNavigation().moveTo(this.path, this.speedModifier);
		golem.setAggressive(true);
		this.repathDelay = 0;
		this.ticksUntilNextAttack = 0;
	}

	public void stop() {
		LivingEntity livingentity = golem.getTarget();
		if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(livingentity)) {
			golem.setTarget(null);
		}
		golem.setAggressive(false);
		golem.getNavigation().stop();
	}

	public boolean requiresUpdateEveryTick() {
		return true;
	}

	protected void resetAttackCooldown() {
		this.ticksUntilNextAttack = getMeleeInterval();
	}

	public boolean isTimeToAttack() {
		return this.ticksUntilNextAttack <= 0;
	}

	@Override
	public int getMeleeInterval() {
		double speed = golem.getAttributeValue(Attributes.ATTACK_SPEED);
		return (int) Math.ceil(20 / Math.min(1, speed));
	}

	public double getAttackReachSqr(LivingEntity target) {
		double val = golem.getAttributeValue(ForgeMod.ENTITY_REACH.get());
		return val * val + target.getBbWidth();
	}

	public boolean canReachTarget(LivingEntity le) {
		return getAttackReachSqr(le) >= golem.getPerceivedTargetDistanceSquareForMeleeAttack(le);
	}

	@Override
	public void tick() {
		LivingEntity target = golem.getTarget();
		if (target == null) return;
		if (isTimeToAttack()) {
			timeNoMovement++;
		}
		golem.lookAt(target, 30.0F, 30.0F);
		double dist = golem.getPerceivedTargetDistanceSquareForMeleeAttack(target);
		tickMove(target, dist);
		checkAndPerformAttack(target, dist);
		jump.tick();
	}

	protected void tickMove(LivingEntity target, double distSqr) {
		double dist = Math.sqrt(distSqr);
		double reach = getAttackReachSqr(target);
		double end = Math.sqrt(reach);
		double far = end - 0.5;
		this.repathDelay = Math.max(this.repathDelay - 1, 0);
		// 用 shouldAvoidMelee() 而非 hasRangeAttack()：后者只表示「手里有能远程用的武器」，
		// 手持 OFFENSIVE 武器（神怒长槊 / 霆浪锚戟 / 擎雷巨锤 / 漩涡护手 / 壁垒护手…）时恒为真，
		// 于是近战 goal 无条件后撤 —— 冲锋/大跳进不了身、贴上了也打不着，
		// 表现就是「一直后退、不放技能、也不近战」。
		// 它同时覆盖「手持射线枪这类纯远程武器」的情况：那时确实该保持距离。
		boolean hasRange = golem.shouldAvoidMelee() || jump.shouldRetreat(target, dist, end);
		// end 约等于攻击触及距离；只在 > 1 格时才允许后撤拉扯（原来阈值 2.4）。
		// 阈值过大会让触及距离较短的傀儡永远不进入拉扯。
		if (dist < far && end > 1.0 || hasRange) {
			if (!golem.getNavigation().isDone())
				golem.getNavigation().stop();
			golem.getMoveControl().strafe(hasRange || dist < far - 1 ? -1f : -0.5F, 0);
		} else if (dist > far) {
			repath(target, distSqr);
		}
	}

	public void clearDelay() {
		activeRepathTime = golem.tickCount + 10;
	}

	protected void repath(LivingEntity target, double dist) {
		boolean shouldPath = false;
		if (activeRepathTime > golem.tickCount && golem.getNavigation().isDone() && (golem.isInWaterOrBubble() || golem.onGround())) {
			repathDelay = failureDelay = 0;
			shouldPath = true;
		}
		if (repathDelay > 0) return;
		shouldPath |= pathedX == 0 && pathedY == 0 && pathedZ == 0;
		shouldPath |= target.distanceToSqr(pathedX, pathedY, pathedZ) >= 1.0D;
		shouldPath |= golem.getRandom().nextFloat() < 0.05F;
		if (!shouldPath) return;
		this.pathedX = target.getX();
		this.pathedY = target.getY();
		this.pathedZ = target.getZ();
		this.repathDelay = 4 + golem.getRandom().nextInt(7);
		if (this.canPenalize) {
			this.repathDelay += failureDelay;
			if (golem.getNavigation().getPath() != null) {
				Node end = golem.getNavigation().getPath().getEndNode();
				if (end != null && target.distanceToSqr(end.x, end.y, end.z) < 1)
					failureDelay = 0;
				else
					failureDelay += 10;
			} else {
				failureDelay += 10;
			}
		}
		if (dist > 1024.0D) {
			this.repathDelay += 10;
		} else if (dist > 256.0D) {
			this.repathDelay += 5;
		}

		if (!golem.getNavigation().moveTo(target, this.speedModifier)) {
			this.repathDelay += 15;
		}
		// activeRepathTime 是绝对 tick，必须和当前 tick 比较；用 >0 会让该值在技能后永远成立，
		// 导致 repathDelay 被永久压缩到 2tick，持续重寻路并拖垮服务器
		if (activeRepathTime > golem.tickCount)
			repathDelay = Math.min(repathDelay, 2);
		this.repathDelay = this.adjustedTickDelay(this.repathDelay);
	}

	protected void checkAndPerformAttack(LivingEntity target, double distSqr) {
		this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
		if (isTimeToAttack()) {
			double dist = Math.sqrt(distSqr);
			if (dist < lastDist - getTargetDistanceDelta()) {
				lastDist = dist;
				timeNoMovement = 0;
			}
		}
		doRealAttack(target, distSqr);
		if (!isTimeToAttack()) {
			lastDist = 1000;
			timeNoMovement = 0;
		} else {
			if (timeNoMovement > getTargetResetTime()) {
				golem.resetTarget(null);
				lastDist = 1000;
				timeNoMovement = 0;
			}
		}
	}

	protected void doRealAttack(LivingEntity target, double distSqr) {
		if (isTimeToAttack()) {
			if (jump.tryJumpAttack(this, target, distSqr)) return;
		}
		if (jump.preventAttack()) return;
		double d0 = this.getAttackReachSqr(target);
		if (distSqr <= d0 && this.ticksUntilNextAttack <= 0) {
			this.resetAttackCooldown();
			golem.swing(InteractionHand.MAIN_HAND);
			golem.doHurtTarget(target);
		}
	}

}

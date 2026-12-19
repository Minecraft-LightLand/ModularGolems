package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 凋灵榴弹：先一侧抛出一整轮，6 tick 后另一侧再抛一轮。
 * <p>
 * 用 {@link BurstRangedGoal} 表达：每轮齐射的发数 = 该侧榴弹数，{@code fire} 每次只抛一枚，
 * 左右由轮次决定。原 boss {@code LaunchGoal} 在 tick 13 / 19 各出手一次，单侧 5 发
 * （{@code isPowered()} 时 7 发）。
 */
public class HarbingerHowitzerAttackGoal extends BurstRangedGoal {

	/** 两轮之间的间隔（tick）。原 boss LaunchGoal 在 tick 13 与 19 各出手一次。 */
	private static final int ROUND_GAP = 6;

	/** 当前轮次用哪一侧；{@code true} 为右。 */
	private boolean fireSide = true;

	/** 当前是否处于一次施放中（用于判断何时重新初始化）。 */
	private boolean cycleActive = false;

	/** 两轮之间的剩余等待 tick。原 boss 在 tick 13 / 19 各出手一次，间隔 6。 */
	private int roundGap = 0;

	/** 剩余轮数：1 级 1 轮，2 级 2 轮。 */
	private int roundsLeft = 1;

	public HarbingerHowitzerAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(HarbingerHowitzerModifier.COOLDOWN, HarbingerHowitzerModifier.MIN_RANGE, HarbingerHowitzerModifier.MAX_RANGE, golem, lv);
	}

	@Override
	public void start() {
		super.start();
		cycleActive = false;
	}

	@Override
	public void stop() {
		super.stop();
		// 施放被中断（目标消失 / 超出范围）时也要复位，否则下一次施放不会重新初始化，
		// 会沿用上一轮耗尽的 roundsLeft，只打一侧就结束。
		cycleActive = false;
	}

	/** 每轮的发数 = 该侧榴弹数。 */
	@Override
	protected int getBurstCount() {
		return HarbingerHowitzerModifier.sideCount(golem);
	}

	/** 同一侧一次抛完，两轮之间隔 6 tick（对齐原 boss 的 tick 13 / 19）。 */
	@Override
	protected int getBurstDelay() {
		return 0;
	}

	/** 一轮瞬间倾泻，与幻影匕首 / 咒灵箭一致。 */
	@Override
	protected boolean fireAllAtOnce() {
		return true;
	}

	/** 不按目标数分摊：整轮都打同一个目标。 */
	@Override
	protected boolean repeatTargets() {
		return true;
	}

	/** 不用横向偏移，位置由 {@link #fire} 自己按手臂算。 */
	@Override
	protected boolean useLateral() {
		return false;
	}

	/**
	 * 第一轮打完返回 {@code false}，让基类再建一轮；第二轮打完才返回 {@code true}。
	 * <p>
	 * {@code finishVolley()} 会把内部 {@code delay} 重置为 -1，所以返回 {@code false} 后
	 * 下一 tick 会自动重新建一轮 volley。
	 */
	/**
	 * 每次施放的第一次调用时重新判定左右臂 —— 不能只在 {@link #start()} 里做：
	 * Goal 实例跨多次施放复用，{@code start()} 只在 Goal 真正启动时调用一次，
	 * 否则第二次施放会沿用上一轮耗尽的 {@code roundsLeft}，只打一侧就结束。
	 */
	@Override
	protected boolean performAttack(LivingEntity target) {
		if (golem.level().isClientSide()) return true;
		if (!cycleActive) {
			cycleActive = true;
			fireSide = firstSide();
			// 等级决定轮数：1 级一轮，2 级两轮。
			roundsLeft = lv >= 2 ? 2 : 1;
			roundGap = 0;
			HarbingerDeathBeamModifier.addBeamReduction(golem);
		}
		// 轮次间隔：等够 6 tick 再打另一侧，对齐原 boss 的 tick 13 / 19。
		if (roundGap > 0) {
			roundGap--;
			return false;
		}
		boolean done = super.performAttack(target);
		if (!done) return false;
		// 这一轮打完：还有轮次就换边，隔 6 tick 再打。
		if (--roundsLeft > 0) {
			fireSide = !fireSide;
			roundGap = ROUND_GAP;
			return false;
		}
		cycleActive = false;
		return true;
	}

	@Override
	protected void fire(LivingEntity target, float lateral) {
		Vec3 spawn = sidePos(fireSide);
		double d3 = target.getX() - spawn.x;
		double d4 = target.getY() + target.getEyeHeight() * 0.5 - spawn.y;
		double d5 = target.getZ() - spawn.z;
		double d6 = Math.sqrt(d3 * d3 + d5 * d5);
		Vec3 dir = new Vec3(d3, d4 + d6 * 6F, d5);
		GolemCataProxy.shootHowitzer(golem, dir, spawn);
	}

	/** 该傀儡有没有可用的左右手臂（人形有，犬形没有，金属有）。 */
	private boolean hasArms() {
		return golem.getType() != GolemTypes.ENTITY_DOG.get();
	}

	/**
	 * 本轮从哪一侧发射。
	 * <p>
	 * 金属傀儡优先选装了技能的手臂。人形没有左右臂差异：1 级随机选一侧，
	 * 2 级与金属傀儡同样从右侧起手、第二轮换边。犬形没有手臂，
	 * {@link #sidePos} 会忽略这个值从正中发射。
	 */
	private boolean firstSide() {
		if (golem.getType() != GolemTypes.ENTITY_GOLEM.get())
			return lv >= 2 || golem.getRandom().nextBoolean();
		return hasArm(true) || !hasArm(false);
	}

	private boolean hasArm(boolean right) {
		if (golem.getType() != GolemTypes.ENTITY_GOLEM.get()) return true;
		return golem.getMaterials().get((right ? MetalGolemPartType.RIGHT : MetalGolemPartType.LEFT).ordinal())
				.modifiers().containsKey(CataCompatRegistry.HARBINGER_HOWITZER.get());
	}

	/**
	 * 该侧手臂上的发射口位置。
	 * <p>
	 * 与原 boss {@code getHeadX/Y/Z} 一致：沿 yBodyRot 的侧向偏移，高度取傀儡眼睛高度。
	 * 模型里 right_arm 在 X 负侧，所以 RIGHT 对应 -X。
	 */
	private Vec3 sidePos(boolean right) {
		// 犬形没有手臂，从正中抛射。
		if (!hasArms()) return golem.position().add(0, golem.getEyeHeight(), 0);
		double w = 0.4F * golem.getBbWidth();
		double yaw = golem.yBodyRot * Mth.DEG_TO_RAD;
		double dx = Math.cos(yaw) * w;
		double dz = Math.sin(yaw) * w;
		return golem.position().add(right ? -dx : dx, golem.getEyeHeight(), right ? -dz : dz);
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}

	/** 冷却固定，不再因二阶段缩短：数量已经随二阶段提升。 */
	/** 生命值低于上限的一半（或穿胸甲）时冷却减半，与原 boss 一致。 */
	@Override
	protected int getWaitTime() {
		int base = super.getWaitTime();
		return CataArmorHelper.harbingerFinalForm(golem) ? Math.max(1, base / 2) : base;
	}

}

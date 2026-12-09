package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 凋灵巡回导弹：单侧连打三发，间隔 4 tick；等级 2 再打一轮。
 * <p>
 * 二阶段（生命值低于一半，或穿先行者胸甲）改为同一 tick 双侧齐射 —— 对齐原 boss
 * {@code MissileLaunchGoal2} 在 tick 71 / 75 / 79 各调一次 {@code mlaunch(2)} + {@code mlaunch(1)}。
 * <p>
 * 用 {@link BurstRangedGoal} 表达：每轮 3 发（{@code SHOT_COUNT}），间隔 4 tick；
 * 双侧齐射时 {@code fire} 每次同时打出左右两枚，所以发数仍是 3，不是 6。
 * <p>
 * 发射位置按傀儡种类区分：金属傀儡按左右臂材质（可两侧轮换），人形傀儡随机选一侧，
 * 犬形傀儡没有手臂、从正中发射。轮数只由等级与是否双侧齐射决定，与手臂无关。
 */
public class HarbingerHomingMissileAttackGoal extends BurstRangedGoal {

	/** 当前轮次用哪一侧；{@code true} 为右。 */
	private boolean fireSide = true;

	/** 本次施放是否双侧齐射；在施放开始时判定一次，之后不再变化。 */
	private boolean bothSides = false;

	/** 当前是否处于一次施放中（用于判断何时重新初始化）。 */
	private boolean cycleActive = false;

	/** 剩余轮数：1 级 1 轮，2 级 2 轮；二阶段双侧齐射只需 1 轮。 */
	private int roundsLeft = 1;

	public HarbingerHomingMissileAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(HarbingerHomingMissileModifier.COOLDOWN, HarbingerHomingMissileModifier.MIN_RANGE, HarbingerHomingMissileModifier.MAX_RANGE, golem, lv);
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

	/**
	 * 每轮的发数固定为 {@link HarbingerHomingMissileModifier#SHOT_COUNT}。
	 * 双侧齐射时每一轮同时打出左右两枚，所以这里不是它的两倍。
	 */
	@Override
	protected int getBurstCount() {
		return HarbingerHomingMissileModifier.SHOT_COUNT;
	}

	/** 原 boss 同一侧的连发间隔是 4 tick。 */
	@Override
	protected int getBurstDelay() {
		return 4;
	}

	/** 整轮打同一个目标（原 boss 三个头各自锁目标，这里简化）。 */
	@Override
	protected boolean repeatTargets() {
		return true;
	}

	/** 不用横向偏移，左右由 {@link #fire} 自己算。 */
	@Override
	protected boolean useLateral() {
		return false;
	}

	/**
	 * 一轮打完返回 {@code false} 让基类建下一轮；没有剩余轮次才返回 {@code true}。
	 */
	/**
	 * 每次施放的第一次调用时重新读装备与等级 —— 不能只在 {@link #start()} 里读：
	 * Goal 实例跨多次施放复用，而 {@code start()} 只在 Goal 真正启动时调用一次。
	 * 之前只在 start() 里初始化，导致第二次施放沿用上一轮耗尽的 {@code roundsLeft}，
	 * 只打一侧就结束；穿脱胸甲也不会重新判定。
	 */
	@Override
	protected boolean performAttack(LivingEntity target) {
		if (!cycleActive) {
			cycleActive = true;
			if (!golem.level().isClientSide()) HarbingerDeathBeamModifier.addBeamReduction(golem);
			fireSide = firstSide();
			// 双侧齐射要同时满足「二阶段」和「2 级」——技能描述写的是「%s级导弹变为齐射」，
			// 只判二阶段会让 1 级在半血时也齐射。与灾变其它技能一致：施放开始时判定一次。
			bothSides = lv >= 2 && CataArmorHelper.harbingerFinalForm(golem);
			// 等级决定轮数：1 级一轮，2 级两轮；齐射本就覆盖两侧，一轮即可。
			roundsLeft = bothSides || lv < 2 ? 1 : 2;
		}
		boolean done = super.performAttack(target);
		if (!done) return false;
		if (--roundsLeft > 0) {
			fireSide = !fireSide;
			return false;
		}
		cycleActive = false;
		return true;
	}

	/**
	 * 发一轮。双侧齐射时同一 tick 左右各打一枚（对齐原 boss 在 tick 71/75/79
	 * 同时调 {@code mlaunch(2)} 和 {@code mlaunch(1)}）；否则只从 {@link #fireSide} 打一枚。
	 */
	@Override
	protected void fire(LivingEntity target, float lateral) {
		// 犬形没有手臂：只从正中发一枚，双侧齐射对它没有意义（两枚会重叠）。
		if (golem.getType() == GolemTypes.ENTITY_DOG.get()) {
			fireSide(target, false);
			return;
		}
		if (bothSides) {
			fireSide(target, true);
			fireSide(target, false);
		} else {
			fireSide(target, fireSide);
		}
	}


	/**
	 * 本轮先手的那一侧。
	 * <p>
	 * 金属傀儡优先选装了技能的手臂。人形没有左右臂差异（{@link #hasArm} 恒为
	 * {@code true}）：1 级随机选一侧，2 级与金属傀儡同样从右侧起手、第二轮换边。
	 * 犬形没有手臂，{@link #fireSide} 会忽略这个值从正中发射。
	 */
	private boolean firstSide() {
		if (golem.getType() != GolemTypes.ENTITY_GOLEM.get())
			return lv >= 2 || golem.getRandom().nextBoolean();
		return hasArm(true) || !hasArm(false);
	}

	private boolean hasArm(boolean right) {
		if (golem.getType() != GolemTypes.ENTITY_GOLEM.get()) return true;
		return golem.getMaterials().get((right ? MetalGolemPartType.RIGHT : MetalGolemPartType.LEFT).ordinal())
				.modifiers().containsKey(CataCompatRegistry.HARBINGER_MISSILE.get());
	}

	/** 从指定一侧发射一枚。 */
	private void fireSide(LivingEntity target, boolean right) {
		if (golem.getType() == GolemTypes.ENTITY_GOLEM.get() && !hasArm(right)) return;
		float w = 0.4F * golem.getBbWidth();
		float y = 0.6F * golem.getEyeHeight();
		// 模型里 right_arm 的 box 在 X 负侧、left_arm 在 X 正侧，
		// 而 MetalGolemModel 把 RIGHT 映射到 rightArm，所以 RIGHT 对应 -X。
		// 犬形没有手臂，从正中发射。
		float r = golem.getType() == GolemTypes.ENTITY_DOG.get() ? 0 : right ? -w : w;
		GolemCataProxy.addMissile(golem, target, golem.position().add(
				r * Math.cos(golem.yBodyRot * Mth.DEG_TO_RAD),
				y,
				r * Math.sin(golem.yBodyRot * Mth.DEG_TO_RAD)
		));
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}

	/**
	 * 冷却固定，不再因等级或二阶段缩短：
	 * 等级改为提升发射轮数，再减冷却会让高等级强度翻倍。
	 */
	/** 生命值低于上限的一半（或穿胸甲）时冷却减半，与原 boss 一致。 */
	@Override
	protected int getWaitTime() {
		int base = super.getWaitTime();
		return CataArmorHelper.harbingerFinalForm(golem) ? Math.max(1, base / 2) : base;
	}

}

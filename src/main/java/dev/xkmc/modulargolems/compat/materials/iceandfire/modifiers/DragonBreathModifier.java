package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.compat.materials.iceandfire.client.DragonBreathClientEffects;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

/**
 * 龙息（烈火龙息 / 霜冻龙息 / 雷霆龙息）：持续喷吐，复刻冰火龙的 {@code SCORCH_STREAM}。
 * <p>
 * 原版龙在 {@code tryScorchTarget()} 里每 tick 调 {@code stimulateFire(...)}：从头部朝目标射线，
 * 沿路径撒粒子；伤害由 {@code IafDragonDestructionManager.destroyAreaBreath} 结算，
 * 公式为 {@code getDragonStage() × config}（火 2.0 / 冰 2.5 / 雷 3.5），并附带点燃 / 冻结 / 击退。
 * <p>
 * 傀儡没有「成长阶段」，这里用体型的绝对值 {@code GOLEM_SIZE} 映射到 1~5：
 * 金属傀儡默认 3、犬形 2.5、人形 1，与「体型越大吐息越强」的直觉一致。
 * <p>
 * 与原版不同：不破坏方块（傀儡不是 {@code EntityDragonBase}，原版的破坏分支本就不会触发）。
 */
public class DragonBreathModifier extends GolemModifier {

	/** 冷却（tick）。 */
	public static final int COOLDOWN = 200;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;
	/** 射线长度（格），同时也是施放的最大距离。 */
	public static final int MAX_RANGE = 40;
	/** 单次吐息持续 tick。原版龙息持续到 {@code fireTicks} 耗尽，这里取 3 秒。 */
	public static final int DURATION = 60;
	/** 起手蓄力 tick（复刻 {@code ANIMATION_FIRECHARGE} 的 20 tick）。 */
	public static final int CHARGE_TICKS = 20;
	/** 伤害结算间隔（tick）。原版每 tick 结算一次。 */
	public static final int DAMAGE_INTERVAL = 1;
	/** 每次结算的半径（格）。原版 stage ≥ 4 时为 {@code 2.5 + size * 1.2}，取中值。 */
	public static final double RADIUS = 3.5D;
	/** 沿射线取采样点的间距（格）。小于半径即可保证无缝隙。 */
	public static final double WALK_STEP = 2.0D;

	/**
	 * 每种龙的单次伤害系数，取自 {@code IafConfig} 的默认值：
	 * {@code dragonAttackDamageFire = 2.0}、{@code Ice = 2.5}、{@code Lightning = 3.5}。
	 */
	private final DragonKind kind;

	public DragonBreathModifier(StatFilterType type, int maxLevel, DragonKind kind) {
		super(type, maxLevel);
		this.kind = kind;
	}

	public DragonKind kind() {
		return kind;
	}

	/** 单次伤害系数（火 2.0 / 冰 2.5 / 雷 3.5）。 */
	public double damageFactor() {
		return switch (kind) {
			case FIRE -> 2.0D;
			case ICE -> 2.5D;
			case LIGHTNING -> 3.5D;
		};
	}

	/**
	 * 把傀儡体型映射成龙的成长阶段 1~5。
	 * <p>
	 * 用绝对体型 {@code GOLEM_SIZE} 而不是 {@code getScale()}：后者是「相对该类型默认体型」的倍率，
	 * 默认永远是 1.0，反映不出「金属傀儡比人形傀儡大」这件事。
	 */
	public static int stage(AbstractGolemEntity<?, ?> golem) {
		double size = golem.getAttributeValue(GolemTypes.GOLEM_SIZE.get());
		return Mth.clamp((int) Math.round(size), 1, 5);
	}


	/**
	 * 客户端吐息粒子。
	 * <p>
	 * <b>必须走这里而不是 Goal.tick()：</b>Goal 的 tick 由 {@code goalSelector.tick()} 驱动，
	 * 它只在 {@code Mob.serverAiStep()} 里调用，客户端根本不跑 —— 写在 Goal 里粒子永不显示。
	 */
	@Override
	public void onClientTick(AbstractGolemEntity<?, ?> golem, int level) {
		if (!golem.isDragonBreath()) return;
		// 客户端类，用 DistExecutor 间接调用，避免服务端加载本类时解析客户端类崩溃。
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
				DragonBreathClientEffects.tick(golem, kind));
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(10, new DragonBreathAttackGoal(entity, lv, this).withName(this.getDescriptionId()));
	}

}
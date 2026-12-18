package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

/**
 * 龙炎弹（火）/ 霜冻弹（冰）/ 雷霆弹（雷）：蓄力后发射一枚冰火原版弹体，复刻龙的 {@code HOVER_BLAST}。
 * <p>
 * 原版在 {@code ANIMATION_FIRECHARGE} 第 20 tick 生成 {@code EntityDragonFireCharge} 等弹体，
 * 命中后由 {@code EntityDragonCharge.onHit} 结算伤害。
 * <p>
 * 傀儡作为 owner 时有两个自然的好处：
 * <ul>
 *   <li>{@code destroyArea} 被 {@code owner instanceof EntityDragonBase} 严格保护，
 *       所以<b>不会破坏地形</b>；</li>
 *   <li>伤害走通用路径 {@code causeDamage(owner)}，与真龙一致。</li>
 * </ul>
 */
public class DragonChargeModifier extends GolemModifier {

	public static final int COOLDOWN = 100;
	public static final int MIN_RANGE = 0;
	public static final int MAX_RANGE = 32;
	/** 起手蓄力 tick，对齐原版 {@code ANIMATION_FIRECHARGE} 的 20。 */
	public static final int CHARGE_TICKS = 20;
	/** 发射点相对头部挂点的竖直偏移（格，负值向下）。弹体从头部出发偏高，下移一点更自然。 */
	public static final double MUZZLE_DROP = -0.35D;

	private final DragonKind kind;

	public DragonChargeModifier(StatFilterType type, int maxLevel, DragonKind kind) {
		super(type, maxLevel);
		this.kind = kind;
	}

	public DragonKind kind() {
		return kind;
	}

	/**
	 * 直接命中的伤害系数，取自 {@code IafConfig} 默认值：
	 * {@code dragonAttackDamageFire = 2.0}、{@code Ice = 2.5}、{@code Lightning = 3.5}。
	 * <p>
	 * 与原版 {@code EntityDragonFireCharge#getDamage} 等返回的是同一个量：
	 * 原版 {@code onHit} 里直接命中伤害 = {@code getDamage() * getDragonStage()}。
	 */
	public double directDamageFactor() {
		return switch (kind) {
			case FIRE -> 2.0D;
			case ICE -> 2.5D;
			case LIGHTNING -> 3.5D;
		};
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new DragonChargeAttackGoal(entity, lv, this).withName(this.getDescriptionId()));
	}

}
package dev.xkmc.modulargolems.compat.materials.eeeab.annihilator;

import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.MGGuardianLaserEntity;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.function.BiConsumer;

/**
 * 湮灭者 - 激光（单体）。
 * 对应 {@code EntityRelicAnnihilator} 的 {@code LASER_ANIMATION}：tick9 生成红外预警射线 {@code EntityInfraredRay}，
 * tick49 生成 {@code EntityGuardianLaser}（{@code setCountDown(1)}、type=RELIC_ANNIHILATOR）。
 * <p>
 * 界域头盔对它有两项加成：伤害 +50%、无视目标的受击无敌帧。
 */
public class AnnihilatorLaserModifier extends GolemModifier {

	public static final int COOLDOWN = 200;
	public static final int MIN_RANGE = 0, MAX_RANGE = 24;
	public static final int CHARGE_TICKS = 49, WARN_TICK = 9;

	/** 等级只缩短冷却（每级减半，最低 1），与其它技能一致。 */
	public static int cooldownFor(int lv) {
		return Math.max(1, COOLDOWN >> (lv - 1));
	}

	public AnnihilatorLaserModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(10, new AnnihilatorLaserAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	/**
	 * 界域头盔：激光伤害 +50%。
	 * <p>
	 * 激光的伤害源是 {@code mobAttack(golem)}，{@code getDirectEntity()} 就是傀儡自己，
	 * 与普通近战无法区分，所以靠 {@link MGGuardianLaserEntity#isDamaging()} 判断
	 * 「这一下是不是激光正在结算」。
	 */
	@Override
	public void modifyDamage(AttackCache cache, AbstractGolemEntity<?, ?> entity, int level) {
		if (!MGGuardianLaserEntity.isDamaging()) return;
		if (!RealmArmorHelper.helmet(entity)) return;
		cache.addHurtModifier(DamageModifier.multTotal(1 + RealmArmorHelper.HEAD_DAMAGE_BONUS));
	}

	/**
	 * 界域头盔：激光无视目标的受击无敌帧。
	 * <p>
	 * 光束每 2 tick 结算一次，但目标挨过一下后 {@code invulnerableTime} 会挡住后续伤害，
	 * 表现为「只有第一跳生效」。这里在结算前把无敌帧清零。
	 */
	@Override
	public void onAttackTarget(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		if (!MGGuardianLaserEntity.isDamaging()) return;
		if (!RealmArmorHelper.helmet(entity)) return;
		event.getEntity().invulnerableTime = 0;
	}

}

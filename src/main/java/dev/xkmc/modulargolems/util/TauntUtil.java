package dev.xkmc.modulargolems.util;

import dev.xkmc.l2library.base.effects.EffectUtil;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * 嘲讽（把敌人的仇恨引到傀儡身上）的公共实现，供钟升级、守护救援、傀儡设目标时共用。
 * <p>
 * 直接调 {@link Mob#setTarget} 有三类目标不会生效，这里逐个绕过：
 * <ol>
 *   <li><b>{@code Warden} / {@code AbstractPiglin}（猪灵、猪灵蛮兵）</b>覆写了
 *       {@code getTarget()}，只读 Brain 的 {@code ATTACK_TARGET} 记忆，而 {@code setTarget}
 *       写的是父类 {@code target} 字段 —— 写入成功但永远读不到，表现为「嘲讽完全无效」。
 *       这类必须写记忆（监守者还要涨愤怒值，否则会被 {@code AngerManagement} 覆盖）。</li>
 *   <li><b>本模组的敌对傀儡</b>不是 {@code Enemy}（继承链是
 *       {@code AbstractGolemEntity → GuardedEntity → AbstractGolem}，中立生物），
 *       所以不能用 {@code instanceof Enemy} 筛选，要看 {@code golem.canAttack}。</li>
 *   <li>敌人已经在打另一个傀儡时，不应被「抢」——只补空目标。</li>
 * </ol>
 */
public class TauntUtil {

	/**
	 * 能否嘲讽这个目标：能打、不是爬行者（自爆没意义）、且对方也真的敌视傀儡。
	 * <p>
	 * 用 {@link GolemTargetUtil#canTarget} 而不是裸 {@code canAttack}：后者只看敌我，
	 * 配置卡里被排除的目标会被照样拉仇恨。
	 */
	public static boolean canTaunt(AbstractGolemEntity<?, ?> golem, LivingEntity e) {
		if (e == null || e == golem) return false;
		if (e instanceof Creeper) return false;
		if (!GolemTargetUtil.canTarget(golem, e)) return false;
		return e instanceof Mob mob && mob.canAttack(golem);
	}

	/**
	 * 让 {@code target} 把仇恨转向 {@code golem}，并高亮它（同钟升级的视觉效果）。
	 *
	 * @return 是否真的改了目标
	 */
	public static boolean taunt(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		if (!(target instanceof Mob mob) || !canTaunt(golem, target)) return false;
		EffectUtil.addEffect(mob, new MobEffectInstance(MobEffects.GLOWING, 200), EffectUtil.AddReason.NONE, golem);
		// 已经在打傀儡（含本傀儡）就不抢，避免互相覆盖目标导致来回横跳。
		if (mob.getTarget() instanceof AbstractGolemEntity<?, ?>) return false;
		return setTarget(mob, golem);
	}

	/**
	 * 强制把 {@code mob} 的目标设为 {@code golem}（不做「已在打傀儡就跳过」的判断）。
	 * <p>
	 * Brain 型生物走记忆写入，其余走 {@link Mob#setTarget}。
	 */
	public static boolean setTarget(Mob mob, LivingEntity target) {
		boolean brain = setBrainTarget(mob, target);
		mob.setTarget(target);
		// Brain 型生物 setTarget 只写了父类字段、读不到，这里以记忆为准。
		return brain || mob.getTarget() == target;
	}

	/**
	 * 给只读 Brain 记忆的生物写目标。不是这类生物时返回 {@code false}。
	 * <p>
	 * 监守者额外调 {@code increaseAngerAt}：它的 {@code AngerManagement} 每 tick 会按愤怒值
	 * 重算 {@code ATTACK_TARGET}，只写记忆会在下一 tick 被覆盖回原目标。
	 */
	private static boolean setBrainTarget(Mob mob, LivingEntity target) {
		if (mob instanceof Warden warden) {
			warden.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
			warden.increaseAngerAt(target, 35, true);
			return true;
		}
		if (mob instanceof AbstractPiglin piglin) {
			piglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
			// 猪灵的 ANGRY_AT 是 UUID 记忆，不写的话下一轮 updateActivity 会重新算目标。
			piglin.getBrain().setMemory(MemoryModuleType.ANGRY_AT, target.getUUID());
			return true;
		}
		return false;
	}

	/**
	 * 是否是「敌人」。
	 * <p>
	 * <b>不能用 {@code instanceof Enemy} 作为唯一判据：</b>原版铁傀儡（{@code AbstractGolem}）、
	 * 本模组傀儡（{@code GuardedEntity extends AbstractGolem}）都是<b>中立生物</b>，没有
	 * {@code Enemy} 标记。但只要傀儡的配置卡把某类目标加进「主动攻击名单」，它就该被嘲讽。
	 * <p>
	 * 所以这里以「傀儡自己能不能打它」为准（{@link GolemTargetUtil#canTarget} 已含敌我判定 +
	 * 配置卡过滤），{@code Enemy} 只作为快速通道。
	 */
	public static boolean isEnemyOf(AbstractGolemEntity<?, ?> golem, LivingEntity e) {
		if (e == null || e == golem) return false;
		if (e instanceof Enemy) return true;
		if (!e.isAlive() || e.isRemoved()) return false;
		// 中立生物（铁傀儡、本模组傀儡等）：看傀儡的配置是否把它列为可攻击目标。
		return golem.canAttack(e) && golem.predicateTarget(e);
	}

}

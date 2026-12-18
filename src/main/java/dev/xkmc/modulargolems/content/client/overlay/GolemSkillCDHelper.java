package dev.xkmc.modulargolems.content.client.overlay;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.GolemJumpAttackGoal;
import dev.xkmc.modulargolems.content.modifier.special.ICooldownSkill;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

public class GolemSkillCDHelper {

	/**
	 * Collects the remaining cooldown of every skill currently on cooldown, in ticks.
	 * Jump/quake skills keep a per-entity timestamp here; everything else reports its own
	 * remaining cooldown through {@link ICooldownSkill}.
	 * <p>
	 * 非瞬发技能在释放期间冷却还没开始写，{@code rem} 会是 0，光看冷却看不到它。所以额外用
	 * {@link ICooldownSkill#isCasting} / {@link ICooldownSkill#isActive} 标出状态：
	 * <ul>
	 *   <li>{@code casting}（已打出伤害、仍在持续）→ HUD 显示「施放中」；</li>
	 *   <li>{@code preparing}（还在准备 / 前摇，尚未造成伤害）→ HUD 显示「准备中」。</li>
	 * </ul>
	 * 两者都排到列表最上面。
	 */
	public static ArrayList<GolemSkillCDToClient.Entry> collect(AbstractGolemEntity<?, ?> golem) {
		ArrayList<GolemSkillCDToClient.Entry> ans = new ArrayList<>();
		long time = golem.level().getGameTime();
		for (var e : golem.getModifiersExtended().entrySet()) {
			int rem;
			boolean casting = false;
			boolean preparing = false;
			if (e.getKey() instanceof EarthquakeHelper.Modifier jump) {
				// 大跳的冷却存在 Modifier 的时间戳里，但「准备中」这个状态在 GolemJumpAttackGoal 上
				// （后撤步 / 起跳 / 滞空都还没结算震地）。这里向该 Goal 询问。
				ICooldownSkill jumpGoal = findGoal(golem, GolemJumpAttackGoal.class);
				if (jumpGoal != null) {
					casting = jumpGoal.isCasting(golem);
					preparing = !casting && jumpGoal.isPreparing(golem);
				}
				// 落地后的余波段（如二段伤害还没结算）：Goal 已结束但仍算「施放中」。
				if (!casting && jump.isCasting(golem)) {
					casting = true;
					preparing = false;
				}
				long last = golem.getPersistentData().getLong(e.getKey().getID() + ":timestamp");
				if (last <= 0 || last > time) {
					// 还没放过：只有正在准备时才显示
					if (preparing) ans.add(new GolemSkillCDToClient.Entry(e.getKey().getDescriptionId(),
							0, true, "", false, true));
					continue;
				}
				rem = (int) (last + jump.getCoolDown(golem, e.getValue()) - time);
			} else if (e.getKey() instanceof ICooldownSkill skill) {
				rem = skill.getRemainingCooldown(golem);
				casting = skill.isCasting(golem);
				preparing = !casting && skill.isPreparing(golem);
			} else {
				continue;
			}
			if (rem > 0 || casting || preparing) {
				ans.add(new GolemSkillCDToClient.Entry(e.getKey().getDescriptionId(),
						Math.max(0, rem), true, "", casting, preparing));
			}
		}
		for (var wg : golem.goalSelector.getAvailableGoals()) {
			// 大跳已在上面按 Modifier 那一路处理过（冷却在 Modifier 的时间戳里），
			// 这里跳过它，否则会在列表里出现两行。
			if (wg.getGoal() instanceof GolemJumpAttackGoal) continue;
			if (!(wg.getGoal() instanceof ICooldownSkill skill)) continue;
			int rem = skill.getRemainingCooldown(golem);
			boolean casting = skill.isCasting(golem);
			boolean preparing = !casting && skill.isPreparing(golem);
			if (rem <= 0 && !casting && !preparing) continue;
			String key = skill.getCooldownNameKey();
			if (key != null) {
				ans.add(new GolemSkillCDToClient.Entry(key, Math.max(0, rem), true, "", casting, preparing));
			} else {
				ans.add(new GolemSkillCDToClient.Entry(skillName(wg.getGoal()),
						Math.max(0, rem), false, "", casting, preparing));
			}
		}
		// 施放中 / 准备中排到最上面（稳定排序，同状态内保持原顺序）
		ans.sort((a, b) -> Boolean.compare(b.inProgress(), a.inProgress()));
		return ans;
	}

	/** 在 goalSelector 里找指定类型的 Goal（大跳这类状态挂在 Goal 上、冷却挂在 Modifier 上的技能要用）。 */
	@Nullable
	private static ICooldownSkill findGoal(AbstractGolemEntity<?, ?> golem, Class<?> type) {
		for (var wg : golem.goalSelector.getAvailableGoals()) {
			if (type.isInstance(wg.getGoal()) && wg.getGoal() instanceof ICooldownSkill skill) return skill;
		}
		return null;
	}

	private static String skillName(Object goal) {
		String name = goal.getClass().getSimpleName();
		if (name.endsWith("AttackGoal")) name = name.substring(0, name.length() - "AttackGoal".length());
		else if (name.endsWith("Goal")) name = name.substring(0, name.length() - "Goal".length());
		return name.replaceAll("([a-z])([A-Z])", "$1 $2");
	}

}

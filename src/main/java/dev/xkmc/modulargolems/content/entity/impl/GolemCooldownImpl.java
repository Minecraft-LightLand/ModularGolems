package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.ICooldownSkill;
import net.minecraft.nbt.CompoundTag;

/**
 * 傀儡被回收成物品时保存各技能的剩余冷却，放置时再恢复。
 * 冷却有两个来源：冲锋/大跳这类存在实体 persistentData 时间戳里的，
 * 以及 {@link ICooldownSkill} 只存在 Goal 运行时字段里的（如 BaseRangedAttackGoal）。
 */
public interface GolemCooldownImpl extends GolemImplBase {

	default CompoundTag buildCooldownTag() {
		var self = asGolem();
		CompoundTag cd = new CompoundTag();
		long time = self.level().getGameTime();
		for (var e : self.getModifiersExtended().entrySet()) {
			String id = e.getKey().getID();
			if (e.getKey() instanceof EarthquakeHelper.Modifier m) {
				long last = self.getPersistentData().getLong(id + ":timestamp");
				int rem = (int) Math.max(0, last + m.getCoolDown(self, e.getValue()) - time);
				cd.putInt("e:" + id, rem);
			} else if (e.getKey() instanceof ChargeHelper.Modifier m) {
				long last = self.getPersistentData().getLong(id + ":timestamp");
				int rem = (int) Math.max(0, last + m.getCooldown(self, e.getValue()) - time);
				cd.putInt("c:" + id, rem);
			}
		}
		for (var wg : self.goalSelector.getAvailableGoals()) {
			if (wg.getGoal() instanceof ICooldownSkill skill) {
				// 技能已经打出伤害、仍在持续（如激光已开火）：玩家收回 = 手动结束，
				// 按已释放完毕写满冷却，否则收到一半再放出来能白嫖一次。
				// 蓄力/前摇阶段 {@code isActive} 为 false，收回不进冷却。
				int rem = skill.isActive(self)
						? Math.max(skill.getFullCooldown(self), skill.getRemainingCooldown(self))
						: skill.getRemainingCooldown(self);
				// 即使已就绪（rem == 0）也要写：还原时据此把技能标记为「就绪」，
				// 否则 attackTime 仍为 0，Goal 首次启动会当成初始冷却再走一整轮。
				cd.putInt("g:" + skill.getCooldownSaveKey(), rem);
			}
		}
		return cd;
	}

	default void applyCooldowns(CompoundTag cd) {
		if (cd == null || cd.isEmpty()) return;
		var self = asGolem();
		long time = self.level().getGameTime();
		for (var e : self.getModifiersExtended().entrySet()) {
			String id = e.getKey().getID();
			if (e.getKey() instanceof EarthquakeHelper.Modifier m) {
				String key = "e:" + id;
				if (cd.contains(key)) {
					self.getPersistentData().putLong(id + ":timestamp", time + cd.getInt(key) - m.getCoolDown(self, e.getValue()));
				}
			} else if (e.getKey() instanceof ChargeHelper.Modifier m) {
				String key = "c:" + id;
				if (cd.contains(key)) {
					self.getPersistentData().putLong(id + ":timestamp", time + cd.getInt(key) - m.getCooldown(self, e.getValue()));
				}
			}
		}
		for (var wg : self.goalSelector.getAvailableGoals()) {
			if (wg.getGoal() instanceof ICooldownSkill skill) {
				String key = "g:" + skill.getCooldownSaveKey();
				if (cd.contains(key)) skill.setRemainingCooldown(self, cd.getInt(key));
			}
		}
	}

}

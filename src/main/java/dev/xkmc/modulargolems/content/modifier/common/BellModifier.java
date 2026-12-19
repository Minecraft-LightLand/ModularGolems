package dev.xkmc.modulargolems.content.modifier.common;

import dev.xkmc.l2core.base.effects.EffectUtil;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.util.TauntUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

/**
 * 钟升级：傀儡想攻击时敲钟，把周围的敌人都吸引到自己身上并高亮。
 * <p>
 * 实际拉仇恨走 {@link TauntUtil}：它能处理 {@code Warden} / {@code AbstractPiglin} 这类
 * 「{@code getTarget()} 只读 Brain 记忆」的生物，以及本模组不是 {@code Enemy} 的敌对傀儡。
 */
public class BellModifier extends GolemModifier {

	public BellModifier() {
		super(StatFilterType.HEALTH, 1);
	}

	@Override
	public void onSetTarget(AbstractGolemEntity<?, ?> golem, Mob mob, int level) {
		var aabb = golem.getBoundingBox().inflate(48);
		var list = golem.level().getEntitiesOfClass(Mob.class, aabb,
				e -> TauntUtil.isEnemyOf(golem, e));
		boolean sound = false;
		for (var e : list) {
			if (!TauntUtil.canTaunt(golem, e)) continue;
			sound |= !e.getTags().contains("BellHit");
			e.getTags().add("BellHit");
			TauntUtil.taunt(golem, e);
		}
		if (sound) {
			golem.playSound(SoundEvents.BELL_BLOCK, 1, 1);
		}
	}
}

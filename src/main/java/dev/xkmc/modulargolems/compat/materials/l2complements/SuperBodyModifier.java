package dev.xkmc.modulargolems.compat.materials.l2complements;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import java.util.function.Consumer;

public class SuperBodyModifier extends GolemModifier {

	public SuperBodyModifier() {
		super(StatFilterType.HEALTH, 1);
	}

	@Override
	public void onRegisterFlag(Consumer<GolemFlags> addFlag) {
		addFlag.accept(GolemFlags.SUPER_BODY);
		addFlag.accept(GolemFlags.FREE_MOVE);
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		// 兜底：有些模组的强制效果/直接写入会绕过常规添加流程，每 tick 再摘一次控制属性修改器
		golem.stripActiveControlModifiers();
	}

}

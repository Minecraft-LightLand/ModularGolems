package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;

/** Config/mode logic lives on the golem entity itself; this marker groups it into the impl set. */
public interface GolemConfigImpl extends GolemImplBase {

	default int getFormAppearance() {
		return entityData().get(AbstractGolemEntity.FORM_APPEARANCE);
	}

	default void setFormAppearance(int mode) {
		entityData().set(AbstractGolemEntity.FORM_APPEARANCE, Math.floorMod(mode, 4));
	}

}

package dev.xkmc.modulargolems.compat.materials.common;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

public abstract class ClientModDispatch {

	public void dispatchClientSetup() {
	}

	/**
	 * 注册本联动专属的粒子 provider。
	 * <p>
	 * 只有该模组已加载时本类才会被实例化（见 {@code CompatManager#register}），
	 * 所以联动粒子天然是条件注册的，不需要在核心类里判断模组是否加载。
	 */
	public void dispatchParticleProviders(RegisterParticleProvidersEvent event) {
	}

	public void dispatchEntityLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {

	}

}

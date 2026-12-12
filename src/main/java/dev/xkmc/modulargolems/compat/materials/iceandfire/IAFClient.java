package dev.xkmc.modulargolems.compat.materials.iceandfire;

import dev.xkmc.modulargolems.compat.materials.common.ClientModDispatch;
import dev.xkmc.modulargolems.compat.materials.iceandfire.client.DragonBreathParticle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * 冰与火联动的客户端注册。
 * <p>
 * 由 {@code CompatManager} 在冰火已加载时实例化，服务端不会加载本类。
 */
@OnlyIn(Dist.CLIENT)
public class IAFClient extends ClientModDispatch {

	/**
	 * 尺寸系数。粒子内部已按原版公式算出 {@code quadSize}（0.1~0.2），
	 * 这里 1.0 表示与原版完全一致；想让吐息更粗可以整体调大。
	 */
	private static final float SIZE_SCALE = 1.0F;

	@Override
	public void dispatchParticleProviders(RegisterParticleProvidersEvent event) {
		event.registerSpriteSet(IAFParticles.DRAGON_BREATH_FIRE.get(),
				set -> new DragonBreathParticle.Factory(set, SIZE_SCALE));
		event.registerSpriteSet(IAFParticles.DRAGON_BREATH_ICE.get(),
				set -> new DragonBreathParticle.Factory(set, SIZE_SCALE));
	}

}
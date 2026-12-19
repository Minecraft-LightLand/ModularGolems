package dev.xkmc.modulargolems.compat.materials.iceandfire;

import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 冰与火联动的粒子类型。
 * <p>
 * 放在联动包里而不是 {@code GolemParticles}：这些粒子只在冰火加载时才有意义，
 * 对应贴图也来自冰火资源。{@link IAFDispatch} 只在冰火已加载时才会被实例化，
 * 因此这里的注册天然是条件注册的。
 */
public class IAFParticles {

	public static final DeferredRegister<ParticleType<?>> PARTICLES =
			DeferredRegister.create(Registries.PARTICLE_TYPE, ModularGolems.MODID);

	/**
	 * 龙息粒子（火）。贴图引用冰火资源，见
	 * {@code assets/modulargolems/particles/dragon_breath_fire.json}。
	 * <p>
	 * 用 {@link SimpleParticleType}：颜色与贴图完全由粒子 JSON 决定，尺寸由
	 * {@code DragonBreathParticle.Factory} 的构造参数固定，不需要逐次同步数据。
	 */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRAGON_BREATH_FIRE =
			PARTICLES.register("dragon_breath_fire", () -> new SimpleParticleType(false));

	/** 龙息粒子（冰）。 */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRAGON_BREATH_ICE =
			PARTICLES.register("dragon_breath_ice", () -> new SimpleParticleType(false));


	public static void register() {
		PARTICLES.register(ModularGolems.MOD_BUS);
	}

}
package dev.xkmc.modulargolems.compat.materials.iceandfire.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

/**
 * 龙息粒子（火 / 冰），贴图直接引用冰火资源。
 * <p>
 * <b>为什么不直接用冰火的 {@code ParticleDragonFlame/Frost}：</b>
 * 它们的 {@code getRenderType()} 返回 {@code ParticleRenderType.CUSTOM}，而 CUSTOM 的
 * {@code begin()} 只有 {@code depthMask(true)} + {@code disableBlend()}，既不 begin buffer 也不开混合；
 * 它们靠 {@code render()} 里自己开 Tesselator 并立刻 {@code end()} 强行提交，一旦和
 * {@code ParticleEngine} 的分组节奏错开，就会大面积不可见、只闪几帧（实测确认过）。
 * <p>
 * 这里继承 {@link TextureSheetParticle} 并返回 {@link ParticleRenderType#PARTICLE_SHEET_TRANSLUCENT}，
 * 混合、深度、批次全部交回引擎统一处理，同时保留冰火贴图的外观。
 * <p>
 * 贴图路径用<b>复数</b> {@code textures/particles/}：这是当前依赖的
 * {@code ice-and-fire-dragons-264231} 里的真实路径（另一个 iafenvoy 版 jar 用单数，不是本项目依赖）。
 */
@OnlyIn(Dist.CLIENT)
public class DragonBreathParticle extends TextureSheetParticle {

	/** 满亮（block 240 / sky 240），避免暗处发黑。 */
	private static final int FULL_BRIGHT = 15728880;
	/**
	 * 粒子寿命（tick），对齐冰火 {@code ParticleDragonFrost/Flame} 的 {@code lifetime = 30}。
	 * <p>
	 * 原版这个值写在 8 参构造器里，吐息（9 参，带 dragon）会先委托给它，
	 * 之后不再改 lifetime —— 所以<b>吐息和冰弹尾迹都是 30</b>，不存在两种寿命。
	 */
	private static final int LIFETIME = 30;

	protected DragonBreathParticle(ClientLevel level, double x, double y, double z,
			double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites, float sizeScale) {
		super(level, x, y, z, xSpeed, ySpeed, zSpeed);
		//
		// 尺寸对齐原版：ParticleDragonFrost <b>从不设置 quadSize</b>，
		// 沿用的是 SingleQuadParticle 的字段初值
		//   quadSize = 0.1F * (random(0.5~1.0)) * 2.0F  →  0.1 ~ 0.2，均值约 0.15
		// 所以原版粒子很小。之前直接写 0.9 大了约 6 倍，这就是「都太大了」的原因。
		// 这里保留同样的随机区间，只额外乘一个可调的全局系数。
		this.quadSize = (0.1F * (this.random.nextFloat() * 0.5F + 0.5F) * 2.0F) * sizeScale;
		this.setSize(0.2F, 0.2F);
		this.lifetime = LIFETIME;
		this.gravity = 0.0F;
		this.friction = 0.96F;
		this.hasPhysics = false;
		this.pickSprite(sprites);
	}

	@Override
	public int getLightColor(float partialTicks) {
		return FULL_BRIGHT;
	}

	@Override
	public void tick() {
		super.tick();
		// 原版不淡出（alpha 从不写入），但纯硬切观感生硬，这里补一个线性淡出。
		this.alpha = 1.0F - (float) this.age / this.lifetime;
	}


	@Override
	public @NotNull ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	/**
	 * 粒子工厂。
	 * <p>
	 * {@code sizeScale} 是对原版尺寸的全局缩放，1.0 表示与原版一致。
	 * 冰火构造器的 {@code dragonSize} 参数<b>不影响渲染尺寸</b> ——
	 * 它只参与速度扰动（{@code xd += ... * dragonSize}），
	 * 而 {@code quadSize} 原版从不赋值，一直是 {@code SingleQuadParticle} 的字段初值。
	 */
	@OnlyIn(Dist.CLIENT)
	public static class Factory implements ParticleProvider<SimpleParticleType> {

		private final SpriteSet sprites;
		private final float size;

		public Factory(SpriteSet sprites, float size) {
			this.sprites = sprites;
			this.size = size;
		}

		@Override
		public DragonBreathParticle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			return new DragonBreathParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites, size);
		}

	}

}
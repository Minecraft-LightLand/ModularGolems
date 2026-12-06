package dev.xkmc.modulargolems.mixin;

import com.github.alexmodguy.alexscaves.client.particle.CandicornChargeParticle;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 让 AC 的 {@code CANDICORN_CHARGE} 冲锋环支持按体型缩放。
 * <p>
 * 那个粒子的尺寸写死在 {@code getQuadSize} 里：
 * <pre>
 *   float f = 8.0F;
 *   return this.quadSize * Mth.clamp(age * 2 / lifetime, 0, 1) * f;
 * </pre>
 * 峰值 quadSize 恒为 {@code 0.3 × 1 × 8 = 2.4}（quad 顶点范围 [-1,1] → 直径约 4.8 格），
 * 与实体体型无关。咒魂（{@code 18 × bbHeight}，直径约 {@code 3.6 × bbHeight} 格）和
 * 浮云（{@code 20 × bbWidth}，直径约 {@code 4 × bbWidth} 格）都随体型线性放大，
 * 所以傀儡体型变大后这个环显得特别小。
 * <p>
 * 做法：只改 {@code getQuadSize} 里那个 {@code 8.0F} 常量。
 * <b>不用 {@code @Shadow} 声明 {@code level}/{@code age}/{@code lifetime}</b> ——
 * 它们声明在父类 {@code Particle} 上，{@code @Shadow} 找不到会直接抛
 * {@code InvalidMixinException}；而 {@code protected} 又无法从外部强转访问。
 * 改常量只依赖目标类自己的字节码，最稳。
 * <p>
 * 傀儡生成粒子时把<b>自己的实体 id</b> 传进 {@code xSpeed}（AC 原版也是传实体 id），
 * 这里通过 {@code @Shadow candicornId} 反查体型。
 */
@Pseudo
@Mixin(CandicornChargeParticle.class)
public class CandicornChargeSizeMixin {

	/** 目标实体 id：AC 原版传 {@code CandicornEntity} 的 id，傀儡传自己的。 */
	@Shadow
	private int candicornId;

	@Unique
	private float mg$sizeScale = -1.0F;

	/**
	 * 把 {@code getQuadSize} 里的放大系数 8.0F 换成「8.0F × 体型倍数」。
	 * <p>
	 * 原版 8.0F 对应直径约 4.8 格，系数 0.35 让环直径约 {@code 1.7 × bbHeight} 格 ——
	 * 比咒魂（{@code 3.6 × bbHeight}）小一半，因为糖果的环本身带外发光、
	 * 视觉占比比咒魂那种细线环大，按同尺寸会显得过于铺张。
	 */
	@ModifyConstant(method = "getQuadSize", constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 8.0F), remap = false, require = 0)
	private float mg$golemRingSize(float original) {
		if (mg$sizeScale < 0) {
			mg$sizeScale = mg$resolveScale();
		}
		if (mg$sizeScale <= 0) return original;
		return original * mg$sizeScale;
	}

	@Unique
	private float mg$resolveScale() {
		if (candicornId < 0) return 0.0F;
		// 用目标类自己的 getLevel 拿不到（protected），改从客户端世界查实体：
		// 粒子每帧都在渲染，这里只在首次解析时查一次，开销可接受。
		Entity e = mg$findEntity(candicornId);
		if (!(e instanceof AbstractGolemEntity<?, ?> golem)) return 0.0F;
		return (float) Math.max(0.35D, golem.getBbHeight() * 0.35D);
	}

	@Unique
	private static Entity mg$findEntity(int id) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		var level = mc.level;
		return level == null ? null : level.getEntity(id);
	}

}

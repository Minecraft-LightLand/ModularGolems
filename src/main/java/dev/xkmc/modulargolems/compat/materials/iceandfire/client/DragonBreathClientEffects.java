package dev.xkmc.modulargolems.compat.materials.iceandfire.client;

import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.impl.GolemBeamSource;
import dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * 龙息客户端粒子生成。由 {@code DragonBreathModifier.onClientTick} 通过 DistExecutor 调用。
 * <p>
 * 复刻原版 {@code stimulateFire}：沿嘴部到命中点的射线撒粒子。<b>形状是一条有粗度的直线</b>，
 * 不是扇形 —— 原版判定（{@code destroyAreaBreath}）就是沿这条射线逐点按半径取 AABB，
 * 粒子必须在视觉上盖住这条判定带，否则会出现「打得到但看不见粒子」的割裂感。
 * <p>
 * 粗度由 {@link #BEAM_RADIUS} 控制：粒子在射线周围这个半径的圆柱内随机偏移。
 * 这个值应当和 {@code DragonBreathAttackGoal} 的判定半径（{@code DragonBreathModifier.RADIUS}）
 * 大致相当，视觉才和伤害对得上。
 * <p>
 * <b>为什么不用冰火自己的 {@code ParticleDragonFlame/Frost}：</b>
 * 它们的 {@code getRenderType()} 返回 {@code ParticleRenderType.CUSTOM}，而 CUSTOM 的
 * {@code begin()} 只有 {@code depthMask(true)} + {@code disableBlend()}，<b>既不 begin buffer 也不开混合</b>。
 * 它们靠在 {@code render()} 里自己绑贴图、自己开 Tesselator 并立刻 {@code end()} 强行提交来绕过引擎批次，
 * 一旦和 {@code ParticleEngine} 的分组渲染节奏错开，就会出现「大部分时间不可见、偶尔闪几帧」的现象
 * （实测日志里 renderType=CUSTOM 已确认）。
 * <p>
 * 现在改用 MG 自己注册的 {@code GolemParticles.DRAGON_BREATH_FIRE/ICE}：粒子类继承
 * {@code TextureSheetParticle} 并返回原版 {@code PARTICLE_SHEET_TRANSLUCENT}，贴图仍指向冰火资源，
 * 既保留原版外观，又把混合/深度/批次交回引擎统一处理。
 */
public final class DragonBreathClientEffects {

	/** 每 tick 沿射线的采样点数（原版约 100）。 */
	private static final int SAMPLES = 100;
	private static final double RANGE = 40.0D;
	private static final double MUZZLE_DROP = -0.35D;
	/**
	 * 光束视觉半径（格）。粒子在射线周围这个半径的圆柱内随机分布，
	 * 让吐息看起来是一根粗柱而不是一条细线。
	 * <p>
	 * 与判定半径 {@code DragonBreathModifier.RADIUS}（3.5）对齐：判定是半径 3.5 的立方体，
	 * 视觉略小于判定属于正常（判定本来就该略微宽容）。
	 */
	private static final double BEAM_RADIUS = 1.6D;
	/** 粒子沿射线的初速（格/tick），朝吐息方向轻微前推，制造流动感。 */
	private static final double FLOW_SPEED = 0.06D;
	/** 粒子侧向扩散速度，让粗柱边缘有绒毛感而不是硬边。 */
	private static final double WISP_SPEED = 0.035D;

	private DragonBreathClientEffects() {
	}

	public static void tick(AbstractGolemEntity<?, ?> golem, DragonKind kind) {
		// 雷龙不撒粒子：视觉交给闪电束实体。
		if (kind == DragonKind.LIGHTNING) return;
		if (!(golem.level() instanceof ClientLevel level)) return;
		Vec3 from = golem.getBeamOrigin().add(0.0D, MUZZLE_DROP, 0.0D);
		Vec3 dir = GolemBeamSource.lookVector(golem, 1.0F).normalize();
		Vec3 far = from.add(dir.scale(RANGE));
		Vec3 hit = level.clip(new ClipContext(from, far,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, golem)).getLocation();
		double dist = from.distanceTo(hit);
		if (dist < 0.01D) return;
		// 用 MG 自己注册的龙息粒子：贴图引用冰火资源，渲染走原版 PARTICLE_SHEET_TRANSLUCENT。
		ParticleOptions particle = kind == DragonKind.ICE
				? IAFParticles.DRAGON_BREATH_ICE.get()
				: IAFParticles.DRAGON_BREATH_FIRE.get();
		var random = golem.getRandom();
		// 与 dir 垂直的两个基向量，用来把粒子撒在射线周围的圆柱截面里。
		// dir 接近竖直时 (0,1,0) 叉乘会退化，换个参考轴。
		Vec3 side = dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
		if (side.lengthSqr() < 1.0E-6D) side = dir.cross(new Vec3(1.0D, 0.0D, 0.0D));
		side = side.normalize();
		Vec3 up = side.cross(dir).normalize();
		// 复刻原版 stimulateFire：沿射线约 100 个采样点，每点 1/6 概率生成粒子。
		for (int i = 0; i < SAMPLES; i++) {
			if (random.nextInt(6) != 0) continue;
			double t = (double) i / SAMPLES;
			Vec3 axis = from.add(dir.scale(t * dist));
			// 截面内均匀取点：sqrt 保证面积均匀（不取会在圆心堆积）。
			double theta = random.nextDouble() * Math.PI * 2.0D;
			double r = BEAM_RADIUS * Math.sqrt(random.nextDouble());
			Vec3 offset = side.scale(r * Math.cos(theta)).add(up.scale(r * Math.sin(theta)));
			Vec3 p = axis.add(offset);
			// 沿光束前推一点 + 径向轻微外扩，让粗柱有流动和绒毛边。
			Vec3 radial = offset.lengthSqr() > 1.0E-6D ? offset.normalize() : Vec3.ZERO;
			level.addParticle(particle, p.x, p.y, p.z,
					dir.x * FLOW_SPEED + radial.x * WISP_SPEED,
					dir.y * FLOW_SPEED + radial.y * WISP_SPEED,
					dir.z * FLOW_SPEED + radial.z * WISP_SPEED);
		}
	}

}
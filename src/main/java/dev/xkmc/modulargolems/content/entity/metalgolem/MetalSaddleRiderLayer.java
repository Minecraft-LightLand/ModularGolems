package dev.xkmc.modulargolems.content.entity.metalgolem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.util.StandingRiderUtil;
import net.minecraft.util.FastColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 肩鞍乘客跟着大型傀儡一起渲染，从而继承它的走路左右摆动。
 * <p>
 * 关键：本层的 {@code pose} 已经过 {@code MetalGolemRenderer} 的完整变换链：
 * {@code setupRotations}（Y(180 - bodyRot) + 抬升 bbHeight/2 + Z(swayRoll)）
 * → {@code scale(getScale())} → {@code translate(0, -1.501, 0)}。
 * <p>
 * 因此这里必须把 {@code positionRider} 算出的世界偏移反推回模型空间，不能再凭符号猜：
 * 世界偏移 = Y(-bodyRot) · (r·tx, -r·(ty - 1.501), -r·tz)，
 * 要它等于 Y(-bodyRot) · (seatX, seatY, seatZ)，就得到
 * <pre>
 *   tx =  seatX / r
 *   ty =  1.501 - seatY / r
 *   tz = -seatZ / r
 * </pre>
 * 少除以 r 会随体型放大，ty 写反就会出现「数值越小反而越高」。
 */
@OnlyIn(Dist.CLIENT)
public class MetalSaddleRiderLayer extends RenderLayer<MetalGolemEntity, MetalGolemModel> {

	/** 本层正在嵌套渲染乘客时置 true，让 RenderLivingEvent 的拦截器放行这一次嵌套渲染。 */
	public static boolean IN_LAYER = false;

	/** {@code GolemDefaultLayer} 在模型空间里做的固定下移量。 */
	private static final double MODEL_TRANSLATE_Y = 1.501D;

	public MetalSaddleRiderLayer(MetalGolemRenderer parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, MetalGolemEntity golem,
					   float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		if (golem.getPassengers().isEmpty() || !golem.hasGolemSaddle()) return;
		float scale = golem.getScale();
		if (scale <= 0) return;
		var mc = Minecraft.getInstance();
		for (Entity passenger : golem.getPassengers()) {
			if (passenger == mc.cameraEntity && mc.options.getCameraType().isFirstPerson())
				continue;

			boolean center = golem.isCenterSeat(passenger);
			var seat = golem.getSeatOffset(passenger);
			// 与 positionRider 同一套：中间站立位不叠加骑坐下沉量。
			// 与 positionRider(MetalSeatImpl) 保持同一套：getVehicleAttachmentPoint 是原版「附着点」语义(会被 positionRider 相减、符号相反)，
			// 这里要用等价于 1.20 getMyRidingOffset 的 getRidingSink（乘客是傀儡时；玩家取 0），否则乘客渲染会浮空。
			double riderOffset = center ? 0 : (passenger instanceof AbstractGolemEntity<?, ?> g ? g.getRidingSink() : 0);
			double seatY = riderOffset + golem.getPassengersRidingOffset() + seat.y();
			pose.pushPose();
			pose.translate(seat.x() / scale, (float) (MODEL_TRANSLATE_Y - seatY / scale), -seat.z() / scale);
			// 抵消父级旋转，让乘客回到世界坐标系（否则会被父级的 scale(-1,-1,1) 上下翻转）。
			// 父级净旋转 R = Y(180 - bodyRot) * Z(sway) * Z(180)。
			// 这里补 Z(180) → Y(180 + bodyRot)：
			//   净旋转 = Y(180-bodyRot) * Z(sway) * Z(180) * Z(180) * Y(180+bodyRot)
			//          = Y(180-bodyRot) * Z(sway) * Y(180-bodyRot)^-1
			// 正好是"绕大型傀儡朝向轴的摇摆"，与傀儡身体的左右摆动完全一致、且不随视角变化。
			// （之前多补了一个 Z(-sway)，因为 Y(180+bodyRot) 已经是 Y(180-bodyRot) 的逆，
			//   结果变成 Roll*Z(-sway) 的残留项，随 bodyRot 变化，才表现为不同视角摇晃幅度不同。）
			pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
			pose.mulPose(Axis.YP.rotationDegrees(180.0F + golem.yBodyRot));
			// 父级已经 scale(getScale()) 把整个大型傀儡放大了；乘客如果继承这个缩放会跟着变大。
			// 这里乘回 1/scale 抵消，让乘客按自己的实际大小渲染（乘客自己的 renderer 再套它自己的体型）。
			pose.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
			EntityRenderer<? super Entity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(passenger);
			if (renderer != null) {
				// 中间位强制站立：临时让坐骑的 shouldRiderSit 返回 false，渲染器就不会把模型摆成骑坐姿势。
				if (center) golem.setCenterRiderStanding(true);
				// 中间位要求站姿。TLM 之类的模型包动画直接读 getVehicle()，不看 shouldRiderSit()，
				// 所以这一段渲染期间把它伪装成「没在骑」，渲染完立刻恢复。
				if (center) StandingRiderUtil.push(passenger);
				// 嵌套渲染期间放行拦截器，否则这一次渲染会被当成"乘客的独立渲染"取消掉。
				IN_LAYER = true;
				try {
					if (mc.shouldEntityAppearGlowing(passenger)) {
						// 发光乘客要额外用 outline buffer 画一遍，否则模型有了、描边永远没有：
						// 原版靠 LevelRenderer 把 buffer 换成 OutlineBufferSource 来实现描边，
						// 而乘客的独立渲染被 MetalSaddleRiderRenderBlocker 取消了，那一遍不会发生。
						renderWithOutline(passenger, renderer, golem, partialTick, pose, buffer, light);
					} else {
						renderer.render(passenger, 0.0F, partialTick, pose, buffer, light);
					}
				} finally {
					IN_LAYER = false;
					if (center) StandingRiderUtil.pop(passenger);
				}
				if (center) golem.setCenterRiderStanding(false);
			}
			pose.popPose();
		}
	}

	/**
	 * 用 outline buffer 额外渲染一遍乘客，得到和原版高亮一致的描边。
	 * <p>
	 * 流程照抄 {@code LevelRenderer}：取 {@code renderBuffers().outlineBufferSource()}，
	 * 按实体队伍色 {@code setColor} 后正常渲染，描边由 {@code RenderType.outline} 那条路径产出。
	 * <p>
	 * <b>不要</b>在这里调 {@code endOutlineBatch()}：原版是整帧所有实体画完后统一 flush 一次，
	 * 中途 flush 会把坐骑自己已经写进同一批次的描边提前交出去，颜色也会被串掉。
	 * 这里只负责把乘客写进同一个批次，画完把颜色恢复成坐骑的。
	 */
	private static void renderWithOutline(Entity passenger, EntityRenderer<? super Entity> renderer,
			Entity owner, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
		var outlines = Minecraft.getInstance().renderBuffers().outlineBufferSource();
		int color = passenger.getTeamColor();
		outlines.setColor(FastColor.ARGB32.red(color), FastColor.ARGB32.green(color),
				FastColor.ARGB32.blue(color), 255);
		// 正常那一遍：模型本体。
		renderer.render(passenger, 0.0F, partialTick, pose, buffer, light);
		// outline 那一遍：写进共用的描边批次，等原版整帧结束统一 flush。
		renderer.render(passenger, 0.0F, partialTick, pose, outlines, light);
		// 恢复成坐骑的颜色，避免后续写进同一批次的内容被染成乘客的描边色。
		int ownerColor = owner.getTeamColor();
		outlines.setColor(FastColor.ARGB32.red(ownerColor), FastColor.ARGB32.green(ownerColor),
				FastColor.ARGB32.blue(ownerColor), 255);
	}

}

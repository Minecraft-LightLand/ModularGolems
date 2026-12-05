package dev.xkmc.modulargolems.content.entity.dog;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 骑乘者在犬形激流旋身时跟随一起旋转。
 * <p>
 * 原版把乘客作为独立实体渲染，拿不到坐骑 setupRotations 的 poseStack，所以旋身时乘客不会跟着转。
 * 这里改成：渲染完乘客后把它的 UUID 记入 {@link #BLOCKED}，{@link DogRiderRenderBlocker} 在 RenderLivingEvent.Pre
 * 里取消它自己的渲染；于是乘客只在犬形已旋转的 poseStack 内被画一次，自然跟着翻滚。
 */
@OnlyIn(Dist.CLIENT)
public class DogRiderLayer extends RenderLayer<DogGolemEntity, DogGolemModel> {

	public static final Set<UUID> BLOCKED = new HashSet<>();

	/**
	 * 座位高度微调（格）。数值越大坐得越高；浮空调小、陷进身体调大。
	 */
	private static final float SEAT_HEIGHT_TRIM = 1.5F;


	public DogRiderLayer(DogGolemRenderer parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, DogGolemEntity dog,
		float legAngle, float legSwing, float bob, float ageInTicks, float yRot, float xRot) {
		if (dog.getPassengers().isEmpty() || !dog.isAutoSpinAttack()) return;
		for (Entity passenger : dog.getPassengers()) {
			if (passenger == Minecraft.getInstance().cameraEntity && Minecraft.getInstance().options.getCameraType().isFirstPerson())
				continue;
			BLOCKED.remove(passenger.getUUID());
			// 与 DogGolemEntity.positionRider 共用同一份鞍座偏移算法，避免两边漂移
			var seat = DogGolemEntity.seatPos(dog.getBbWidth(), dog.getScale(), dog.seatBackCount(), dog.slotOf(passenger));
			double seatY = passenger.getMyRidingOffset() + dog.getPassengersRidingOffset() + seat.y();
			pose.pushPose();
			// 与 MetalSaddleRiderLayer 同一套换算：
			// 父级 pose 已被 AbstractGolemRenderer#scale 放大，所以世界尺度的量都要除以 scale
			// 回到模型空间。seatY / seat.z 都是世界尺度，必须一起除，否则体型一变就漂。
			float scale = (float) dog.getScale();
			// 旋身时 setupRotations 已把原点抬到身体中心（bbHeight * 0.5，模型空间），
			// 座位高度相对这个中心取值，所以要减掉同样的量。
			double center = dog.getBbHeight() * 0.5D;
			pose.translate(seat.x() / scale,
					(float) (seatY / scale - center) + SEAT_HEIGHT_TRIM,
					-seat.z() / scale);
			// 把座位从身体下方翻到背上。
			pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
			pose.mulPose(Axis.YP.rotationDegrees(180.0F));
			// 内层 renderer 在乘客骑乘时用的是「坐骑」的 yBodyRot（不是玩家的），这里叠加坐骑 yaw 抵消，
			// 于是玩家朝向只由坐骑决定、始终朝前，不随视角旋转（取值已实测校准）。
			pose.mulPose(Axis.YP.rotationDegrees(dog.yBodyRot));
			EntityRenderer<? super Entity> r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(passenger);
			if (r != null) r.render(passenger, 0.0F, bob, pose, buffer, light);
			pose.popPose();
			BLOCKED.add(passenger.getUUID());
		}
	}

}

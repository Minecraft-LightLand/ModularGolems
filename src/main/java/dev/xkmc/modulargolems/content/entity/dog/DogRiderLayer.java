package dev.xkmc.modulargolems.content.entity.dog;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Renders the rider inside the dog's already-rotated pose stack while it spin-charges, and marks it
 * so its own render is cancelled that frame.
 */
public class DogRiderLayer extends RenderLayer<DogGolemEntity, DogGolemModel> {

	public static final Set<UUID> BLOCKED = new HashSet<>();

	private static final float SEAT_HEIGHT_TRIM = 1.5F;


	public DogRiderLayer(DogGolemRenderer parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, DogGolemEntity dog,
		float legAngle, float legSwing, float bob, float ageInTicks, float yRot, float xRot) {
		if (dog.getPassengers().isEmpty() || !dog.isAutoSpinAttack()) return;
		for (Entity passenger : dog.getPassengers()) {
			if (passenger == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson())
				continue;
			BLOCKED.remove(passenger.getUUID());
			// 与 DogGolemEntity.positionRider 共用同一份鞍座偏移算法，避免两边漂移
			var seat = dog.seatPos(passenger);
			// 与 DogSeatImpl.positionRider 一致：getVehicleAttachmentPoint 符号相反(会被 positionRider 相减)，这里用等价 getMyRidingOffset 的 getRidingSink(傀儡)/0(玩家)。
			double seatY = (passenger instanceof AbstractGolemEntity<?, ?> g ? g.getRidingSink() : 0) + dog.getPassengersRidingOffset() + seat.y();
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
			pose.mulPose(Axis.YP.rotationDegrees(dog.yBodyRot));
			EntityRenderer<? super Entity> r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(passenger);
			if (r != null) r.render(passenger, 0.0F, bob, pose, buffer, light);
			pose.popPose();
			BLOCKED.add(passenger.getUUID());
		}
	}

}

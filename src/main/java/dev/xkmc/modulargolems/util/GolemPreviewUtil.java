package dev.xkmc.modulargolems.util;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.joml.Quaternionf;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Renders golem previews in container screens.
 */
public class GolemPreviewUtil {

	public static final int ANCHOR_X = 32;
	public static final int ANCHOR_Y = 80;
	public static final int HALF_W = 29;
	public static final int HEIGHT = 64;
	public static final int FOOT_MARGIN = 8;

	private static final double TRACK_RANGE = 50.0;

	public record Adjustment(int anchorX, int anchorY, int halfWidth, int height, int footMargin) {
		public static Adjustment none() {
			return new Adjustment(0, 0, 0, 0, 0);
		}
	}

	public static void render(GuiGraphics g, int leftPos, int topPos, Entity entity, float scale,
			int mx, int my) {
		render(g, leftPos, topPos, entity, scale, Adjustment.none(), mx, my);
	}

	public static void render(GuiGraphics g, int leftPos, int topPos, Entity entity, float scale,
			Adjustment adjustment, int mx, int my) {
		int x = leftPos + ANCHOR_X + adjustment.anchorX();
		int y = topPos + ANCHOR_Y + adjustment.anchorY();
		renderAt(g, x, y, entity, scale, adjustment, true, mx, my);
	}

	public static void renderAt(GuiGraphics g, int x, int y, Entity entity, float scale, int mx, int my) {
		renderAt(g, x, y, entity, scale, Adjustment.none(), true, mx, my);
	}

	public static void renderAtUnclipped(GuiGraphics g, int x, int y, Entity entity, float scale,
			int mx, int my) {
		renderAt(g, x, y, entity, scale, Adjustment.none(), false, mx, my);
	}

	private static void renderAt(GuiGraphics g, int x, int y, Entity entity, float scale,
			Adjustment adjustment, boolean clip, int mx, int my) {
		if (!(entity instanceof LivingEntity living)) return;
		if (living instanceof AbstractGolemEntity<?, ?> golem) {
			float size = golem.getScale();
			if (size > 1e-4F) scale /= size;
			// 离屏傀儡（由物品 NBT 临时造出来的 dummy）不在世界实体表里，永远不会被 tick，
			// tickCount 停在 0 → 女仆皮肤的动画时间轴不推进，武器动作卡在第一帧。
			// 这里把它的 tickCount 对齐到玩家，和物品栏里渲染傀儡模型的做法一致。
			var mc = Minecraft.getInstance();
			if (mc.player != null && mc.level != null && mc.level.getEntity(golem.getId()) != golem) {
				golem.tickCount = mc.player.tickCount;
			}
		}
		float ax = (float) Math.atan((x - mx) / TRACK_RANGE);
		float ay = (float) Math.atan((y - 40 - my) / TRACK_RANGE);
		int halfW = HALF_W + adjustment.halfWidth();
		int height = HEIGHT + adjustment.height();
		int foot = FOOT_MARGIN + adjustment.footMargin();
		if (clip) {
			g.enableScissor(x - halfW, y - height, x + halfW, y + foot);
		}
		renderEntity(g, x, y, scale, ax, ay, living);
		if (clip) {
			g.disableScissor();
		}
	}

	/**
	 * 自己算相机与缩放，不用 {@link InventoryScreen#renderEntityInInventoryFollowsAngle}。
	 * <p>
	 * 1.21 把该方法的签名改成「矩形 + yOffset」，但<b>内部会自己 enableScissor</b>，而且用的是
	 * 绝对屏幕坐标。调用方（JEI 等）通常已经把 PoseStack 平移过了，裁剪框就与实体错位，
	 * 结果实体被整块裁掉、只剩背景。这里直接按 1.20 的点式语义自己搭变换，
	 * 裁剪交给调用方决定。
	 */
	private static void renderEntity(GuiGraphics g, int x, int y, float scale, float angleX, float angleY,
			LivingEntity entity) {
		int sc = Math.max(1, (int) scale);
		// 锚点就是脚底，不要再减去半个身高。
		// 变换链是 scale(sc,sc,-sc) → rotateZ(PI) → translate(x,y)：
		// rotateZ(PI) 已经把 y 取反，模型 y=0（脚底）正好落在 (x, y)，向上生长。
		// 之前多减了 bbHeight*sc/2，等于把整只实体抬高了半个身高。

		// 与 1.20 的 renderEntityInInventoryFollowsAngle 完全一致的朝向计算
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf tilt = new Quaternionf().rotateX(angleY * 20.0F * (float) (Math.PI / 180.0));
		rot.mul(tilt);

		float bodyRot = entity.yBodyRot;
		float yRot = entity.getYRot();
		float xRot = entity.getXRot();
		float headRotO = entity.yHeadRotO;
		float headRot = entity.yHeadRot;
		entity.yBodyRot = 180.0F + angleX * 20.0F;
		entity.setYRot(180.0F + angleX * 40.0F);
		entity.setXRot(-angleY * 20.0F);
		entity.yHeadRot = entity.getYRot();
		entity.yHeadRotO = entity.getYRot();

		PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate(x, y, 50.0);
		pose.scale(sc, sc, -sc);
		pose.mulPose(rot);
		Lighting.setupForEntityInInventory();
		EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
		dispatcher.setRenderShadow(false);
		dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose, g.bufferSource(),
				LightTexture.FULL_BRIGHT);
		// 必须在 bufferSource 刷出之后才能改光照状态，否则本帧实体用的是下一套光照
		g.flush();
		dispatcher.setRenderShadow(true);
		pose.popPose();
		// 恢复物品 3D 光照。官方的 renderEntityInInventory 末尾就有这一步；
		// 少了它，实体预览之后的所有物品图标（如 JEI 里紧跟着画的胚料图标）
		// 都会沿用 setupForEntityInInventory 的平光设置，看起来发灰/发暗。
		Lighting.setupFor3DItems();

		entity.yBodyRot = bodyRot;
		entity.setYRot(yRot);
		entity.setXRot(xRot);
		entity.yHeadRotO = headRotO;
		entity.yHeadRot = headRot;
	}

	private GolemPreviewUtil() {
	}

}

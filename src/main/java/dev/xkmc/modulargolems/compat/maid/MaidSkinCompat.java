package dev.xkmc.modulargolems.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.api.event.ConvertMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGarageKit;
import com.mojang.blaze3d.audio.SoundBuffer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemBannerUtil;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.util.StandingRiderUtil;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.ClientSkinDispatch;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.SpecialRenderSkin;
import dev.xkmc.modulargolems.content.menu.equipment.EquipmentsScreen;
import dev.xkmc.modulargolems.events.event.HumanoidSkinEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class MaidSkinCompat {

	private static final ResourceLocation MAID_BUTTON = new ResourceLocation("touhou_little_maid", "textures/gui/maid_gui_button.png");

	/**
	 * 女仆模型站在大型傀儡肩鞍「中间站立位」时的额外抬高（格）。
	 * <p>
	 * 中间位是站姿，女仆模型比普通人形矮一截，沿用坐姿的补偿会陷进肩鞍里。
	 * 穿模就调大，浮空就调小。
	 */
	private static final float CENTER_STAND_LIFT = 0.3F;

	private static EntityMaidRenderer RENDERER;

	@SubscribeEvent
	public static void onMaidConvert(ConvertMaidEvent event) {
		if (!(event.getEntity() instanceof HumanoidGolemEntity golem)) return;
		MaidWrapper data = golem.renderCompatData instanceof MaidWrapper ans ? ans : new MaidWrapper(golem);
		event.setMaid(data);
	}

	@SubscribeEvent
	public static void onHumanoidSkin(HumanoidSkinEvent event) {
		ItemStack stack = event.getStack();
		if (stack.is(InitItems.GARAGE_KIT.get())) {
			var id = ItemGarageKit.getMaidData(stack).getString("ModelId");
			event.setSkin(new MaidSkin(id));
		} else {
			HumanoidGolemEntity golem = event.getGolem();
			String modelId = golem.getMaidModelId();
			if (!modelId.isEmpty()) {
				event.setSkin(new MaidSkin(modelId));
			}
		}
	}

	@SubscribeEvent
	public static void onScreenInit(ScreenEvent.Init.Post event) {
		if (!(event.getScreen() instanceof EquipmentsScreen screen)) return;
		var golem = screen.getMenu().golem;
		if (golem == null) return;
		int x = screen.getGuiLeft() + 150;
		int y = screen.getGuiTop() + 6;
		if (golem instanceof HumanoidGolemEntity human) {
			screen.addSkinWidget(new MaidSkinButton(x, y, human, b -> {
				var mc = Minecraft.getInstance();
				if (mc.player != null) {
					mc.setScreen(new GolemMaidModelGui(human, screen));
				}
			}));
			screen.addSkinWidget(new MaidSoundButton(x - 10, y, human, b -> {
				var mc = Minecraft.getInstance();
				if (mc.player != null) {
					GolemMaidSoundGui.open(human, screen);
				}
			}));
		} else {
			// 大型 / 犬型傀儡只有女仆音效包，没有女仆模型：只给音效按钮，占人形皮肤按钮的位置
			screen.addSkinWidget(new MaidSoundButton(x, y, golem, b -> {
				var mc = Minecraft.getInstance();
				if (mc.player != null) {
					GolemMaidSoundGui.open(golem, screen);
				}
			}));
		}
	}

	@SubscribeEvent
	public static void onPlaySoundSource(PlaySoundSourceEvent event) {
		if (event.getSound() instanceof GolemMaidSoundInstance inst) {
			SoundBuffer buffer = inst.getSoundBuffer();
			if (buffer != null) {
				event.getChannel().attachStaticBuffer(buffer);
				event.getChannel().play();
			}
		}
	}

	public static void addLayers(EntityRenderersEvent.AddLayers event) {
		RENDERER = new EntityMaidRenderer(event.getContext());
	}

	/**
	 * 这个傀儡是不是坐在大型傀儡双肩鞍的「中间站立位」。
	 * <p>
	 * 那里要求站姿，女仆模型的高度补偿和坐姿不同，需要单独判断。
	 */
	private static boolean isCenterStanding(HumanoidGolemEntity golem) {
		// 站姿渲染期间 getVehicle() 会被遮蔽成 null，所以先看标记再退回坐骑判断。
		if (StandingRiderUtil.isStanding(golem)) return true;
		return golem.getVehicle() instanceof MetalGolemEntity metal && metal.isCenterSeat(golem);
	}

	/**
	 * 普通皮肤作为乘客时的骑乘偏移（与 {@code HumanoidGolemEntity#getMyRidingOffset} 默认值一致）。
	 */
	private static double normalRideOffset(float bbHeight) {
		return -bbHeight * 0.34D + 0.25D;
	}

	/**
	 * 女仆模型作为乘客时所需的骑乘偏移：模型比普通皮肤矮，要抬得更高才坐得正。
	 */
	private static double maidRideOffset(float bbHeight) {
		return -bbHeight * 0.005D + 0.25D;
	}

	/**
	 * 渲染层抬高量 = 女仆所需的骑乘偏移 - 实体当前使用的偏移。
	 * <p>
	 * 实体位置统一按普通皮肤的偏移摆放（这样碰撞箱和其他皮肤一致），
	 * 女仆模型再在这里补上差值。
	 */
	private static float rideLift(HumanoidGolemEntity golem) {
		float bb = golem.getBbHeight();
		return (float) (maidRideOffset(bb) - normalRideOffset(bb));
	}

	private record MaidSkin(String id) implements SpecialRenderSkin {

		@Override
		public void render(HumanoidGolemEntity entity, float f1, float f2, PoseStack stack, MultiBufferSource source, int i) {
			if (RENDERER == null) return;
			stack.pushPose();
			try {
				float r = entity.getScale();
				// 女仆模型比普通皮肤矮，坐下时需要在渲染层单独抬高，让模型视觉上和其他皮肤一致。
				// 这个补偿绝不能放到 getMyRidingOffset 里 —— 那会移动实体本身，F3+B 的红框
				// （画的是 bounding box）会跟着上移，表现为「坐下后碰撞箱不下移」。
				if (entity.isPassenger()) {
					float lift = rideLift(entity);
					if (isCenterStanding(entity)) lift += CENTER_STAND_LIFT;
					stack.translate(0, lift, 0);
				}
				stack.scale(r, r, r);
				RENDERER.render(entity, f1, f2, stack, source, i);
			} catch (Exception e) {
				ModularGolems.LOGGER.debug("Error rendering golem with TLM skin", e);
			} finally {
				stack.popPose();
			}
		}

	}

	private static final class MaidWrapper implements IMaid {

		private final HumanoidGolemEntity mob;

		private final ItemStack[] maidAnimItemCache = {ItemStack.EMPTY, ItemStack.EMPTY};

		private MaidWrapper(HumanoidGolemEntity mob) {
			this.mob = mob;
			mob.renderCompatData = this;
		}

		@Override
		public Mob asEntity() {
			return mob;
		}

		@Override
		public String getModelId() {
			if (ClientSkinDispatch.get(mob) instanceof MaidSkin skin)
				return skin.id();
			return "";
		}

		@Override
		public boolean isYsmModel() {
			return false;
		}

		@Override
		public String getYsmModelId() {
			return "";
		}

		@Override
		public String getYsmModelTexture() {
			return "";
		}

		@Override
		public Component getYsmModelName() {
			return Component.empty();
		}

		@Override
		public ItemStack[] getHandItemsForAnimation() {
			return maidAnimItemCache;
		}

		@Override
		public ItemStack getBackpackShowItem() {
			return GolemBannerUtil.getBanner(mob);
		}

		@Override
		public boolean isMaidInSittingPose() {
			// 大型傀儡双肩鞍的中间位要求站姿：TLM 自己的渲染不读 shouldRiderSit()，
			// 只认这个接口，所以这里要单独报「没坐着」，否则女仆模型会一直摆坐姿。
			return mob.isPassenger() && !isCenterStanding(mob);
		}

		@Override
		public boolean isSwingingArms() {
			return mob.isAggressive();
		}

	}

	/** 非人形傀儡没有女仆模型，传 null 让服务端不改 modelId。 */
	private static String maidModelId(AbstractGolemEntity<?, ?> golem) {
		return golem instanceof HumanoidGolemEntity human ? human.getMaidModelId() : null;
	}

	private static final class MaidSoundButton extends ImageButton {

		private final AbstractGolemEntity<?, ?> golem;

		public MaidSoundButton(int x, int y, AbstractGolemEntity<?, ?> golem, OnPress onPress) {
			super(x, y, 9, 9, 144, 43, 10, MAID_BUTTON, onPress);
			this.golem = golem;
			setTooltip(Tooltip.create(Component.translatable(ModularGolems.MODID + ".tooltip.maid_sound_button")));
		}

		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			if (this.active && this.visible && this.clicked(mouseX, mouseY)) {
				if (button == 1) {
					this.playDownSound(Minecraft.getInstance().getSoundManager());
					ModularGolems.HANDLER.toServer(SetMaidModelToServer.of(golem.getId(), maidModelId(golem), ""));
					golem.setSoundPackId("");
					return true;
				}
			}
			return super.mouseClicked(mouseX, mouseY, button);
		}

	}

	private static final class MaidSkinButton extends ImageButton {

		private final HumanoidGolemEntity golem;

		public MaidSkinButton(int x, int y, HumanoidGolemEntity golem, OnPress onPress) {
			super(x, y, 9, 9, 72, 43, 10, MAID_BUTTON, onPress);
			this.golem = golem;
			setTooltip(Tooltip.create(Component.translatable(ModularGolems.MODID + ".tooltip.maid_skin_button")));
		}

		@Override
		public boolean mouseClicked(double mouseX, double mouseY, int button) {
			if (this.active && this.visible && this.clicked(mouseX, mouseY)) {
				if (button == 1) {
					this.playDownSound(Minecraft.getInstance().getSoundManager());
					ModularGolems.HANDLER.toServer(SetMaidModelToServer.of(golem.getId(), "", ""));
					golem.setMaidModelId("");
					golem.setSoundPackId("");
					return true;
				}
			}
			return super.mouseClicked(mouseX, mouseY, button);
		}

	}

}

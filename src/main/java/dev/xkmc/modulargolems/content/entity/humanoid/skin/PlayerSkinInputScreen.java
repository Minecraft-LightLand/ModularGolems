package dev.xkmc.modulargolems.content.entity.humanoid.skin;

import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.mob.MobSkinDispatch;
import dev.xkmc.modulargolems.content.menu.registry.OpenEquipmentMenuToServer;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class PlayerSkinInputScreen extends Screen {

	private static final Component TITLE = Component.translatable(ModularGolems.MODID + ".gui.player_skin");
	private static final Component CONFIRM = Component.translatable(ModularGolems.MODID + ".gui.player_skin.confirm");
	private static final Component CANCEL = Component.translatable(ModularGolems.MODID + ".gui.player_skin.cancel");

	/**
	 * 预设皮肤：外层是「行」，中层是「组」，组内按钮紧挨、组间留一点间隔。
	 * <p>
	 * 分成两行是因为一行放不下；村民系与灾厄村民各占一组，和已有三组（亡灵 / 骷髅 / 猪灵）区分开。
	 */
	private static final List<List<List<EntityType<?>>>> PRESET_ROWS = List.of(
			List.of(
					List.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED),
					List.of(EntityType.SKELETON, EntityType.WITHER_SKELETON, EntityType.STRAY, EntityType.BOGGED),
					List.of(EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.ZOMBIFIED_PIGLIN)
			),
			List.of(
					List.of(EntityType.VILLAGER, EntityType.WANDERING_TRADER, EntityType.ZOMBIE_VILLAGER, EntityType.WITCH),
					List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.EVOKER, EntityType.ILLUSIONER)
			)
	);

	private final HumanoidGolemEntity golem;
	private final String prev;
	/**
	 * 由背包物品打开的装备界面里点进来时，那个界面对应的傀儡只是临时 dummy，
	 * 世界里没有实体，所以关闭时直接返回原界面而不是重新按实体打开。
	 */
	@Nullable
	private final Screen back;
	private EditBox input;

	public PlayerSkinInputScreen(HumanoidGolemEntity golem) {
		this(golem, null);
	}

	public PlayerSkinInputScreen(HumanoidGolemEntity golem, @Nullable Screen back) {
		super(TITLE);
		this.golem = golem;
		this.back = back;
		prev = golem.getPlayerSkin();
	}

	@Override
	protected void init() {
		int cx = width / 2;
		int cy = height / 2;

		input = new EditBox(font, cx - 120, cy - 20, 240, 20, Component.empty());
		input.setMaxLength(256);
		input.setValue(golem.getPlayerSkin());
		addRenderableWidget(input);
		setInitialFocus(input);

		addRenderableWidget(Button.builder(CONFIRM, e -> confirm())
				.bounds(cx - 120, cy + 10, 116, 20).build());
		addRenderableWidget(Button.builder(CANCEL, e -> cancel())
				.bounds(cx + 4, cy + 10, 116, 20).build());

		int presetY = cy + 56;
		int btnSize = 22;
		int gap = 4;
		int groupGap = 6;
		int rowGap = 6;

		for (int row = 0; row < PRESET_ROWS.size(); row++) {
			var groups = PRESET_ROWS.get(row);
			int tabCount = 0;
			for (var e : groups) tabCount += e.size();

			int totalWidth = (btnSize + gap) * tabCount + groups.size() * groupGap - groupGap - gap;
			int x = cx - totalWidth / 2;
			int y = presetY + row * (btnSize + rowGap);
			for (int g = 0; g < groups.size(); g++) {
				var group = groups.get(g);
				for (int i = 0; i < group.size(); i++) {
					var type = group.get(i);
					addRenderableWidget(new PresetButton(x, y, btnSize, btnSize, type, b -> {
						input.setValue(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
						apply();
					}));
					x += btnSize;
					if (i < group.size() - 1) x += gap;
					else if (g < groups.size() - 1) x += groupGap;
				}
			}
		}
	}

	private void cancel() {
		ModularGolems.HANDLER.toServer(SetPlayerSkinToServer.of(golem.getId(), prev));
		golem.setPlayerSkin(prev);
		onClose();
	}

	private void apply() {
		String value = input.getValue().trim().replace('\\', '/');
		ModularGolems.HANDLER.toServer(SetPlayerSkinToServer.of(golem.getId(), value));
		golem.setPlayerSkin(value);
	}

	private void confirm() {
		apply();
		onClose();
	}

	@Override
	public void onClose() {
		if (back != null) {
			Minecraft.getInstance().setScreen(back);
			return;
		}
		ModularGolems.HANDLER.toServer(new OpenEquipmentMenuToServer(golem.getUUID(), OpenEquipmentMenuToServer.Type.EQUIPMENT));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float ptick) {
		renderBackground(g, mx, my, ptick);
		super.render(g, mx, my, ptick);
		g.drawCenteredString(font, TITLE, width / 2, height / 2 - 40, 0xFFFFFF);
		g.drawCenteredString(font, Component.translatable(ModularGolems.MODID + ".gui.player_skin.hint"), width / 2, height / 2 + 40, 0x808080);
		renderPreview(g, mx, my);
	}


	private void renderPreview(GuiGraphics g, int mx, int my) {
		if (golem == null) return;
		int w = 40;
		int h = 40;

		int x = width / 2 - 120 - w / 2;
		int y = height / 2 + h / 2;
		double lx = x - mx;
		double ly = y - 40 - my;
		float scale = 24;
		float ax = (float) Math.atan(lx / 50.0);
		float ay = (float) Math.atan(ly / 50.0);
		scale = scale / golem.getScale();
		InventoryScreen.renderEntityInInventoryFollowsAngle(g,
				x - 30, y - 70, x + 30, y + 20,
				20, 1f / scale, ax, ay, golem);

	}

	public boolean keyPressed(int key, int p_97879_, int p_97880_) {
		if (key == 256) {
			onClose();
			return true;
		}
		if (key == GLFW.GLFW_KEY_ENTER) {
			apply();
			return true;
		}
		return this.input.keyPressed(key, p_97879_, p_97880_) || this.input.canConsumeInput() || super.keyPressed(key, p_97879_, p_97880_);
	}

	private static final class PresetButton extends Button {

		private final EntityType<?> preset;

		public PresetButton(int x, int y, int w, int h, EntityType<?> preset, OnPress onPress) {
			super(x, y, w, h, Component.empty(), onPress, DEFAULT_NARRATION);
			this.preset = preset;
			setTooltip(Tooltip.create(preset.getDescription()));
		}

		@Override
		public MutableComponent createNarrationMessage() {
			return Component.translatable("gui.narrate.button", preset.getDescription());
		}

		@Override
		public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
			super.renderWidget(g, mx, my, pt);
			var level = Minecraft.getInstance().level;
			if (level == null) return;
			var e = MobSkinDispatch.of(preset);
			if (e == null) return;
			g.pose().pushPose();
			g.pose().translate(getX() + (getWidth() - 16) / 2, getY() + (getHeight() - 16) / 2, 0);
			e.renderSkullIcon(level, g, pt);
			g.pose().popPose();
		}

	}

}

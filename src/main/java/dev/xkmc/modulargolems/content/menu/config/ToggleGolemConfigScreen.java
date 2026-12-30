package dev.xkmc.modulargolems.content.menu.config;

import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemKitingMode;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemScreenShakeMode;
import dev.xkmc.modulargolems.content.capability.GolemTargetingMode;
import dev.xkmc.modulargolems.content.entity.mode.GolemMode;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.content.menu.CardLink;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import dev.xkmc.modulargolems.content.menu.UiSound;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.content.menu.tabs.ITabScreen;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Tooltip;
import dev.xkmc.modulargolems.content.menu.table.SpriteButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class ToggleGolemConfigScreen extends BaseContainerScreen<ToggleGolemConfigMenu> implements ITabScreen {

	private record OptionValue<T>(T value) {
	}

	private CycleButton<OptionValue<GolemMode>> modeBtn;
	private CycleButton<OptionValue<Boolean>> posBtn;
	private CycleButton<Boolean> lockBtn;
	private CycleButton<OptionValue<GolemKitingMode>> kitingBtn;
	private CycleButton<OptionValue<GolemScreenShakeMode>> screenShakeBtn;
	private CycleButton<OptionValue<GolemTargetingMode>> targetingBtn;
	/** 每页放几个配置项：步长 22、高 18，一页 4 个底边 128，物品栏 137 开始。 */
	private static final int PAGE_SIZE = 4;
	private int page, pageCount = 1;
	private Button pagePrev, pageNext;
	private boolean hoverReset, hoverCard;
	private static final int PAGE_OVERRIDE_MASK = GolemConfigEntry.OV_DEFAULT_MODE | GolemConfigEntry.OV_SUMMON_TO_POSITION
			| GolemConfigEntry.OV_KITING_MODE | GolemConfigEntry.OV_SCREEN_SHAKE_MODE
			| GolemConfigEntry.OV_TARGETING_MODE;

	public ToggleGolemConfigScreen(ToggleGolemConfigMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	protected void init() {
		super.init();
		new GolemTabManager<>(this, new ConfigGroup(menu.editor))
				.init(this::addRenderableWidget, GolemTabRegistry.CONFIG_TOGGLE);
		if (menu.editor instanceof GolemOwnConfigEditor own) {
			// 装备界面来的：顶部保留原来的装备/数值标签页（不居中）
			new GolemTabManager<>(this, new EquipmentGroup(own.golem(), own.sourceStack(), own.slot()), GolemTabType.ABOVE, -1, false)
					.init(this::addRenderableWidget, null);
		}
		int left = getGuiLeft();
		int top = getGuiTop();
		int width = getXSize();
		var ownCfg = menu.editor instanceof GolemOwnConfigEditor own ? own : null;
		boolean hasCard = ownCfg != null && ownCfg.hasCard();
		// tooltip 必须走 withTooltip：CycleButton 每次切换都会用 tooltipSupplier 覆盖 setTooltip 的结果，
		// 手动 setTooltip 在第一次点击后就会被清空
		modeBtn = addRenderableWidget(new CycleButton.Builder<OptionValue<GolemMode>>(
				o -> o.value() == null ? MGLangData.CONFIG_FOLLOW_CARD.get() : o.value().getName())
				.withValues(modeOptions())
				.withInitialValue(hasCard && !ownCfg.isOverridden(GolemConfigEntry.OV_DEFAULT_MODE)
						? new OptionValue<>(null) : new OptionValue<>(menu.editor.getDefaultMode()))
				.withTooltip(o -> Tooltip.create(o.value() == null
						? MGLangData.CONFIG_FOLLOW_CARD_TOOLTIP.get() : MGLangData.CONFIG_MODE_TOOLTIP.get()))
				.create(left + ConfigScreenLayout.MARGIN, top + ConfigScreenLayout.FIRST_ROW,
						width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
						MGLangData.CONFIG_MODE.get(), this::modeChange));

		posBtn = addRenderableWidget(new CycleButton.Builder<OptionValue<Boolean>>(
				o -> o.value() == null ? MGLangData.CONFIG_FOLLOW_CARD.get()
						: o.value() ? MGLangData.CONFIG_TO_POSITION.get() : MGLangData.CONFIG_TO_TARGET.get())
				.withValues(posOptions())
				.withInitialValue(hasCard && !ownCfg.isOverridden(GolemConfigEntry.OV_SUMMON_TO_POSITION)
						? new OptionValue<>(null) : new OptionValue<>(menu.editor.summonToPosition()))
				.withTooltip(o -> Tooltip.create(o.value() == null
						? MGLangData.CONFIG_FOLLOW_CARD_TOOLTIP.get()
						: o.value() ? MGLangData.CONFIG_TO_POSITION_TOOLTIP.get() : MGLangData.CONFIG_TO_TARGET_TOOLTIP.get()))
				.create(left + ConfigScreenLayout.MARGIN,
						top + ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP,
						width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
						MGLangData.CONFIG_POS.get(), this::positionChange));

		// 傀儡自身配置不提供「锁定交互」：锁上之后没有任何外部入口能再打开它来解锁
		if (!(menu.editor instanceof GolemOwnConfigEditor)) {
			lockBtn = addRenderableWidget(CycleButton.onOffBuilder(menu.editor.locked())
					.withTooltip(bool -> Tooltip.create(MGLangData.CONFIG_LOCK_TOOLTIP.get()))
					.create(left + ConfigScreenLayout.MARGIN, top + ConfigScreenLayout.FIRST_ROW,
							width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
							MGLangData.CONFIG_LOCK.get(), this::lockChange));
		}

		kitingBtn = addRenderableWidget(new CycleButton.Builder<OptionValue<GolemKitingMode>>(
				o -> o.value() == null ? MGLangData.CONFIG_FOLLOW_CARD.get() : o.value().getName())
				.withValues(kitingOptions())
				.withInitialValue(hasCard && !ownCfg.isOverridden(GolemConfigEntry.OV_KITING_MODE)
						? new OptionValue<>(null) : new OptionValue<>(menu.editor.getKitingMode()))
				.withTooltip(o -> Tooltip.create(o.value() == null
						? MGLangData.CONFIG_FOLLOW_CARD_TOOLTIP.get() : o.value().getTooltip()))
				.create(left + ConfigScreenLayout.MARGIN,
						top + ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP * 2,
						width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
						MGLangData.CONFIG_KITING_MODE.get(), this::kitingChange));

		screenShakeBtn = addRenderableWidget(new CycleButton.Builder<OptionValue<GolemScreenShakeMode>>(
				o -> o.value() == null ? MGLangData.CONFIG_FOLLOW_CARD.get() : o.value().getName())
				.withValues(screenShakeOptions())
				.withInitialValue(hasCard && !ownCfg.isOverridden(GolemConfigEntry.OV_SCREEN_SHAKE_MODE)
						? new OptionValue<>(null) : new OptionValue<>(menu.editor.getScreenShakeMode()))
				.withTooltip(o -> Tooltip.create(o.value() == null
						? MGLangData.CONFIG_FOLLOW_CARD_TOOLTIP.get() : MGLangData.CONFIG_SCREEN_SHAKE_TOOLTIP.get()))
				.create(left + ConfigScreenLayout.MARGIN,
						top + ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP * 3,
						width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
						MGLangData.CONFIG_SCREEN_SHAKE.get(), this::screenShakeChange));

		targetingBtn = addRenderableWidget(new CycleButton.Builder<OptionValue<GolemTargetingMode>>(
				o -> o.value() == null ? MGLangData.CONFIG_FOLLOW_CARD.get() : o.value().getName())
				.withValues(targetingOptions())
				.withInitialValue(hasCard && !ownCfg.isOverridden(GolemConfigEntry.OV_TARGETING_MODE)
						? new OptionValue<>(null) : new OptionValue<>(menu.editor.getTargetingMode()))
				.withTooltip(o -> Tooltip.create(o.value() == null
						? MGLangData.CONFIG_FOLLOW_CARD_TOOLTIP.get() : o.value().getTooltip()))
				.create(left + ConfigScreenLayout.MARGIN,
						top + ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP * 4,
						width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT,
						MGLangData.CONFIG_TARGETING_MODE.get(), this::targetingChange));

		// 超出 PAGE_SIZE 的配置项翻到下一页显示
		List<AbstractWidget> all = new ArrayList<>();
		all.add(modeBtn);
		all.add(posBtn);
		all.add(kitingBtn);
		all.add(targetingBtn);
		all.add(screenShakeBtn);
		if (lockBtn != null) all.add(lockBtn);
		pageCount = (all.size() + ConfigScreenLayout.PAGE_SIZE - 1) / ConfigScreenLayout.PAGE_SIZE;
		page = Mth.clamp(page, 0, pageCount - 1);
		for (int i = 0; i < all.size(); i++) {
			var btn = all.get(i);
			btn.setY(top + ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP * (i % ConfigScreenLayout.PAGE_SIZE));
			btn.visible = i / ConfigScreenLayout.PAGE_SIZE == page;
			btn.active = btn.visible;
		}
		// 翻页按钮常显，不能翻时置灰（SpriteButton 用 ban 贴图）
		int bx = left + ConfigScreenLayout.PAGE_BTN_X;
		int by = top + ConfigScreenLayout.CONFIG_PAGE_BTN_Y;
		pagePrev = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(-1))
				.pos(bx, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite.get(), "page_prev_on", "page_prev_down", "page_prev_ban")));
		pageNext = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(1))
				.pos(bx + ConfigScreenLayout.PAGE_BTN_STEP, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite.get(), "page_next_on", "page_next_down", "page_next_ban")));
		pagePrev.active = page > 0;
		pageNext.active = page < pageCount - 1;

	}

	private void turnPage(int delta) {
		page = Mth.clamp(page + delta, 0, pageCount - 1);
		rebuildWidgets();
	}

	private List<OptionValue<GolemMode>> modeOptions() {
		List<OptionValue<GolemMode>> ans = new ArrayList<>();
		if (menu.editor instanceof GolemOwnConfigEditor own && own.hasCard()) ans.add(new OptionValue<>(null));
		for (var m : GolemModes.LIST) ans.add(new OptionValue<>(m));
		return ans;
	}

	private List<OptionValue<Boolean>> posOptions() {
		List<OptionValue<Boolean>> ans = new ArrayList<>();
		if (menu.editor instanceof GolemOwnConfigEditor own && own.hasCard()) ans.add(new OptionValue<>(null));
		ans.add(new OptionValue<>(true));
		ans.add(new OptionValue<>(false));
		return ans;
	}

	private List<OptionValue<GolemKitingMode>> kitingOptions() {
		List<OptionValue<GolemKitingMode>> ans = new ArrayList<>();
		if (menu.editor instanceof GolemOwnConfigEditor own && own.hasCard()) ans.add(new OptionValue<>(null));
		for (var v : GolemKitingMode.values()) ans.add(new OptionValue<>(v));
		return ans;
	}

	private List<OptionValue<GolemScreenShakeMode>> screenShakeOptions() {
		List<OptionValue<GolemScreenShakeMode>> ans = new ArrayList<>();
		if (menu.editor instanceof GolemOwnConfigEditor own && own.hasCard()) ans.add(new OptionValue<>(null));
		for (var v : GolemScreenShakeMode.values()) ans.add(new OptionValue<>(v));
		return ans;
	}

	private List<OptionValue<GolemTargetingMode>> targetingOptions() {
		List<OptionValue<GolemTargetingMode>> ans = new ArrayList<>();
		if (menu.editor instanceof GolemOwnConfigEditor own && own.hasCard()) ans.add(new OptionValue<>(null));
		for (var v : GolemTargetingMode.values()) ans.add(new OptionValue<>(v));
		return ans;
	}

	/**
	 * 右键各按钮 = 切到上一个值，与 shift + 左键等价。
	 * CycleButton 的反向切换是私有的，这里直接写入上一个值并同步 editor。
	 */
	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		super.renderLabels(g, mx, my);
		if (!(menu.editor instanceof GolemOwnConfigEditor own)) return;
		// 左上：当前状态（是否绑定了配置卡，以及卡名）
		g.drawString(this.font, CardLink.stateHead(own, PAGE_OVERRIDE_MASK), titleLabelX, titleLabelY + ConfigScreenLayout.STATE_HEAD_Y, 4210752, false);
		var card = own.golem().getCardConfigEntry(null);
		hoverCard = CardLink.draw(this.font, g, card, titleLabelX,
				titleLabelY + ConfigScreenLayout.STATE_HEAD_Y + ConfigScreenLayout.STATE_LINE_GAP,
				mx, my, leftPos, topPos);
		// 右上：重置（同攻击目标界面的重置）—— 重置为默认
		var reset = MGLangData.UI_TARGET_RESET.get().copy().withStyle(ChatFormatting.UNDERLINE);
		int w = this.font.width(reset);
		int rx = imageWidth - titleLabelX - w;
		int ry = titleLabelY + ConfigScreenLayout.STATE_HEAD_Y;
		hoverReset = isHovering(rx, ry, w, 8, mx, my);
		if (hoverReset) reset = reset.withStyle(ChatFormatting.ITALIC);
		g.drawString(this.font, reset, rx, ry, 4210752, false);
	}

	@Override
	public void onClose() {
		if (CardLink.close(!(menu.editor instanceof GolemOwnConfigEditor))) return;
		super.onClose();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int btn) {
		if (menu.editor instanceof GolemOwnConfigEditor own
				&& CardLink.click(own.golem().getCardConfigEntry(null), own,
						OpenConfigMenuToServer.Type.TOGGLE, hoverCard, btn)) {
			return true;
		}
		if (hoverReset) {
			UiSound.click();
			if (menu.editor instanceof GolemOwnConfigEditor own) {
				// 只重置本页的配置项：回到「跟随配置卡 / 全局默认」
				own.resetBits(PAGE_OVERRIDE_MASK);
				rebuildWidgets();
			}
			return true;
		}
		if (btn == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			if (modeBtn != null && modeBtn.isMouseOver(mx, my)) {
				modeBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				prevMode();
				return true;
			}
			if (posBtn != null && posBtn.isMouseOver(mx, my)) {
				posBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				var opts = posOptions();
				var prev = opts.get(Mth.positiveModulo(opts.indexOf(posBtn.getValue()) - 1, opts.size()));
				posBtn.setValue(prev);
				if (prev.value() == null) setFollow(GolemConfigEntry.OV_SUMMON_TO_POSITION);
				else menu.editor.setSummonToPosition(prev.value());
				return true;
			}
			if (lockBtn != null && lockBtn.isMouseOver(mx, my)) {
				lockBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				boolean bool = !menu.editor.locked();
				menu.editor.setLocked(bool);
				lockBtn.setValue(bool);
				return true;
			}
			if (kitingBtn != null && kitingBtn.isMouseOver(mx, my)) {
				kitingBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				var opts = kitingOptions();
				var prev = opts.get(Mth.positiveModulo(opts.indexOf(kitingBtn.getValue()) - 1, opts.size()));
				kitingBtn.setValue(prev);
				if (prev.value() == null) setFollow(GolemConfigEntry.OV_KITING_MODE);
				else menu.editor.setKitingMode(prev.value());
				return true;
			}
			if (screenShakeBtn != null && screenShakeBtn.isMouseOver(mx, my)) {
				screenShakeBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				var opts = screenShakeOptions();
				var prev = opts.get(Mth.positiveModulo(opts.indexOf(screenShakeBtn.getValue()) - 1, opts.size()));
				screenShakeBtn.setValue(prev);
				if (prev.value() == null) setFollow(GolemConfigEntry.OV_SCREEN_SHAKE_MODE);
				else menu.editor.setScreenShakeMode(prev.value());
				return true;
			}
			if (targetingBtn != null && targetingBtn.isMouseOver(mx, my)) {
				targetingBtn.playDownSound(Minecraft.getInstance().getSoundManager());
				var opts = targetingOptions();
				var prev = opts.get(Mth.positiveModulo(opts.indexOf(targetingBtn.getValue()) - 1, opts.size()));
				targetingBtn.setValue(prev);
				if (prev.value() == null) setFollow(GolemConfigEntry.OV_TARGETING_MODE);
				else menu.editor.setTargetingMode(prev.value());
				return true;
			}
		}
		boolean ans = super.mouseClicked(mx, my, btn);
		// 点击后按钮会保持键盘焦点 → isHoveredOrFocused() 一直为真 → 鼠标移开高亮也不消失。
		if (getFocused() instanceof net.minecraft.client.gui.components.AbstractButton) setFocused(null);
		return ans;
	}

	private void prevMode() {
		var opts = modeOptions();
		var prev = opts.get(Mth.positiveModulo(opts.indexOf(modeBtn.getValue()) - 1, opts.size()));
		modeBtn.setValue(prev);
		if (prev.value() == null) setFollow(GolemConfigEntry.OV_DEFAULT_MODE);
		else menu.editor.setDefaultMode(prev.value());
	}

	private void setFollow(int bit) {
		if (menu.editor instanceof GolemOwnConfigEditor own) own.setFollow(bit);
	}

	@Override
	protected void renderBg(GuiGraphics g, float pTick, int mx, int my) {
		var sr = menu.sprite.get().getRenderer(this);
		sr.start(g);
		if (!menu.hideSlots) {   // 装备界面的傀儡自身配置页不显示那九个手部槽位
			int count = menu.container.getContainerSize();
			// hand 是单格组件坐标，多格时要自己按格宽/格高偏移
			var c = menu.sprite.get().getComp("hand");
			for (int i = 0; i < count; i++) {
				int dx = (i % c.rx) * c.w, dy = (i / c.rx) * c.h;
				// 槽位底图也在代码里画（模板里 hand 的 sprite 改成 empty，不再预画）。
				// 底图比格子大 1 像素，左上各偏 -1 才对齐（同 GolemDisinegrateScreen 的 slot 画法）
				sr.draw(g, "hand", "slot", dx - 1, dy - 1);
				if (!menu.container.getItem(i).isEmpty()) continue;
				sr.draw(g, "hand", "altas_golem", dx, dy);
			}
		}
	}

	/**
	 * 悬停在空的傀儡槽位上时提示“将傀儡放进这里设置配置卡”。
	 * 只在空槽时提示：槽里有物品时走原版的物品 tooltip。
	 */
	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		if (hoveredSlot != null && hoveredSlot.container == menu.container && hoveredSlot.getItem().isEmpty()) {
			g.renderTooltip(this.font, MGLangData.CONFIG_SET.get(), mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

	private void modeChange(CycleButton<OptionValue<GolemMode>> button, OptionValue<GolemMode> choice) {
		if (choice.value() == null) setFollow(GolemConfigEntry.OV_DEFAULT_MODE);
		else menu.editor.setDefaultMode(choice.value());
	}

	private void positionChange(CycleButton<OptionValue<Boolean>> button, OptionValue<Boolean> choice) {
		if (choice.value() == null) setFollow(GolemConfigEntry.OV_SUMMON_TO_POSITION);
		else menu.editor.setSummonToPosition(choice.value());
	}

	private void lockChange(CycleButton<Boolean> btn, Boolean lock) {
		menu.editor.setLocked(lock);
	}

	private void kitingChange(CycleButton<OptionValue<GolemKitingMode>> btn, OptionValue<GolemKitingMode> choice) {
		if (choice.value() == null) setFollow(GolemConfigEntry.OV_KITING_MODE);
		else menu.editor.setKitingMode(choice.value());
	}

	private void screenShakeChange(CycleButton<OptionValue<GolemScreenShakeMode>> btn, OptionValue<GolemScreenShakeMode> choice) {
		if (choice.value() == null) setFollow(GolemConfigEntry.OV_SCREEN_SHAKE_MODE);
		else menu.editor.setScreenShakeMode(choice.value());
	}

	private void targetingChange(CycleButton<OptionValue<GolemTargetingMode>> btn, OptionValue<GolemTargetingMode> choice) {
		if (choice.value() == null) setFollow(GolemConfigEntry.OV_TARGETING_MODE);
		else menu.editor.setTargetingMode(choice.value());
	}

	@Override
	public int screenWidth() {
		return width;
	}

	@Override
	public int screenHeight() {
		return height;
	}

}

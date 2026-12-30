package dev.xkmc.modulargolems.content.menu;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.OpenGolemConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.OpenItemGolemConfigMenuToServer;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * 「当前状态」里配置卡名的下划线链接：点击打开对应颜色配置卡的同类标签页，
 * 之后关闭该配置卡界面时返回先前傀儡自身配置的标签页（仅走 onClose，标签页切换不触发）。
 */
public final class CardLink {

	private record ReturnTarget(OpenConfigMenuToServer.Type type, int entity, @Nullable PlayerSlot<?> slot) {
	}

	@Nullable
	private static ReturnTarget returnTarget;

	private CardLink() {
	}

	/** 「当前状态：已更改/未更改」标题行：该页配置是否已改为傀儡自身配置。 */
	public static Component stateHead(GolemOwnConfigEditor own, int pageMask) {
		var state = own.anyOverridden(pageMask) ? MGLangData.CONFIG_STATE_CHANGED.get() : MGLangData.CONFIG_STATE_UNCHANGED.get();
		return MGLangData.CONFIG_STATE_HEAD.get(state);
	}

	/**
	 * 在 {@code renderLabels} 中绘制状态第二行（x/y 相对界面左上角，mx/my 用 renderLabels 原样参数），
	 * 返回鼠标是否悬停在链接上，供界面存为 hoverCard 并在 {@code mouseClicked} 传给 {@link #click}。
	 */
	public static boolean draw(Font font, GuiGraphics g, @Nullable GolemConfigEntry card,
							   int x, int y, double mx, double my, int leftPos, int topPos) {
		if (card == null) {
			g.drawString(font, MGLangData.CONFIG_STATE_NO_CARD.get(), x, y, 4210752, false);
			return false;
		}
		var plain = MGLangData.CONFIG_STATE_HAS_CARD.get(card.getDisplayName());
		int w = font.width(plain);
		// 可点击范围只算配置卡名称本身，不含「已绑定」前缀
		int nameX = x + w - font.width(card.getDisplayName());
		boolean hover = mx - leftPos >= nameX - 1 && mx - leftPos < x + w + 1
				&& my - topPos >= y - 1 && my - topPos < y + 9;
		var name = card.getDisplayName().copy().withStyle(ChatFormatting.UNDERLINE);
		if (hover) name = name.withStyle(ChatFormatting.ITALIC);
		g.drawString(font, MGLangData.CONFIG_STATE_HAS_CARD.get(name), x, y, 4210752, false);
		return hover;
	}

	public static boolean click(@Nullable GolemConfigEntry card, GolemOwnConfigEditor own,
								OpenConfigMenuToServer.Type type, boolean hover, int button) {
		if (!hover || button != 0 || card == null) return false;
		returnTarget = new ReturnTarget(type, own.golem().getId(), own.slot());
		UiSound.click();
		ModularGolems.HANDLER.toServer(new OpenConfigMenuToServer(card.getID(), card.getColor(), type));
		return true;
	}

	/** 配置卡界面 onClose 时调用：返回 true 表示已改走返回傀儡配置页，不再执行默认关闭。 */
	public static boolean close(boolean cardMenu) {
		ReturnTarget rt = returnTarget;
		if (rt == null) return false;
		returnTarget = null;
		if (!cardMenu) return false;
		if (rt.slot() != null) {
			ModularGolems.HANDLER.toServer(new OpenItemGolemConfigMenuToServer(rt.slot(), rt.type()));
		} else {
			ModularGolems.HANDLER.toServer(new OpenGolemConfigMenuToServer(rt.entity(), rt.type()));
		}
		return true;
	}

}

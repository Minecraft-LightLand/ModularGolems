package dev.xkmc.modulargolems.content.client.overlay;

import dev.xkmc.l2itemselector.select.item.ItemSelectionOverlay;
import dev.xkmc.l2itemselector.wheel.WheelHandler;
import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2library.base.overlay.OverlayUtil;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.l2library.util.raytrace.IGlowingTarget;
import dev.xkmc.l2library.util.raytrace.RayTraceUtil;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.GolemOverlayControl;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.wand.GolemInteractItem;
import dev.xkmc.modulargolems.content.item.upgrade.IUpgradeItem;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeSort;
import dev.xkmc.modulargolems.events.event.GolemInfoEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayList;
import java.util.List;

public class GolemStatusOverlay implements IGuiOverlay {

	@Override
	public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
		if (Minecraft.getInstance().screen != null) return;
		if (WheelHandler.wheel != null) return;
		boolean offset = ItemSelectionOverlay.INSTANCE.isRendering();
		LocalPlayer player = Proxy.getClientPlayer();
		if (player == null) return;
		if (!(player.getMainHandItem().getItem() instanceof GolemInteractItem wand)) return;
		Entity target;
		if (wand instanceof IGlowingTarget) {
			target = RayTraceUtil.serverGetTarget(player);
		} else {
			var hit = Minecraft.getInstance().hitResult;
			if (!(hit instanceof EntityHitResult entityHit)) return;
			target = entityHit.getEntity();
		}
		if (!(target instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (golem.isHostile()) return;
		List<Component> text = new ArrayList<>();
		text.add(golem.getName());
		var max = golem.getMaxHealth();
		float health = Math.min(max, golem.getGuardedDataImpl());
		MutableComponent hc = hsbText(health, max);
		var baseline = golem.getDynamicBaseline();
		if (baseline > 0) hc = hc.append("|").append(hsbText(baseline, max));
		text.add(MGLangData.HEALTH.get(hc, Math.round(max)).withStyle(ChatFormatting.AQUA));
		MinecraftForge.EVENT_BUS.post(new GolemInfoEvent(golem, text));
		ClientSkillCD.request(golem);
		var cds = ClientSkillCD.get(golem.getId());
		if (!cds.isEmpty()) {
			text.add(MGLangData.SKILL_CD.get());
			for (var cd : cds) {
				var name = cd.translate() ? Component.translatable(cd.name()) : Component.literal(cd.name());
				// 状态只有三种，且都只是「名称: 状态」——统一在这里拼，不再走带格式的语言键。
				// 整行统一加 GRAY：拼接时父组件的样式不会自动套到子组件上，
				// 不显式指定的话整行会退回默认白色。
				Component state = cd.casting() ? MGLangData.SKILL_CD_CASTING.get()
						: cd.preparing() ? MGLangData.SKILL_CD_PREPARING.get()
						: Component.literal((cd.cd() + 19) / 20 + MGLangData.SKILL_CD_SECOND.get().getString());
				text.add(Component.literal("- ").append(name).append(": ").append(state)
						.withStyle(ChatFormatting.GRAY));
			}
		}
		text.add(golem.getMode().getDesc(golem));
		// 配置卡一行：只看配置卡（傀儡自身配置不影响这一行的显示）
		var config = golem.getCardConfigEntry(MGLangData.LOADING.get());
		if (config != null) {
			config.clientTick(player.level(), false);
			text.add(config.getDisplayName());
			if (config.locked) {
				text.add(MGLangData.CONFIG_LOCK.get().withStyle(ChatFormatting.RED));
			}
		}
		var own = golem.getOwnConfig();
		if (own != null && own.ownOverrideMask != 0) {
			text.add(MGLangData.CONFIG_INDEPENDENT.get().withStyle(ChatFormatting.GRAY));
		}
		if (golem.getModifiers().size() > 8) {
			text.add(MGLangData.UPGRADE_COUNT.get(golem.getModifiers().size(), golem.getUpgrades().size()));
		} else {
			var ups = new ArrayList<IUpgradeItem>();
			for (var e : golem.getUpgrades()) {
				if (e instanceof IUpgradeItem u) ups.add(u);
			}
			ups.sort(UpgradeSort.upgradeComparator());
			var entries = new ArrayList<>(golem.getModifiers().entrySet());
			entries.sort(UpgradeSort.entryComparator(ups));
			entries.forEach(e -> text.add(e.getKey().getTooltip(e.getValue())));
		}
		int textPos = offset ? Math.round(screenWidth * 3 / 4f) : Math.round(screenWidth / 8f);
		new OverlayUtil(g, textPos, -1, -1)
				.renderLongText(gui.getFont(), text);
		OverlayUtil util = new OverlayUtil(g, (int) (screenWidth * 0.6), -1, -1);
		util.bg = 0xffc6c6c6;
		List<ClientTooltipComponent> list = List.of(new GolemEquipmentTooltip(golem));
		util.renderTooltipInternal(gui.getFont(), list);
	}

	private static MutableComponent hsbText(float v, float max) {
		float perc = Mth.clamp(v / max, 0f, 1f);
		int col = Mth.hsvToRgb(perc / 3F, 1F, 1F);
		return Component.literal("" + Math.round(v)).setStyle(Style.EMPTY.withColor(col));
	}

	public record GolemEquipmentTooltip(AbstractGolemEntity<?, ?> golem) implements ClientTooltipComponent {

		public static final SpriteManager SPRITE = new SpriteManager(ModularGolems.MODID, "equipments");

		public GolemOverlayControl<?> getCtrl() {
			return GolemType.getGolemType(golem.getType()).overlayControl(Wrappers.cast(golem)).get().get();
		}

		@Override
		public int getHeight() {
			return getCtrl().getHeight();
		}

		@Override
		public int getWidth(Font pFont) {
			return getCtrl().getWidth(pFont);
		}

		@Override
		public void renderImage(Font font, int mx, int my, GuiGraphics g) {
			getCtrl().renderImage(this, font, mx, my, g);
		}

		public void renderSlot(GuiGraphics g, int x, int y, ItemStack stack, String bgName) {
			if (bgName.startsWith("altas_")) {
				blitSlotBg(g, x, y, "slot");
				if (stack.isEmpty())
					blitSlotBg(g, x + 1, y + 1, bgName);
			} else {
				if (stack.isEmpty()) blitSlotBg(g, x, y, bgName);
				else blitSlotBg(g, x, y, "slot");
			}
			if (stack.isEmpty()) {
				return;
			}
			g.renderItem(stack, x + 1, y + 1, 0);
			g.renderItemDecorations(Minecraft.getInstance().font, stack, x + 1, y + 1);
		}

		public void blitSlotBg(GuiGraphics g, int x, int y, String bgName) {
			var tex = SPRITE.get().getTexture();
			var side = SPRITE.get().getSide(bgName);
			g.blit(tex, x, y, side.x, side.y, side.w, side.h);
		}

	}

}

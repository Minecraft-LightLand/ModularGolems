package dev.xkmc.modulargolems.content.menu.attribute;

import dev.xkmc.l2tabs.tabs.contents.BaseAttributeScreen;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import dev.xkmc.l2tabs.init.data.L2TabsLangData;
import dev.xkmc.l2tabs.tabs.contents.AttributeEntry;
import dev.xkmc.l2tabs.tabs.contents.BaseTextScreen;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import dev.xkmc.modulargolems.editor.base.EditorSaveState;
import dev.xkmc.modulargolems.editor.base.EditorText;
import dev.xkmc.modulargolems.editor.material.MaterialHomeScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.util.Lazy;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

public class AttributeScreen extends BaseAttributeScreen {

	private final AbstractGolemEntity<?, ?> golem;
	@Nullable
	private final ItemStack source;
	@Nullable
	private final PlayerSlot<?> sourceSlot;

	public AttributeScreen(AbstractGolemEntity<?, ?> golem, Component title) {
		this(golem, title, 0, null, null);
	}

	public AttributeScreen(AbstractGolemEntity<?, ?> golem, Component title, int page) {
		this(golem, title, page, null, null);
	}

	public AttributeScreen(AbstractGolemEntity<?, ?> golem, Component title, int page, @Nullable ItemStack source, @Nullable PlayerSlot<?> sourceSlot) {
		super(title, page);
		this.golem = golem;
		this.source = source;
		this.sourceSlot = sourceSlot;
	}

	public void init() {
		super.init();
		new TabManager<>(this, new EquipmentGroup(golem, source, sourceSlot))
				.init(this::addRenderableWidget, GolemTabRegistry.ATTRIBUTE.get());
		if (EditorSaveState.canEdit()) {
			addRenderableWidget(Button.builder(EditorText.OPEN.get(), b ->
							Minecraft.getInstance().setScreen(new MaterialHomeScreen(this)))
					.bounds(width - 112, height - 30, 102, 20).build());
		}
	}

	@Override
	public LivingEntity getEntity() {
		return golem;
	}

	protected void click(int nextPage) {
		Minecraft.getInstance().setScreen(new AttributeScreen(golem, this.getTitle(), nextPage, source, sourceSlot));
	}

}

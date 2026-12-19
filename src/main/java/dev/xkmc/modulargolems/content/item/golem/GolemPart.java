package dev.xkmc.modulargolems.content.item.golem;

import com.tterrag.registrate.util.CreativeModeTabModifier;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.config.GolemPartConfig;
import dev.xkmc.modulargolems.content.core.GolemStatType;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.*;
import java.util.function.Supplier;

public class GolemPart<T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> extends Item implements IGolemPartItem {

	public static final List<GolemPart<?, ?>> LIST = new ArrayList<>();

	/** 部件数据组件里记录材质的键。1.21 用 DataComponent，这里保留常量名供外部引用。 */
	public static final String NBT_KEY = "golem_material";

	public static Optional<ResourceLocation> getMaterial(ItemStack stack) {
		return Optional.ofNullable(GolemItems.DC_PART_MAT.get(stack));
	}

	public static ItemStack setMaterial(ItemStack stack, ResourceLocation material) {
		return GolemItems.DC_PART_MAT.set(stack, material);
	}

	private final Supplier<? extends GolemType<T, P>> type;
	private final P part;
	public final int count;

	public GolemPart(Properties props, Supplier<? extends GolemType<T, P>> type, P part, int count) {
		super(props.stacksTo(16));
		this.type = type;
		this.part = part;
		this.count = count;
		LIST.add(this);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext level, List<Component> list, TooltipFlag flag) {
		getMaterial(stack).ifPresent(e -> {
			GolemMaterial mat = parseMaterial(e);
			list.add(mat.getDesc());
			int n = mat.modifiers().size();
			mat.modifiers().forEach((m, v) -> {
				list.add(m.getTooltip(v));
				if (n == 1 || Screen.hasShiftDown())
					list.addAll(m.getDetail(v));
			});
			mat.stats().forEach((k, v) -> list.add(k.getAdderTooltip(v)));
		});
	}

	public GolemMaterial parseMaterial(ResourceLocation mat) {
		var magnifier = GolemPartConfig.get().getMagnifier(getEntityType());
		var filter = GolemPartConfig.get().getFilter(this);
		HashMap<GolemStatType, Double> stats = new HashMap<>();
		var matStat = GolemMaterialConfig.get().stats.get(mat);
		if (matStat != null) matStat.forEach((k, v) -> {
			double val = v * filter.getOrDefault(k.type, 1d) * magnifier.getOrDefault(k, 1d);
			if (val != 0)
				stats.compute(k, (e, o) -> (o == null ? 0 : o) + val);
		});
		HashMap<GolemModifier, Integer> modifiers = new HashMap<>();
		var matMod = GolemMaterialConfig.get().modifiers.get(mat);
		if (matMod != null) matMod.forEach((k, v) -> {
			if (k.canExistOn(this)) {
				modifiers.compute(k, (e, o) -> (o == null ? 0 : o) + v);
			}
		});
		return new GolemMaterial(new LinkedHashMap<>(new TreeMap<>(stats)), modifiers, mat, this);
	}

	@Override
	public Component getName(ItemStack stack) {
		if (stack.has(DataComponents.CUSTOM_NAME)) return super.getName(stack);
		var mat = getMaterial(stack);
		if (mat.isEmpty()) return super.getName(stack);
		var golemType = type.get();
		if (golemType == null) return super.getName(stack);
		var named = golemType.describeByMaterial(parseMaterial(mat.get()));
		if (named == null) return super.getName(stack);
		return named.append(" - ").append(part.getName());
	}

	@Override
	public GolemPart<?, ?> asPart() {
		return this;
	}

	public GolemType<T, P> getEntityType() {
		return type.get();
	}

	public P getPart() {
		return part;
	}

	public void fillItemCategory(CreativeModeTabModifier tab) {
		tab.accept(new ItemStack(this));
		for (ResourceLocation rl : GolemMaterialConfig.get().getAllMaterials()) {
			ItemStack stack = new ItemStack(this);
			tab.accept(setMaterial(stack, rl));
		}

	}

	@Override
	public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
		if (getMaterial(stack).isPresent() &&
				(source.is(DamageTypeTags.IS_FIRE) ||
						source.is(DamageTypeTags.IS_EXPLOSION) ||
						source.is(DamageTypeTags.IS_LIGHTNING)))
			return false;
		return super.canBeHurtBy(stack, source);
	}

}

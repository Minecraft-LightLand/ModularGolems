package dev.xkmc.modulargolems.events;

import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.network.DropPartDataToClient;
import dev.xkmc.modulargolems.events.event.GolemEquipItemEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.loot.DropPartModifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.TridentItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import org.jetbrains.annotations.Nullable;
import net.neoforged.bus.api.EventPriority;
import dev.xkmc.modulargolems.events.event.GolemThrowableEvent;
import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GolemEventListeners {

	@SubscribeEvent
	public static void onEquip(GolemEquipItemEvent event) {
		var golem = event.getEntity();
		var stack = event.getStack();
		if (golem instanceof HumanoidGolemEntity) {
			if (stack.getItem() instanceof ArrowItem) {
				event.setSlot(stack.getCount(), EquipmentSlot.OFFHAND);
			}
			if (stack.getItem() instanceof BowItem) {
				event.setSlot(1, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
			}
			if (stack.getItem() instanceof BannerItem) {
				event.setSlot(1, EquipmentSlot.HEAD);
			}

			var slot = golem.getEquipmentSlotForItem(stack);
			if (stack.canEquip(slot, golem)) {
				if (slot == EquipmentSlot.MAINHAND) {
					event.setSlot(1, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
				} else event.setSlot(1, slot);
			}
		}

		if (golem instanceof MetalGolemEntity) {
			if (stack.getItem() instanceof IGolemEquipmentItem item && item.isFor(golem.getType())) {
				event.setSlot(1, item.getSlot());
			} else if (stack.is(MGTagGen.LARGE_GOLEM_WEAPONS)) {
				// 大型傀儡武器可放主手或左手（OFFHAND），以支持双持
				event.setSlot(1, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
			} else if (stack.getItem() instanceof BannerItem) {
				event.setSlot(1, EquipmentSlot.HEAD, EquipmentSlot.FEET);
			} else if (stack.getItem() instanceof ArrowItem) {
				event.setSlot(stack.getCount(), EquipmentSlot.OFFHAND);
			}
		}
		if (golem instanceof DogGolemEntity) {
			if (stack.getItem() instanceof BannerItem) {
				event.setSlot(1, EquipmentSlot.HEAD);
			}
			if (stack.is(MGTagGen.C_WOLF_ARMORS))
				event.setSlot(1, EquipmentSlot.BODY);
		}
	}

	@SubscribeEvent
	public static void isThrowable(GolemThrowableEvent event) {
		// 判断当前装备的物品是否属于投掷物品(仅含三叉戟)如果是，则将该物品设置为可投掷，并创建一个ThrownTrident对象
		if (event.getStack().getItem() instanceof TridentItem) {
			event.setThrowable(level -> {
				// 创建投掷物模拟投掷行为
				var ans = new ThrownTrident(level, event.getEntity(), event.getStack());
				// 该投掷物不可拾取
				ans.pickup = AbstractArrow.Pickup.DISALLOWED;
				return ans;
			});
		}
	}

	/**
	 * 数据包同步时把服务端解析出的斩铁巨斧掉落定义发给客户端，供 JEI 展示。
	 * <p>
	 * 1.21 的 {@code NeoForgeEventHandler#getLootModifierManager()} 是包私有 static 方法，
	 * 与 1.20 的 {@code ForgeInternalHandler#getLootModifierManager()} 一样通过
	 * {@link dev.xkmc.modulargolems.mixin.NeoForgeEventHandlerAccessor} 的 {@code @Invoker} 取。
	 */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event) {
		List<DropPartModifier> list = new ArrayList<>();
		for (var e : dev.xkmc.modulargolems.mixin.NeoForgeEventHandlerAccessor.callGetLootModifierManager().getAllLootMods()) {
			if (e instanceof DropPartModifier mod) list.add(mod);
		}
		DropPartDataToClient packet = DropPartDataToClient.of(list);
		if (event.getPlayer() == null) {
			ModularGolems.HANDLER.toAllClient(packet);
		} else {
			ModularGolems.HANDLER.toClientPlayer(packet, event.getPlayer());
		}
	}
	
}

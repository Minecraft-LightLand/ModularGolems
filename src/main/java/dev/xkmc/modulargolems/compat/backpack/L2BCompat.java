package dev.xkmc.modulargolems.compat.backpack;

import dev.xkmc.l2backpack.content.remote.dimensional.DimensionalItem;
import dev.xkmc.l2backpack.init.registrate.LBItems;
import dev.xkmc.modulargolems.compat.curio.CurioCompatRegistry;
import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class L2BCompat {

	private static boolean hasEnder(Player player) {
		List<ItemStack> list = new ArrayList<>();
		list.add(player.getMainHandItem());
		list.add(player.getOffhandItem());
		list.add(player.getItemBySlot(EquipmentSlot.CHEST));
		for (var e : list) {
			if (e.is(LBItems.ENDER_BACKPACK.get())) {
				return true;
			}
		}
		if (ModList.get().isLoaded(CuriosApi.MODID)) {
			return CurioCompatRegistry.hasItem(player, LBItems.ENDER_BACKPACK.get());
		}
		return false;
	}

	private static List<ItemStack> getAllContainers(Player player, boolean hasEnder) {
		List<ItemStack> list = new ArrayList<>();
		list.add(player.getOffhandItem());
		list.add(player.getItemBySlot(EquipmentSlot.CHEST));
		if (ModList.get().isLoaded(CuriosApi.MODID)) {
			list.addAll(CurioCompatRegistry.getItems(player, e -> e.getItem() instanceof DimensionalItem));
		}
		for (int i = 0; i < 36; i++) {
			list.add(player.getInventory().getItem(i));
		}
		if (hasEnder) {
			for (int i = 0; i < 27; i++) {
				list.add(player.getEnderChestInventory().getItem(i));
			}
		}
		list.removeIf(e -> !(e.getItem() instanceof DimensionalItem));
		return list;
	}

	/**
	 * 只取出仍然存在的绑定成员：玩家背包 / 末影箱 / 空间背包里的实际物品。
	 * 已经丢到地上的不会出现在这里，因此不会被重复放出。
	 */
	@Nullable
	public static ItemStack takeBondPartner(ServerPlayer player, java.util.UUID id, java.util.UUID itemId, ItemStack main) {
		if (id == null || itemId == null) return null;
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack found = takeBond(inv.getItem(i), id, itemId, main);
			if (found != null) {
				inv.setItem(i, ItemStack.EMPTY);
				return found;
			}
		}
		if (hasEnder(player)) {
			var ender = player.getEnderChestInventory();
			for (int i = 0; i < ender.getContainerSize(); i++) {
				ItemStack found = takeBond(ender.getItem(i), id, itemId, main);
				if (found != null) {
					ender.setItem(i, ItemStack.EMPTY);
					return found;
				}
			}
		}
		for (ItemStack stack : getAllContainers(player, hasEnder(player))) {
			if (!(stack.getItem() instanceof DimensionalItem chest)) continue;
			var opt = chest.getContainer(stack, player.serverLevel());
			if (opt.isEmpty()) continue;
			var cont = opt.get().get();
			for (int i = 0; i < cont.getContainerSize(); i++) {
				ItemStack found = takeBond(cont.getItem(i), id, itemId, main);
				if (found != null) {
					cont.setItem(i, ItemStack.EMPTY);
					return found;
				}
			}
		}
		return null;
	}

	@Nullable
	private static ItemStack takeBond(ItemStack stack, java.util.UUID id, java.util.UUID itemId, ItemStack main) {
		if (stack == main || stack.isEmpty()) return null;
		if (!id.equals(GolemHolder.getBondId(stack))) return null;
		if (!itemId.equals(GolemHolder.getBondItemId(stack))) return null;
		return stack.copy();
	}

	public static boolean addGolemToPlayer(ServerPlayer player, ItemStack golem, AbstractGolemEntity<?, ?> entity) {
		//TODO has upgrade
		var hasEnder = hasEnder(player);
		var config = GolemHolder.getGolemConfig(golem);
		if (config.isPresent()) {
			var list = getAllContainers(player, hasEnder);
			for (var stack : list) {
				if (!(stack.getItem() instanceof DimensionalItem chest)) continue;
				if (chest.color.getId() != config.get().color()) continue;
				var owner = LBItems.DC_OWNER_ID.get(stack);
				if (owner == null || !owner.equals(config.get().id())) continue;
				var opt = chest.getContainer(stack, player.serverLevel());
				if (opt.isEmpty()) continue;
				var cont = opt.get().get();
				if (cont.addItem(golem).isEmpty()) {
					entity.setRetrivedTo(GolemTracker.RetrieveTarget.DIMENSIONAL);
					return true;
				}
			}
		}
		if (hasEnder) {
			if (player.getEnderChestInventory().addItem(golem).isEmpty()) {
				entity.setRetrivedTo(GolemTracker.RetrieveTarget.ENDER);
				return true;
			}
		}
		return false;
	}

	public static boolean summonGolemFromPlayer(ServerPlayer player, Predicate<ItemStack> use) {
		var hasEnder = hasEnder(player);
		var list = getAllContainers(player, hasEnder);
		for (var stack : list) {
			if (!(stack.getItem() instanceof DimensionalItem chest)) continue;
			var opt = chest.getContainer(stack, player.serverLevel());
			if (opt.isEmpty()) continue;
			var cont = opt.get().get();
			for (int i = 0; i < cont.getContainerSize(); i++) {
				var item = cont.getItem(i);
				var config = GolemHolder.getGolemConfig(item);
				if (config.isPresent() && config.get().color() == chest.color.getId()) {
					//TODO has upgrade
					if (use.test(item)) {
						return true;
					}
				}
			}
		}
		if (hasEnder) {
			for (int i = 0; i < 27; i++) {
				var stack = player.getEnderChestInventory().getItem(i);
				//TODO has upgrade
				if (use.test(stack)) {
					return true;
				}
			}
		}
		return false;
	}

	public static void tickPlayer(ServerPlayer player) {
		var hasEnder = hasEnder(player);
		var list = getAllContainers(player, hasEnder);
		for (var stack : list) {
			if (!(stack.getItem() instanceof DimensionalItem chest)) continue;
			var opt = chest.getContainer(stack, player.serverLevel());
			if (opt.isEmpty()) continue;
			var cont = opt.get().get();
			for (int i = 0; i < cont.getContainerSize(); i++) {
				var item = cont.getItem(i);
				if (item.getItem() instanceof GolemHolder<?, ?> holder) {
					holder.inventoryTick(item, player.serverLevel(), player, 0, false);
				}
			}
		}
		if (hasEnder) {
			for (int i = 0; i < 27; i++) {
				var stack = player.getEnderChestInventory().getItem(i);
				if (stack.getItem() instanceof GolemHolder<?, ?> holder) {
					holder.inventoryTick(stack, player.serverLevel(), player, 0, false);
				}
			}
		}
	}

	@SubscribeEvent
	public static void onPlayerTick(EntityTickEvent.Pre event) {
		if (event.getEntity() instanceof ServerPlayer sp && sp.isAlive() && sp.tickCount % 20 == 0) {
			tickPlayer(sp);
		}
	}

}

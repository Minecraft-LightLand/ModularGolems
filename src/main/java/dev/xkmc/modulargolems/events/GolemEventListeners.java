package dev.xkmc.modulargolems.events;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.compat.maid.MaidSoundManager;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.network.DropPartDataToClient;
import dev.xkmc.modulargolems.events.event.GolemEquipItemEvent;
import dev.xkmc.modulargolems.events.event.GolemThrowableEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.loot.DropPartModifier;
import dev.xkmc.modulargolems.mixin.ForgeInternalHandlerAccessor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem;


@Mod.EventBusSubscriber(modid = ModularGolems.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GolemEventListeners {

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onEquip(GolemEquipItemEvent event) {
		var golem = event.getEntity();
		var stack = event.getStack();
		// 人形
		if (golem instanceof HumanoidGolemEntity) {
			// 对箭,装到副手
			if (stack.getItem() instanceof ArrowItem) {
				event.setSlot(stack.getCount(), EquipmentSlot.OFFHAND);
			}
			// 对弓,装到主手,副手
			if (stack.getItem() instanceof BowItem) {
				event.setSlot(1, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
			}

			var slot = getEquipmentSlotForItem(stack);
			if (stack.canEquip(slot, golem)) {
				if (slot == EquipmentSlot.MAINHAND) {
					event.setSlot(1, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
				} else event.setSlot(1, slot);
			}
		}

		// 大傀儡
		if (golem instanceof MetalGolemEntity) {
			if (stack.getItem() instanceof IGolemEquipmentItem item && item.isFor(golem.getType())) {
				event.setSlot(1, item.getSlot());
			} else if (stack.is(MGTagGen.LARGE_GOLEM_WEAPONS)) {
				event.setSlot(1, EquipmentSlot.MAINHAND);
			} else if (stack.getItem() instanceof ArrowItem) {
				event.setSlot(stack.getCount(), EquipmentSlot.OFFHAND);
			}
		}

		// 狗傀儡
		if (golem instanceof DogGolemEntity) {
			if (stack.getItem() instanceof IGolemEquipmentItem item && item.isFor(golem.getType())) {
				event.setSlot(1, item.getSlot());
			}
		}
	}

	@SubscribeEvent
	public static void onThrownWeaponJoin(EntityJoinLevelEvent event) {
		// 投掷类武器（三叉戟等）与灾变弓出手时既不写 mob_weapon_api 的冷却时间戳，
		// 也有一部分不走 createArrow，只能靠弹体本身判定「这一发确实打出去了」。
		// 与冷却时间戳、弓箭钩子共用同一个节流窗口，重复触发会合并成一声。
		if (event.loadedFromDisk() || event.getLevel().isClientSide()) return;
		// 灾变的弓（沙漠之怒等）不走 createArrow，直接生成自己的弹体（Cursed_Sandstorm_Entity 等），
		// 所以只能按「傀儡名下的弹体出现」判定这一发确实打出去了。
		if (event.getEntity() instanceof Projectile proj
				&& proj.getOwner() instanceof AbstractGolemEntity<?, ?> golem) {
			golem.markCombatActivity();
			MaidSoundManager.playMaidSound(golem, MaidSoundManager.MaidSound.RANGE_ATTACK);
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
	 * 客户端的资源管理器只挂 {@code assets/}，扫不到 {@code data/loot_modifiers}；
	 * 服务端的 {@code LootModifierManager} 已经把全部掉落修改器解析成对象，直接筛选即可。
	 */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event) {
		List<DropPartModifier> list = new ArrayList<>();
		for (var e : ForgeInternalHandlerAccessor.callGetLootModifierManager().getAllLootMods()) {
			if (e instanceof DropPartModifier mod) list.add(mod);
		}
		DropPartDataToClient packet = new DropPartDataToClient(list);
		if (event.getPlayer() == null) {
			ModularGolems.HANDLER.toAllClient(packet);
		} else {
			ModularGolems.HANDLER.toClientPlayer(packet, event.getPlayer());
		}
	}
}

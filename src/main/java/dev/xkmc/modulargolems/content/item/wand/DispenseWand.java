package dev.xkmc.modulargolems.content.item.wand;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2library.content.raytrace.RayTraceUtil;
import dev.xkmc.l2library.content.raytrace.IGlowingTarget;
import net.minecraft.world.entity.Entity;
import dev.xkmc.l2library.content.raytrace.IGlowingTarget;
import dev.xkmc.l2library.content.raytrace.RayTraceUtil;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.card.ConfigCard;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DispenseWand extends BaseWandItem implements GolemInteractItem, IGlowingTarget {

	public DispenseWand(Properties properties, @Nullable ItemEntry<? extends BaseWandItem> base) {
		super(properties, MGLangData.WAND_SUMMON_RIGHT, MGLangData.WAND_SUMMON_SHIFT, base);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level.isClientSide() && selected && entity instanceof Player player) {
			RayTraceUtil.clientUpdateTarget(player, MGConfig.COMMON.summonDistance.get());
		}
	}

	@Override
	public int getDistance(ItemStack itemStack) {
		return MGConfig.COMMON.summonDistance.get();
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
		ItemStack stack = user.getItemInHand(hand);
		if (user instanceof ServerPlayer sp) {
			boolean all = user.isShiftKeyDown();
			// 对着可骑乘的傀儡右键：把身上能坐上去的傀儡放到它身上，
			// 等同于手持傀儡物品右键那个坐骑。
			if (!all && RayTraceUtil.serverGetTarget(user) instanceof AbstractGolemEntity<?, ?> mount
					&& canCarryRiders(mount)) {
				if (mountOnto(sp, level, user, mount)) {
					return InteractionResultHolder.success(stack);
				}
			}
			Vec3 pos = user.position();
			if (!all) {
				var result = RayTraceUtil.rayTraceBlock(level, user, MGConfig.COMMON.summonDistance.get());
				if (result.getType() == HitResult.Type.BLOCK) {
					pos = result.getLocation();
				}
			}
			Vec3 finalPos = pos;
			int[] counter = new int[]{0};
			GolemTransportHandler.summonGolemFromPlayer(sp, golem -> {
				if (golem.getItem() instanceof GolemHolder<?, ?> holder) {
					if (holder.summon(golem, level, finalPos, user, null)) {
						counter[0]++;
						return !all;
					}
				}
				return false;
			});
			if (counter[0] > 1) {
				GolemTriggers.MAS_SUMMON.get().trigger(sp, counter[0]);
			}
		}
		return InteractionResultHolder.success(stack);
	}

	/**
	 * 这个傀儡能不能驮乘客。
	 */
	private static boolean canCarryRiders(AbstractGolemEntity<?, ?> golem) {
		if (golem instanceof DogGolemEntity) return true;
		return golem instanceof MetalGolemEntity metal && metal.hasGolemSaddle();
	}

	/**
	 * 把玩家身上能坐到 {@code mount} 上的傀儡放上去。
	 * <p>
	 * <b>优先放没有傀儡组的傀儡</b>：有组的物品是玩家刻意绑在一起的一整套，
	 * 随手放到坐骑上会把它从组里拆出来；只有在没有散装傀儡时才退而使用组里的成员。
	 * <p>
	 * 只放一只：第一个能坐上去的就停，与普通右键召唤一只的行为一致。
	 */
	private static boolean mountOnto(ServerPlayer sp, Level level, Player user, AbstractGolemEntity<?, ?> mount) {
		// 先收集候选：散装（无组）优先，其次才是组里的成员。
		List<ItemStack> loose = new ArrayList<>();
		List<ItemStack> bonded = new ArrayList<>();
		var filter = ConfigCard.getStackFilter(sp);
		Consumer<ItemStack> collect = stack -> {
			if (stack.isEmpty()) return;
			if (!(stack.getItem() instanceof GolemHolder<?, ?>)) return;
			if (!filter.test(stack)) return;
			if (GolemHolder.getBondId(stack) == null) loose.add(stack);
			else bonded.add(stack);
		};
		collect.accept(sp.getOffhandItem());
		var inv = sp.getInventory();
		for (int i = 0; i < 36; i++) collect.accept(inv.getItem(i));
		List<ItemStack> ordered = new ArrayList<>(loose);
		ordered.addAll(bonded);
		// 一次右键只处理一个「单位」：散装的只放一只；带傀儡组的放整组。
		// 组是一套完整的骑乘结构（坐骑 + 它背上的那些），只放出其中一只会把整组拆散，
		// 玩家回收时特意保留的嵌套关系就白存了。
		for (ItemStack stack : ordered) {
			if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) continue;
			boolean hasGroup = GolemHolder.getBondId(stack) != null;
			ItemStack copy = stack.copy();
			boolean[] placed = {false};
			// 召唤出来的全部实体都记下来：主傀儡没坐上去时要连同已经展开的组成员一起撤销。
			List<AbstractGolemEntity<?, ?>> summoned = new ArrayList<>();
			// processBound = hasGroup：带组时让 summon 把整组一起放出来，
			// 由 GolemHolder.summonBound 按 golem_bond_ride_on 还原嵌套关系。
			holder.summon(copy, level, mount.position(), user, e -> {
				summoned.add(e);
				e.checkRide(mount);
				if (e.getVehicle() == mount) {
					placed[0] = true;
				}
			}, hasGroup);
			if (placed[0]) {
				stack.shrink(1);
				return true;
			}
			// 主傀儡没坐上去：把这次召唤出来的全部撤销，避免组成员掉一地。
			for (var e : summoned) {
				if (e.isAlive()) e.discard();
			}
		}
		return false;
	}

}

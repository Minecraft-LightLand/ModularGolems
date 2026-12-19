package dev.xkmc.modulargolems.content.item.wand;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2library.content.raytrace.IGlowingTarget;
import dev.xkmc.l2library.content.raytrace.RayTraceUtil;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.card.ConfigCard;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class RiderWandItem extends BaseWandItem implements GolemInteractItem, IGlowingTarget {

	private static final int RANGE = 64;

	public RiderWandItem(Properties properties, @Nullable ItemEntry<? extends BaseWandItem> base) {
		super(properties, MGLangData.WAND_RIDER, null, base);
	}

	public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
		if (user.getVehicle() instanceof AbstractGolemEntity<?, ?>) {
			if (!user.level().isClientSide())
				user.stopRiding();
			return InteractionResult.SUCCESS;
		}
		if (!(target instanceof AbstractGolemEntity<?, ?> golem)) return InteractionResult.PASS;
		return ride(target.level(), user, Wrappers.cast(golem)) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	@Override
	public int getDistance(ItemStack itemStack) {
		return RANGE;
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level.isClientSide() && selected && entity instanceof Player player) {
			RayTraceUtil.clientUpdateTarget(player, RANGE);
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
		ItemStack stack = user.getItemInHand(hand);
		if (user.getVehicle() instanceof AbstractGolemEntity<?, ?>) {
			if (!level.isClientSide())
				user.stopRiding();
			return InteractionResultHolder.success(stack);
		}
		return InteractionResultHolder.pass(stack);
	}

	@Override
	public void useFromKey(Level level, Player user, InteractionHand hand) {
		if (user.getVehicle() instanceof AbstractGolemEntity<?, ?>) {
			if (!level.isClientSide()) user.stopRiding();
			return;
		}
		if (RayTraceUtil.serverGetTarget(user) instanceof AbstractGolemEntity<?, ?> golem) {
			ride(level, user, Wrappers.cast(golem));
		}
	}

	private static boolean ride(Level level, Player user, AbstractGolemEntity<?, ?> golem) {
		if (!ConfigCard.getFilter(user).test(golem)) return false;
		if (!golem.canWandModify(user) && !(golem.getControllingPassenger() instanceof Player)) return false;
		if (level.isClientSide()) return true;
		if (golem instanceof DogGolemEntity e) {
			if (!e.getShoulderSlot().getItem().isEmpty()) return false;
			user.startRiding(e, false);
			return true;
		}
		if (golem instanceof MetalGolemEntity metal) {
			if (!metal.hasGolemSaddle()) return false;
			user.startRiding(metal, false);
			return true;
		}
		return true;
	}


}
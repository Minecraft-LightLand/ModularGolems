package dev.xkmc.modulargolems.content.item.wand;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2library.util.raytrace.IGlowingTarget;
import dev.xkmc.l2library.util.raytrace.RayTraceUtil;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.item.card.ConfigCard;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import java.util.Comparator;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.jetbrains.annotations.Nullable;

public class RetrievalWandItem extends BaseWandItem implements GolemInteractItem, IGlowingTarget {

	public RetrievalWandItem(Properties properties, @Nullable ItemEntry<? extends BaseWandItem> base) {
		super(properties, MGLangData.WAND_RETRIEVE_RIGHT, MGLangData.WAND_RETRIEVE_SHIFT, base);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level.isClientSide() && selected && entity instanceof Player player) {
			RayTraceUtil.clientUpdateTarget(player, MGConfig.COMMON.retrieveDistance.get());
		}
	}

	@Override
	public int getDistance(ItemStack itemStack) {
		return MGConfig.COMMON.retrieveDistance.get();
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
		ItemStack stack = user.getItemInHand(hand);
		if (user.isShiftKeyDown()) {
			var list = level.getEntities(EntityTypeTest.forClass(AbstractGolemEntity.class), user.getBoundingBox().inflate(MGConfig.COMMON.retrieveRange.get()), e -> true);
			if (list.isEmpty()) {
				return InteractionResultHolder.pass(stack);
			}
			boolean success = false;
			// 先处理犬形，让它能带着所有骑手一起被绑定回收到物品。
			list.sort(Comparator.comparingInt(e -> e instanceof DogGolemEntity ? 0 : 1));
			for (var golem : list) {
				success |= attemptRetrieve(level, user, golem);
			}
			return success ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
		} else {
			var result = RayTraceUtil.rayTraceEntity(user, MGConfig.COMMON.retrieveDistance.get(), e -> (e instanceof AbstractGolemEntity<?, ?> golem) && golem.canWandModify(user));
			if (result == null) return InteractionResultHolder.fail(stack);
			var golem = result.getEntity();
			return attemptRetrieve(level, user, Wrappers.cast(golem)) ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
		}
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
		if (!(target instanceof AbstractGolemEntity<?, ?> golem)) return InteractionResult.PASS;
		return attemptRetrieve(target.level(), user, Wrappers.cast(golem)) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	public static boolean attemptRetrieve(Level level, Player user, AbstractGolemEntity<?, ?> golem) {
		if (golem.isRemoved()) return false;
		if (!ConfigCard.getFilter(user).test(golem)) return false;
		if (!golem.canWandModify(user)) return false;
		if (!(user instanceof ServerPlayer sp)) return true;
		if (GolemTransportHandler.retrieveRiddenGroup(sp, user, golem)) return true;
		golem.unRide();
		GolemTransportHandler.addGolemToPlayer(sp, golem.toItem(user), golem);
		return true;
	}

}

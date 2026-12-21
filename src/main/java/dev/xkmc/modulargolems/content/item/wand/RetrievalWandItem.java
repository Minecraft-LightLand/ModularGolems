package dev.xkmc.modulargolems.content.item.wand;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2library.content.raytrace.IGlowingTarget;
import dev.xkmc.l2library.content.raytrace.RayTraceUtil;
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
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
	public int getDistance(ItemStack itemStack) {
		return MGConfig.COMMON.retrieveDistance.get();
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level.isClientSide() && selected && entity instanceof Player player) {
			RayTraceUtil.clientUpdateTarget(player, MGConfig.COMMON.retrieveDistance.get());
		}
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
			var golem = pickGolem(user);
			if (golem == null) return InteractionResultHolder.fail(stack);
			return attemptRetrieve(level, user, golem) ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
		}
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
		// MC 右键交互用的实体触及距离很短（约 3 格），而泰坦体型巨大：3 格内可能只命中本体，
		// 肩上的乘客在 3 格外，于是「高亮的是乘客、实际回收的却是坐骑」。
		// 用 retrieveDistance 重新做一次射线拾取（走带 maxDist 的重载，GolemPassengerPickMixin
		// 会在这里把被本体包住的乘客改判出来），保证「高亮谁就回收谁」。
		AbstractGolemEntity<?, ?> golem = pickGolem(user);
		if (golem == null && target instanceof AbstractGolemEntity<?, ?> t) golem = t;
		if (golem == null) return InteractionResult.PASS;
		return attemptRetrieve(user.level(), user, golem) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	/**
	 * 以 {@link MGConfig} 的回收距离做一次实体拾取。
	 * <p>
	 * 必须走带 {@code maxDist} 的 {@code ProjectileUtil#getEntityHitResult} 重载 —— 
	 * {@link GolemPassengerPickMixin} 只注入这个重载，会把「命中的傀儡本体肩上的乘客」
	 * 改判成乘客本身。{@code RayTraceUtil#rayTraceEntity} 用的是不带 maxDist 的旧重载，
	 * mixin 不生效，会一直只拿到本体。
	 */
	@Nullable
	private static AbstractGolemEntity<?, ?> pickGolem(Player user) {
		double dist = MGConfig.COMMON.retrieveDistance.get();
		Vec3 from = user.getEyePosition();
		Vec3 to = from.add(user.getViewVector(1).scale(dist));
		AABB aabb = new AABB(from, to).inflate(1);
		var hit = ProjectileUtil.getEntityHitResult(user, from, to, aabb,
				e -> e instanceof AbstractGolemEntity<?, ?> g && g.canWandModify(user), dist * dist);
		return hit != null && hit.getEntity() instanceof AbstractGolemEntity<?, ?> g ? g : null;
	}

	public static boolean attemptRetrieve(Level level, Player user, AbstractGolemEntity<?, ?> golem) {
		if (golem.isRemoved()) return false;
		if (!ConfigCard.getFilter(user).test(golem)) return false;
		if (!golem.canModify(user)) return false;
		if (!(user instanceof ServerPlayer sp)) return true;
		if (GolemTransportHandler.retrieveRiddenGroup(sp, user, golem)) return true;
		golem.unRide();
		GolemTransportHandler.addGolemToPlayer(sp, golem.toItem(user), golem);
		return true;
	}

}

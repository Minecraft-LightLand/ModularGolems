package dev.xkmc.modulargolems.content.item.card;

import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.item.wand.BaseWandItem;
import dev.xkmc.modulargolems.content.item.wand.GolemInteractItem;
import dev.xkmc.modulargolems.content.menu.config.ConfigMenuProvider;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

public class ConfigCard extends Item implements GolemInteractItem {

	private static final String KEY_OWNER = "config_owner";

	@Nullable
	public static UUID getUUID(ItemStack stack) {
		if (stack.getTag() != null && stack.getTag().contains(KEY_OWNER)) {
			return stack.getTag().getUUID(KEY_OWNER);
		}
		return null;
	}

	public static boolean filterMatch(Player player, AbstractGolemEntity<?, ?> golem) {
		ItemStack stack = player.getOffhandItem();
		if (stack.getItem() instanceof ConfigCard card) {
			UUID uuid = getUUID(stack);
			if (uuid != null) {
				return Optional.ofNullable(golem.getCardConfigEntry(null))
						.map(x -> x.getID().equals(uuid) && x.getColor() == card.color.getId())
						.orElse(false);
			}
		}
		return false;
	}

	public static Predicate<ItemStack> getStackFilter(Player player) {
		ItemStack stack = player.getOffhandItem();
		if (stack.getItem() instanceof ConfigCard card) {
			UUID uuid = getUUID(stack);
			// 未绑定的卡也按当前玩家作为所有者过滤，否则白卡（UUID 尚未写入）会放行全部
			UUID owner = uuid == null ? player.getUUID() : uuid;
			return item -> GolemHolder.getGolemConfig(item)
					.map(x -> x.getFirst().equals(owner) && x.getSecond() == card.color.getId())
					.orElse(false);
		}
		return item -> true;
	}

	public static Predicate<AbstractGolemEntity<?, ?>> getFilter(Player player) {
		ItemStack stack = player.getOffhandItem();
		if (stack.getItem() instanceof ConfigCard card) {
			UUID uuid = getUUID(stack);
			UUID owner = uuid == null ? player.getUUID() : uuid;
			return e -> Optional.ofNullable(e.getCardConfigEntry(null))
					.map(x -> x.getID().equals(owner) && x.getColor() == card.color.getId())
					.orElse(false);
		}
		return e -> true;
	}

	private static boolean mayClientEdit(UUID id) {
		LocalPlayer player = Proxy.getClientPlayer();
		return player != null && player.getUUID().equals(id);
	}

	private final DyeColor color;

	public ConfigCard(Properties properties, DyeColor color) {
		super(properties);
		this.color = color;
	}

	public int getColor() {
		return color.getId();
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		// 主手拿手杖、副手拿配置卡时，右键目标是使用手杖，不打开配置卡界面
		if (hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof BaseWandItem) {
			return InteractionResult.PASS;
		}
		if (player.level() instanceof ServerLevel sl) {
			UUID uuid = getUUID(stack);
			if (uuid == null) {
				stack.getOrCreateTag().putUUID(KEY_OWNER, uuid = player.getUUID());
			}
			if (player.getUUID().equals(uuid)) {
				var entry = GolemConfigStorage.get(sl).getOrCreateStorage(uuid, color.getId(), stack.getHoverName());
				entry.setName(stack.getHoverName(), sl);
				entry.heartBeat(sl, (ServerPlayer) player);
			}
		}

		if (target instanceof AbstractGolemEntity<?, ?> golem) {
			if (!golem.canModify(player)) return InteractionResult.FAIL;
			if (player.level().isClientSide()) return InteractionResult.SUCCESS;
			UUID uuid = getUUID(stack);
			if (uuid == null) {
				stack.getOrCreateTag().putUUID(KEY_OWNER, uuid = player.getUUID());
			}
			// 只看配置卡本身：傀儡用了自身配置时，getConfigEntry 会返回自身配置（id 是傀儡 UUID），
			// 那样再点同一张卡就判不出「已绑定」→ 绑不上 / 解不开
			var old = golem.getCardConfigEntry(null);
			if (old != null && old.getID().equals(uuid) && old.getColor() == color.getId()) {
				golem.setConfigCard(null, 0);
			} else {
				golem.setConfigCard(uuid, color.getId());
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		// 主手拿手杖时，副手配置卡不响应右键
		if (hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof BaseWandItem) {
			return InteractionResultHolder.pass(player.getItemInHand(hand));
		}
		ItemStack stack = player.getItemInHand(hand);
		UUID uuid = getUUID(stack);
		if (uuid == null) {
			stack.getOrCreateTag().putUUID(KEY_OWNER, uuid = player.getUUID());
		}
		if (level instanceof ServerLevel sl) {
			GolemConfigEditor editor;
			GolemConfigEntry entry;
			if (player.getUUID().equals(uuid)) {
				entry = GolemConfigStorage.get(level).getOrCreateStorage(uuid, color.getId(), stack.getHoverName());
				entry.setName(stack.getHoverName(), sl);
				entry.heartBeat(sl, (ServerPlayer) player);
				editor = new GolemConfigEditor.Writable(level, entry);
			} else {
				entry = GolemConfigStorage.get(level).getStorage(uuid, color.getId());
				if (entry != null) {
					editor = new GolemConfigEditor.Writable(level, entry);
				} else {
					editor = null;
				}
			}
			if (editor != null && player instanceof ServerPlayer sp) {
				var pvd = new ConfigMenuProvider(uuid, color.getId(), editor);
				NetworkHooks.openScreen(sp, pvd, pvd::writeBuffer);
				return InteractionResultHolder.success(stack);
			}
		}
		return InteractionResultHolder.pass(stack);
	}

	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag pIsAdvanced) {
		var id = getUUID(stack);
		if (id == null) {
			list.add(MGLangData.CONFIG_INIT.get());
		} else {
			if (level != null) {
				var entry = GolemConfigStorage.get(level).getOrCreateStorage(id, color.getId(), MGLangData.LOADING.get());
				entry.clientTick(level, false);
				list.add(entry.getDisplayName());
			}
			if (!mayClientEdit(id)) {
				list.add(MGLangData.CONFIG_OTHER.get());
			}
			list.add(MGLangData.CONFIG_CARD.get());
		}
	}

}

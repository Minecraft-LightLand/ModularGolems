package dev.xkmc.modulargolems.content.item.golem;

import com.mojang.datafixers.util.Pair;
import com.tterrag.registrate.util.CreativeModeTabModifier;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.l2library.util.nbt.ItemCompoundTag;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.core.GolemStatType;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.card.ConfigCard;
import dev.xkmc.modulargolems.content.item.upgrade.IUpgradeItem;
import dev.xkmc.modulargolems.content.item.wand.GolemTransportHandler;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeSort;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

@SuppressWarnings("removal")
public class GolemHolder<T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> extends Item {

	public static final String KEY_MATERIAL = "golem_materials",
			KEY_UPGRADES = "golem_upgrades",
			KEY_ENTITY = "golem_entity",
			KEY_EQUIPMENTS = "golem_equipments",
			KEY_DISPLAY = "golem_display",
			KEY_ICON = "golem_icon",
			KEY_CONFIG = "golem_config",
			KEY_OWN_CONFIG_ID = "golem_own_config_id",
			KEY_BOND = "golem_bond",
			KEY_BONDS = "golem_bonds",
			KEY_BOND_ID = "golem_bond_id",
			KEY_BOND_ITEM_ID = "golem_bond_item_id",
			KEY_COOLDOWNS = "golem_cooldowns",
			/** 这个成员骑在组内哪一个成员的物品 ID 上（{@link #KEY_BOND_ITEM_ID}）。空表示它是最底层坐骑。 */
			KEY_BOND_RIDE_ON = "golem_bond_ride_on";
	public static final String KEY_PART = "part", KEY_MAT = "material";

	public static ArrayList<GolemMaterial> getMaterial(ItemStack stack) {
		ArrayList<GolemMaterial> ans = new ArrayList<>();
		CompoundTag tag = stack.getTag();
		if (tag != null && tag.contains(KEY_MATERIAL, Tag.TAG_LIST)) {
			ListTag list = tag.getList(KEY_MATERIAL, Tag.TAG_COMPOUND);
			for (int i = 0; i < list.size(); i++) {
				CompoundTag elem = list.getCompound(i);
				GolemPart<?, ?> part = (GolemPart<?, ?>) ForgeRegistries.ITEMS.getValue(new ResourceLocation(elem.getString(KEY_PART)));
				ResourceLocation mat = new ResourceLocation(elem.getString(KEY_MAT));
				if (part != null) {
					ans.add(part.parseMaterial(mat));
				}
			}
		}
		return ans;
	}

	public static Ingredient getCraftMaterial(ItemStack stack) {
		if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return Ingredient.EMPTY;
		var mats = GolemHolder.getMaterial(stack);
		var type = holder.getEntityType();
		var part = type.getBodyPart();
		if (mats.size() <= part.ordinal()) return Ingredient.EMPTY;
		var mat = mats.get(part.ordinal());
		return GolemMaterialConfig.get().getCraftIngredient(mat.id());
	}

	public static Ingredient getHealingMaterial(ItemStack stack) {
		if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return Ingredient.EMPTY;
		var mats = GolemHolder.getMaterial(stack);
		var type = holder.getEntityType();
		var part = type.getBodyPart();
		if (mats.size() <= part.ordinal()) return Ingredient.EMPTY;
		var mat = mats.get(part.ordinal());
		return GolemMaterialConfig.get().getRepairIngredient(mat.id());
	}

	public static ArrayList<IUpgradeItem> getUpgrades(ItemStack stack) {
		ArrayList<IUpgradeItem> ans = new ArrayList<>();
		CompoundTag tag = stack.getTag();
		if (tag != null && tag.contains(KEY_UPGRADES, Tag.TAG_LIST)) {
			ListTag list = tag.getList(KEY_UPGRADES, Tag.TAG_STRING);
			for (int i = 0; i < list.size(); i++) {
				Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(list.getString(i)));
				if (item instanceof IUpgradeItem up) {
					ans.add(up);
				}
			}
		}
		return ans;
	}

	public static Optional<Pair<UUID, Integer>> getGolemConfig(ItemStack stack) {
		var tag = stack.getTagElement(KEY_CONFIG);
		if (tag != null) {
			return Optional.of(Pair.of(tag.getUUID("id"), tag.getInt("color")));
		}
		return Optional.empty();
	}

	public static void setGolemConfig(ItemStack stack, UUID id, int color) {
		var tag = ItemCompoundTag.of(stack).getSubTag(KEY_CONFIG).getOrCreate();
		tag.putUUID("id", id);
		tag.putInt("color", color);
	}

	@Nullable
	public static UUID getOwnConfigId(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag != null && tag.hasUUID(KEY_OWN_CONFIG_ID)) {
			return tag.getUUID(KEY_OWN_CONFIG_ID);
		}
		return null;
	}

	public static void setOwnConfigId(ItemStack stack, @Nullable UUID id) {
		if (id == null) {
			CompoundTag tag = stack.getTag();
			if (tag != null) tag.remove(KEY_OWN_CONFIG_ID);
		} else {
			stack.getOrCreateTag().putUUID(KEY_OWN_CONFIG_ID, id);
		}
	}

	/**
	 * 旧存档物品的自身配置迁移：把 golem_entity.auto-serial.ownConfig 搬进世界级存储，
	 * 物品只留下 golem_own_config_id 引用。服务端在把物品发给客户端前调用，避免旧的大 NBT
	 * 继续随界面包发送。
	 */
	public static void migrateOwnConfig(ItemStack stack, Level level) {
		if (level.isClientSide()) return;
		CompoundTag root = stack.getTag();
		if (root == null || !root.contains(KEY_ENTITY, Tag.TAG_COMPOUND)) return;
		CompoundTag entityTag = root.getCompound(KEY_ENTITY);
		if (!entityTag.contains("auto-serial", Tag.TAG_COMPOUND)) return;
		CompoundTag auto = entityTag.getCompound("auto-serial");
		if (!auto.contains("ownConfig", Tag.TAG_COMPOUND)) return;
		GolemConfigEntry legacy = GolemOwnConfigEditor.readTag(auto.getCompound("ownConfig"));
		UUID id = getOwnConfigId(stack);
		if (id == null && entityTag.hasUUID("UUID")) id = entityTag.getUUID("UUID");
		if (id == null) id = UUID.randomUUID();
		legacy.init(id, 0);
		var storage = GolemConfigStorage.get(level);
		var stored = storage.getOrCreateOwnConfig(id, legacy.getRawDisplayName());
		GolemOwnConfigEditor.copyInto(legacy, stored);
		setOwnConfigId(stack, id);
		auto.remove("ownConfig");
	}

	/** 把物品引用的自身配置同步给该玩家（物品界面打开前调用，客户端才能读到自身配置）。 */
	public static void syncOwnConfigTo(ItemStack stack, ServerPlayer player) {
		UUID id = getOwnConfigId(stack);
		if (id == null) return;
		GolemConfigEntry entry = GolemConfigStorage.get(player.level()).getOwnConfig(id);
		if (entry == null) return;
		entry.sync.heartBeat(player.serverLevel(), player.getUUID());
		entry.sendToPlayer(player, true);
	}

	public static void addMaterial(ItemStack stack, GolemPart<?, ?> item, ResourceLocation material) {
		ResourceLocation rl = ForgeRegistries.ITEMS.getKey(item);
		assert rl != null;
		ItemCompoundTag tag = ItemCompoundTag.of(stack);
		CompoundTag elem = tag.getSubList(KEY_MATERIAL, Tag.TAG_COMPOUND).addCompound().getOrCreate();
		elem.put(KEY_PART, StringTag.valueOf(rl.toString()));
		elem.put(KEY_MAT, StringTag.valueOf(material.toString()));
	}

	public static void setMaterial(ItemStack stack, int index, ResourceLocation material) {
		ItemCompoundTag tag = ItemCompoundTag.of(stack);
		CompoundTag elem = tag.getSubList(KEY_MATERIAL, Tag.TAG_COMPOUND).getOrCreate().getCompound(index);
		elem.put(KEY_MAT, StringTag.valueOf(material.toString()));
	}

	public static ItemStack addUpgrade(ItemStack stack, IUpgradeItem item) {
		ResourceLocation rl = ForgeRegistries.ITEMS.getKey(item.asItem());
		assert rl != null;
		ItemCompoundTag tag = ItemCompoundTag.of(stack);
		tag.getSubList(KEY_UPGRADES, Tag.TAG_STRING).getOrCreate().add(StringTag.valueOf(rl.toString()));
		return stack;
	}

	public static ItemStack setUpgrades(ItemStack stack, ArrayList<IUpgradeItem> list) {
		ItemCompoundTag tag = ItemCompoundTag.of(stack);
		var listTag = tag.getSubList(KEY_UPGRADES, Tag.TAG_STRING).getOrCreate();
		listTag.clear();
		for (var e : list) {
			ResourceLocation rl = ForgeRegistries.ITEMS.getKey(e.asItem());
			assert rl != null;
			listTag.add(StringTag.valueOf(rl.toString()));
		}
		return stack;
	}

	public static <T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> ItemStack setEntity(T entity) {
		GolemHolder<T, P> holder = GolemType.getGolemHolder(entity.getType());
		ItemStack stack = new ItemStack(holder);
		ItemCompoundTag tag = ItemCompoundTag.of(stack);
		var config = entity.getCardConfigEntry(null);
		if (config != null) {
			setGolemConfig(stack, config.getID(), config.getColor());
		}
		var matlist = tag.getSubList(KEY_MATERIAL, Tag.TAG_COMPOUND);
		for (GolemMaterial mat : entity.getMaterials()) {
			ResourceLocation rl = ForgeRegistries.ITEMS.getKey(mat.part());
			assert rl != null;
			var elem = matlist.addCompound().getOrCreate();
			elem.put(KEY_PART, StringTag.valueOf(rl.toString()));
			elem.put(KEY_MAT, StringTag.valueOf(mat.id().toString()));
		}
		var uplist = tag.getSubList(KEY_UPGRADES, Tag.TAG_STRING).getOrCreate();
		for (Item item : entity.getUpgrades()) {
			ResourceLocation rl = ForgeRegistries.ITEMS.getKey(item);
			assert rl != null;
			uplist.add(StringTag.valueOf(rl.toString()));
		}
		var entityTag = tag.getSubTag(KEY_ENTITY).getOrCreate();
		entity.validateGuardedData();
		var hp = entity.getGuardedDataImpl();
		entity.saveToItem(entityTag);
		setOwnConfigId(stack, entity.getOwnConfigId());
		setHealth(stack, hp);

		var name = entity.getCustomName();
		if (name != null) stack.setHoverName(name);
		return stack;
	}

	public static void setBonds(ItemStack stack, List<ItemStack> others, UUID id) {
		setBonds(stack, others, id, null);
	}

	/**
	 * @param rideOn 这个成员骑在组内哪个成员的 {@code golem_bond_item_id} 上；
	 *               {@code null} 表示它是最底层坐骑。
	 */
	public static void setBonds(ItemStack stack, List<ItemStack> others, UUID id, @Nullable UUID rideOn) {
		CompoundTag tag = stack.getOrCreateTag();
		ListTag list = new ListTag();
		for (ItemStack other : others) {
			// 只存"成员标识 + 名字 + 配置"就够了：真正的召唤是拿背包里那件实物，
			// 靠 golem_bond_item_id 匹配；不存其它成员的完整物品快照（里面那一大坨 golem_entity 用不到）。
			ItemStack mini = new ItemStack(other.getItem());
			CompoundTag t = new CompoundTag();
			UUID itemId = getBondItemId(other);
			if (itemId != null) t.putUUID(KEY_BOND_ITEM_ID, itemId);
			// 保留配置卡信息，否则成员筛选（ConfigCard.getStackFilter）会失效
			if (other.getTag() != null && other.getTag().contains(KEY_CONFIG, Tag.TAG_COMPOUND)) {
				t.put(KEY_CONFIG, other.getTag().getCompound(KEY_CONFIG).copy());
			}
			mini.setTag(t);
			mini.setHoverName(other.getHoverName().copy());
			list.add(mini.save(new CompoundTag()));
		}
		tag.put(KEY_BONDS, list);
		tag.putUUID(KEY_BOND_ID, id);
		if (rideOn != null) tag.putUUID(KEY_BOND_RIDE_ON, rideOn);
		else tag.remove(KEY_BOND_RIDE_ON);
	}

	public static List<ItemStack> getBonds(ItemStack stack) {
		List<ItemStack> ans = new ArrayList<>();
		CompoundTag tag = stack.getTag();
		if (tag == null) return ans;
		if (tag.contains(KEY_BONDS, Tag.TAG_LIST)) {
			ListTag list = tag.getList(KEY_BONDS, Tag.TAG_COMPOUND);
			for (int i = 0; i < list.size(); i++) ans.add(ItemStack.of(list.getCompound(i)));
		} else if (tag.contains(KEY_BOND, Tag.TAG_COMPOUND)) {
			// 兼容旧的单绑定数据
			ans.add(ItemStack.of(tag.getCompound(KEY_BOND)));
		}
		return ans;
	}

	/** 这个成员骑在组内哪个成员上；{@code null} 表示它是最底层坐骑。 */
	@Nullable
	public static UUID getBondRideOn(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && tag.hasUUID(KEY_BOND_RIDE_ON) ? tag.getUUID(KEY_BOND_RIDE_ON) : null;
	}

	public static UUID getBondId(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && tag.hasUUID(KEY_BOND_ID) ? tag.getUUID(KEY_BOND_ID) : null;
	}

	public static UUID getBondItemId(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && tag.hasUUID(KEY_BOND_ITEM_ID) ? tag.getUUID(KEY_BOND_ITEM_ID) : null;
	}

	public static void setBondItemId(ItemStack stack, UUID id) {
		stack.getOrCreateTag().putUUID(KEY_BOND_ITEM_ID, id);
	}

	/** 回收时把各技能剩余冷却写进物品，放置时再恢复。 */
	public static void setCooldowns(ItemStack stack, CompoundTag cd) {
		if (cd == null || cd.isEmpty()) return;
		stack.getOrCreateTag().put(KEY_COOLDOWNS, cd.copy());
	}

	public static CompoundTag getCooldowns(ItemStack stack) {
		var tag = stack.getTag();
		return tag != null && tag.contains(KEY_COOLDOWNS, Tag.TAG_COMPOUND)
				? tag.getCompound(KEY_COOLDOWNS) : new CompoundTag();
	}

	public static void clearBound(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag != null) {
			tag.remove(KEY_BOND);
			tag.remove(KEY_BOND_ID);
			tag.remove(KEY_BOND_RIDE_ON);
		}
	}

	public static float getHealth(ItemStack stack) {
		return Optional.ofNullable(stack.getTag())
				.filter(e -> e.contains(KEY_ENTITY))
				.map(e -> e.getCompound(KEY_ENTITY))
				.map(e -> e.getFloat("Health")).orElse(-1f);
	}

	public static float getMaxHealth(ItemStack stack) {
		var entity = Optional.ofNullable(stack.getTag())
				.filter(e -> e.contains(KEY_ENTITY))
				.map(e -> e.getCompound(KEY_ENTITY));
		if (entity.isPresent()) {
			AttributeInstance ins = null;
			for (var e : entity.get().getList("Attributes", Tag.TAG_COMPOUND)) {
				if (!(e instanceof CompoundTag t)) continue;
				if (t.getString("Name").equals("minecraft:generic.max_health")) {
					ins = new AttributeInstance(Attributes.MAX_HEALTH, x -> {
					});
					ins.load(t);
					break;

				}
			}
			if (ins == null) return -1;
			var attrs = GolemMaterial.collectAttributes(getMaterial(stack), getUpgrades(stack));
			var mhp = attrs.get(Attributes.MAX_HEALTH);
			if (mhp != null && mhp.getFirst().kind == GolemStatType.Kind.BASE)
				ins.setBaseValue(mhp.getSecond());
			return (float) ins.getValue();
		}
		return -1;
	}

	public static int getReforge(ItemStack stack) {
		return Optional.ofNullable(stack.getTag())
				.filter(e -> e.contains(KEY_ENTITY))
				.map(e -> e.getCompound(KEY_ENTITY))
				.map(e -> e.getCompound("ForgeData").getInt("GolemReforge"))
				.orElse(0);
	}

	public static void setReforge(ItemStack stack, int reforge) {
		var entity = Optional.ofNullable(stack.getTag())
				.filter(e -> e.contains(KEY_ENTITY))
				.map(e -> e.getCompound(KEY_ENTITY));
		if (entity.isPresent()) {
			entity.get().getCompound("ForgeData").putInt("GolemReforge", reforge);
			for (var e : entity.get().getList("Attributes", Tag.TAG_COMPOUND)) {
				if (!(e instanceof CompoundTag t)) continue;
				if (t.getString("Name").equals("minecraft:generic.max_health")) {
					t.getList("Modifiers", Tag.TAG_COMPOUND).removeIf(x ->
							x instanceof CompoundTag comp && comp.getUUID("UUID").equals(AbstractGolemEntity.REFORGE_ID));
				}
			}
		}
	}

	public static void setHealth(ItemStack result, float health) {
		result.getOrCreateTag().getCompound(KEY_ENTITY).putFloat("Health", health);
	}

	public static ItemStack toEntityIcon(ItemStack golem, ItemStack... equipments) {
		var list = ItemCompoundTag.of(golem).getSubList(KEY_ICON, Tag.TAG_COMPOUND);
		for (ItemStack e : equipments) {
			list.addCompound().setTag(e.serializeNBT());
		}
		return golem;
	}

	public ItemStack toEntityWithItem(ItemStack golem, ItemStack... equipments) {
		var ctx = new GolemEquipUtil(false, null);
		for (var e : equipments) {
			var ans = ctx.applyItemOnHolder(this, golem, e);
			if (!ans.isEmpty()) golem = ans;
		}
		return golem;
	}

	private final RegistryEntry<? extends GolemType<T, P>> type;

	public GolemHolder(Properties props, RegistryEntry<? extends GolemType<T, P>> type) {
		super(props.stacksTo(1));
		this.type = type;
		synchronized (GolemType.class) {
			GolemType.GOLEM_TYPE_TO_ITEM.put(type.getId(), this);
		}
	}

	/**
	 * Names the item after the material of the golem's body part, so it reads as "犬形腾炎傀儡" no matter
	 * how the item was obtained. A name the player gave always wins, and this only fills the default rather
	 * than baking a name into the stack, so re-forging the materials updates it.
	 */
	@Override
	public Component getName(ItemStack stack) {
		if (stack.hasCustomHoverName()) return super.getName(stack);
		var golemType = type.get();
		if (golemType == null) return super.getName(stack);
		var auto = golemType.describeByMaterial(getMaterial(stack));
		return auto != null ? auto : super.getName(stack);
	}

	public float getInvHeal(ItemStack stack, Entity entity) {
		CompoundTag root = stack.getTag();
		if (root == null) return 0;
		if (root.contains(KEY_ENTITY)) {
			var health = getHealth(stack);
			var maxHealth = getMaxHealth(stack);
			if (health >= maxHealth) return 0;
			var mats = getMaterial(stack);
			var upgrades = getUpgrades(stack);
			var attr = GolemMaterial.collectAttributes(mats, upgrades);
			var modifiers = GolemMaterial.collectModifiers(mats, upgrades);
			if (health <= 0) {
				FlagTest test = new FlagTest(GolemFlags.REVIVE);
				for (var entry : modifiers.entrySet()) {
					entry.getKey().onRegisterFlag(test);
				}
				if (!test.matched()) return 0;
			}
			double heal = attr.getOrDefault(GolemTypes.GOLEM_REGEN.get(), Pair.of(GolemTypes.STAT_REGEN.get(), 0d)).getSecond();
			var ctx = new GolemModifier.HealingContext(health, maxHealth, entity);
			for (var entry : modifiers.entrySet()) {
				heal = entry.getKey().onInventoryHealTick(heal, ctx, entry.getValue());
			}
			return Math.min(maxHealth, (float) heal + health) - health;
		}
		return 0;
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (entity.tickCount % 20 == 0) {
			var health = getHealth(stack);
			var heal = getInvHeal(stack, entity);
			if (heal > 0) {
				setHealth(stack, health + heal);
			}
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		if (Screen.hasAltDown()) {
			NBTAnalytic.analyze(stack, list);
			return;
		}
		if (!Screen.hasShiftDown()) {
			float max = getMaxHealth(stack);
			if (max >= 0) {
				float health = Math.min(max, getHealth(stack));
				float f = Mth.clamp(health / max, 0f, 1f);
				int color = Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
				MutableComponent hc = Component.literal("" + Math.round(health)).setStyle(Style.EMPTY.withColor(color));
				list.add(MGLangData.HEALTH.get(hc, Math.round(max)).withStyle(health <= 0 ? ChatFormatting.RED : ChatFormatting.AQUA));
			}
			int reforge = getReforge(stack);
			if (reforge > 0) {
				list.add(MGLangData.MELTDOWN.get(reforge));
			}
			var config = getGolemConfig(stack);
			if (level == null || config.isEmpty()) {
				list.add(MGLangData.NO_CONFIG.get());
			} else {
				var id = config.get().getFirst();
				var color = config.get().getSecond();
				var entry = GolemConfigStorage.get(level)
						.getOrCreateStorage(id, color, MGLangData.LOADING.get());
				entry.clientTick(level, false);
				list.add(entry.getDisplayName());
			}
			var mats = getMaterial(stack);
			var upgrades = getUpgrades(stack);
			var parts = getEntityType().values();
			if (mats.size() == parts.length) {
				for (int i = 0; i < parts.length; i++) {
					list.add(parts[i].getDesc(mats.get(i).getDesc()));
				}
			}
			list.add(MGLangData.SLOT.get(getRemaining(mats, upgrades)).withStyle(ChatFormatting.AQUA));
			var sorted = new ArrayList<IUpgradeItem>(upgrades);
			sorted.sort(UpgradeSort.upgradeComparator());
			var modifiers = GolemMaterial.collectModifiers(mats, upgrades);
			if (modifiers.size() > 8) {
				list.add(MGLangData.UPGRADE_COUNT.get(modifiers.size(), upgrades.size()));
			} else {
				var modEntries = new ArrayList<>(modifiers.entrySet());
				modEntries.sort(UpgradeSort.entryComparator(sorted));
				modEntries.forEach(e -> list.add(e.getKey().getTooltip(e.getValue())));
			}
			GolemMaterial.collectAttributes(mats, upgrades).forEach((k, v) -> {
				if (Math.abs(v.getSecond()) > 1e-3) {
					list.add(v.getFirst().getTotalTooltip(v.getSecond()));
				}
			});
			list.add(MGLangData.SHIFT.get());
		} else {
			var mats = getMaterial(stack);
			var upgrades = getUpgrades(stack);
			var sorted = new ArrayList<IUpgradeItem>(upgrades);
			sorted.sort(UpgradeSort.upgradeComparator());
			var map = GolemMaterial.collectModifiers(mats, upgrades);
			var modEntries = new ArrayList<>(map.entrySet());
			modEntries.sort(UpgradeSort.entryComparator(sorted));
			int size = modEntries.size();
			int index = 0;
			for (var entry : modEntries) {
				index++;
				var k = entry.getKey();
				var v = entry.getValue();
				list.add(k.getTooltip(v));
				if (size > 12) {
					continue;
				}
				if (size > 4) {
					if (level == null) continue;
					if (!level.isClientSide()) continue;
					if (level.getGameTime() / 30 % size != index - 1) continue;
				}
				list.addAll(k.getDetail(v));
			}
		}
		for (ItemStack bound : getBonds(stack)) {
			if (!bound.isEmpty()) {
				list.add(MGLangData.BOUND_GOLEM.get(bound.getHoverName()).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		CompoundTag root = stack.getTag();
		if (root == null) {
			return InteractionResult.PASS;
		}
		Level level = player.level();
		Vec3 pos = target.position();
		// 手持组内某只傀儡右键坐骑时，按它在组内的角色分两种处理：
		//
		// - 它自己就是被骑乘的那一层（组内的坐骑，例如大型傀儡）：
		//   带着它背上的整组一起坐上去，否则回收时特意保存的层次会丢。
		// - 它是乘客（例如人形）：只放它自己，并挂回原来的载体身上，
		//   而不是直接骑到眼前这个坐骑上。
		//
		// 组信息在放置时已写进实体持久化数据（见 AbstractGolemEntity#setBondInfo）。
		UUID bondId = getBondId(stack);
		boolean isGroupRoot = bondId != null && getBondRideOn(stack) == null;
		boolean processBound = isGroupRoot;
		AbstractGolemEntity<?, ?> carrier = null;
		if (bondId != null && !isGroupRoot) {
			// 乘客：找回它原来该骑的那个成员（已经作为实体存在于附近）。
			carrier = findBondCarrier(player, stack);
		}
		var rideTarget = carrier == null ? target : carrier;
		// 召唤到可骑乘实体上时不展开绑定组：避免一次右键放出一整组，并防止回收时吞掉手持物品
		if (summon(stack, level, pos, player, e -> e.checkRide(rideTarget), processBound)) {
			if (!level.isClientSide()) {
				player.setItemInHand(hand, ItemStack.EMPTY);
			}
			return InteractionResult.CONSUME;
		} else {
			return InteractionResult.FAIL;
		}
	}

	@Override
	public boolean canGrindstoneRepair(ItemStack stack) {
		return true;
	}

	/**
	 * Runs after the block's own use, so any interactive block the player clicks wins and only blocks
	 * that ignore the click summon the golem. Sneaking skips the block use, forcing the summon.
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		CompoundTag root = stack.getTag();
		if (root == null) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		BlockPos blockpos = context.getClickedPos();
		Direction direction = context.getClickedFace();
		BlockState blockstate = level.getBlockState(blockpos);
		BlockPos spawnPos;
		if (blockstate.getCollisionShape(level, blockpos).isEmpty()) {
			spawnPos = blockpos;
		} else {
			spawnPos = blockpos.relative(direction);
		}
		Vec3 pos = new Vec3(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5);
		if (summon(stack, level, pos, context.getPlayer(), null)) {
			if (context.getPlayer() != null && !context.getLevel().isClientSide())
				context.getPlayer().setItemInHand(context.getHand(), ItemStack.EMPTY);
			return InteractionResult.CONSUME;
		} else {
			return InteractionResult.FAIL;
		}
	}

	private static void setPos(Level level, AbstractGolemEntity<?, ?> golem, Vec3 pos) {
		golem.setPos(pos);
		EntityDimensions dim = golem.getDimensions(Pose.STANDING);
		if (dim.width * dim.width * dim.height > 64) return;
		Vec3 vec3 = golem.position().add(0.0D, (double) dim.height / 2.0D, 0.0D);
		double xz = dim.width - 1 + 1e-6;
		double y = dim.height - 1 + 1e-6;
		VoxelShape voxelshape = Shapes.create(AABB.ofSize(vec3, xz, y, xz));
		var opt = level.findFreePosition(golem, voxelshape, vec3, dim.width, dim.height, dim.width);
		if (opt.isPresent()) pos = opt.get().add(0.0D, (double) (-dim.height) / 2.0D, 0.0D);
		golem.setPos(pos);
	}

	public boolean summon(ItemStack stack, Level level, Vec3 pos, @Nullable Player player, @Nullable Consumer<AbstractGolemEntity<?, ?>> callback) {
		return summon(stack, level, pos, player, callback, true);
	}

	/**
	 * @param processBound 放置到地面时展开绑定组；右键可骑乘实体召唤坐骑时不展开，
	 *                     否则会把绑定的整组都拉出来，且回收时会把手里这件也吞掉。
	 */
	public boolean summon(ItemStack stack, Level level, Vec3 pos, @Nullable Player player,
						  @Nullable Consumer<AbstractGolemEntity<?, ?>> callback, boolean processBound) {
		CompoundTag root = stack.getTag();
		if (root == null) return false;
		List<ItemStack> bounds = getBonds(stack);
		UUID bondId = getBondId(stack);
		if (root.contains(KEY_ENTITY) && getMaxHealth(stack) >= 0) {
			if (getHealth(stack) <= 0)
				return false;
			if (!level.isClientSide()) {
				AbstractGolemEntity<?, ?> golem = type.get().create(level, root.getCompound(KEY_ENTITY));
				UUID id = player == null ? null : player.getUUID();
				golem.updateAttributes(getMaterial(stack), getUpgrades(stack), id);
				setPos(level, golem, pos);
				getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.getFirst(), e.getSecond()));
				UUID ownConfigId = getOwnConfigId(stack);
				if (ownConfigId != null) golem.setOwnConfigId(ownConfigId);
				if (stack.hasCustomHoverName()) {
					golem.setCustomName(stack.getHoverName());
				}
				if (!golem.initMode(player)) {
					return false;
				}
				golem.applyCooldowns(getCooldowns(stack));
				level.addFreshEntity(golem);
				if (golem instanceof HumanoidGolemEntity human && !human.getMaidModelId().isEmpty()) {
					golem.playSound(SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);
				} else {
					golem.playSound(golem.getSummonSound(), 1.0F, golem.getVoicePitch());
				}
				stack.removeTagKey(KEY_ENTITY);
				stack.shrink(1);
				if (callback != null) {
					callback.accept(golem);
				}
				if (processBound) summonBound(stack, bounds, level, player, golem, bondId);
			}
			return true;
		}
		if (root.contains(KEY_MATERIAL)) {
			if (!level.isClientSide()) {
				AbstractGolemEntity<?, ?> golem = type.get().create(level);
				setPos(level, golem, pos);
				UUID id = player == null ? null : player.getUUID();
				golem.onCreate(getMaterial(stack), getUpgrades(stack), id);
				getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.getFirst(), e.getSecond()));
				UUID ownConfigId = getOwnConfigId(stack);
				if (ownConfigId != null) golem.setOwnConfigId(ownConfigId);
				golem.runSuppressingEquipSound(() -> GolemEquipUtil.addItemsToGolem(golem, root, true));
				if (stack.hasCustomHoverName()) {
					golem.setCustomName(stack.getHoverName());
				}
				if (!golem.initMode(player)) {
					return false;
				}
				golem.applyCooldowns(getCooldowns(stack));
				level.addFreshEntity(golem);
				if (golem instanceof HumanoidGolemEntity human && !human.getMaidModelId().isEmpty()) {
					golem.playSound(SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.1F);
				} else {
					golem.playSound(golem.getSummonSound(), 1.0F, golem.getVoicePitch());
				}
				stack.shrink(1);
				if (callback != null) {
					callback.accept(golem);
				}
				if (processBound) summonBound(stack, bounds, level, player, golem, bondId);
			}
			return true;
		}
		return false;
	}

	/**
	 * 找出 {@code stack} 这个组内成员原本该骑的那个实体（同组、物品 ID 匹配）。
	 * <p>
	 * 实体本身不带组信息，所以在放置时把 {@code bondId} / {@code bondItemId} /
	 * {@code bondRideOn} 写进了实体的持久化数据（{@link AbstractGolemEntity#setBondInfo}），
	 * 这里靠它们精确匹配，而不是猜「附近最近的那只能驮人的傀儡」。
	 * <p>
	 * 找不到返回 {@code null}，调用方退回直接骑到目标坐骑上。
	 */
	@Nullable
	private static AbstractGolemEntity<?, ?> findBondCarrier(Player player, ItemStack stack) {
		UUID bondId = getBondId(stack);
		UUID rideOn = getBondRideOn(stack);
		if (bondId == null || rideOn == null) return null;
		var list = player.level().getEntitiesOfClass(AbstractGolemEntity.class,
				player.getBoundingBox().inflate(48), e -> true);
		for (var e : list) {
			if (!bondId.equals(e.getBondId())) continue;
			if (!rideOn.equals(e.getBondItemId())) continue;
			return e;
		}
		return null;
	}

	/** 这个傀儡能不能驮乘客。 */
	private static boolean canCarry(AbstractGolemEntity<?, ?> golem) {
		if (golem instanceof DogGolemEntity) return true;
		return golem instanceof MetalGolemEntity metal
				&& metal.hasGolemSaddle();
	}

	private static void summonBound(ItemStack main, List<ItemStack> bounds, Level level, @Nullable Player player,
									AbstractGolemEntity<?, ?> mainGolem, @Nullable UUID bondId) {
		// 这两个必须在 clearBound 之前读：clearBound 会把组信息一起清掉。
		var mainItemId = getBondItemId(main);
		var mainRideOn = getBondRideOn(main);
		clearBound(main);
		if (bounds.isEmpty() || level.isClientSide()) return;
		List<AbstractGolemEntity<?, ?>> spawned = new ArrayList<>();
		spawned.add(mainGolem);
		// 主傀儡自己也要带组信息：之后手持它右键别的坐骑时，
		// 要能带着整组一起上去。
		mainGolem.setBondInfo(bondId, mainItemId, mainRideOn);
		List<AbstractGolemEntity<?, ?>> boundEntities = new ArrayList<>();
		List<UUID> boundItemIds = new ArrayList<>();
		List<UUID> boundRideOn = new ArrayList<>();
		var filter = player == null ? (Predicate<ItemStack>) item -> true
				: ConfigCard.getStackFilter(player);
		for (ItemStack bound : bounds) {
			if (!filter.test(bound)) continue;
			ItemStack actual = player == null ? bound.copy()
					: GolemTransportHandler.takeBondItem(player, bondId, getBondItemId(bound), main);
			if (actual.isEmpty()) continue;
			// 这两个必须在 clearBound 之前读出来，clearBound 会把它们一起清掉。
			UUID itemId = getBondItemId(actual);
			UUID rideOn = getBondRideOn(actual);
			clearBound(actual);
			if (actual.getItem() instanceof GolemHolder<?, ?> holder) {
				int before = spawned.size();
				holder.summon(actual, level, mainGolem.position(), player, spawned::add);
				// 只有真的召唤出来了才记进映射。
				if (spawned.size() > before) {
					var child = spawned.get(spawned.size() - 1);
					boundEntities.add(child);
					boundItemIds.add(itemId);
					boundRideOn.add(rideOn);
					// 组信息写进实体：之后「手持这只右键别的坐骑」时靠它找回原来的载体。
					child.setBondInfo(bondId, itemId, rideOn);
				}
			}
		}
		// 按保存下来的「骑在谁身上」逐层还原嵌套关系。
		//
		// 不靠列表顺序猜层次：物品顺序会随背包整理、拆分堆叠等操作变化，
		// 靠顺序推断必然错位（之前就出现过「人形跑到中间那只身上」）。
		// 现在每个物品带 golem_bond_ride_on，指向它该骑的那个成员的物品 ID。
		//
		// 分两轮：先建「物品 ID → 实体」的映射，再按关系挂载。
		var byItemId = new HashMap<UUID, AbstractGolemEntity<?, ?>>();
		byItemId.put(mainItemId, mainGolem);
		for (int i = 0; i < boundEntities.size(); i++) {
			byItemId.put(boundItemIds.get(i), boundEntities.get(i));
		}
		// 主傀儡自己也可能不是组根：手持组内某只乘客（例如人形）在地面放置时，
		// 它同样带着 golem_bond_ride_on，要挂回组内那个载体身上。
		// 之前只遍历 boundEntities（组内成员），主傀儡被漏掉 ——
		// 表现就是「放出来的人形跑到最外层坐骑身上，甚至掉在地上」。
		if (mainRideOn != null) {
			var carrier = byItemId.get(mainRideOn);
			if (carrier != null && carrier != mainGolem && canCarry(carrier)) {
				mainGolem.startRiding(carrier);
			}
		}
		for (int i = 0; i < boundEntities.size(); i++) {
			var e = boundEntities.get(i);
			UUID rideOn = boundRideOn.get(i);
			if (rideOn == null) continue;
			var carrier = byItemId.get(rideOn);
			if (carrier == null || carrier == e) continue;
			// 挂载前确认它确实驮得动；驮不动就留给下面的兜底逻辑。
			if (!canCarry(carrier)) continue;
			e.startRiding(carrier);
		}
		// 兜底：还有没挂上去的（找不到合适载体），统一挂到最底层坐骑上。
		AbstractGolemEntity<?, ?> bottom = null;
		for (var e : spawned) {
			if (e instanceof DogGolemEntity) {
				bottom = e;
				break;
			}
			if (e instanceof MetalGolemEntity metal
					&& metal.hasGolemSaddle()) {
				bottom = e;
			}
		}
		if (bottom != null) {
			for (var e : spawned) {
				if (e != bottom && e.getVehicle() == null) e.startRiding(bottom);
			}
		}
	}

	@Nullable
	public T createDummy(ItemStack stack, Level level) {
		if (!level.isClientSide()) migrateOwnConfig(stack, level);
		CompoundTag root = stack.getTag();
		if (root == null) return null;
		T golem;
		if (root.contains(KEY_ENTITY)) {
			golem = type.get().create(level, root.getCompound(KEY_ENTITY));
			golem.updateAttributes(getMaterial(stack), getUpgrades(stack), null);
		} else if (root.contains(KEY_MATERIAL)) {
			golem = type.get().create(level);
			golem.onCreate(getMaterial(stack), getUpgrades(stack), null);
			GolemEquipUtil.addItemsToGolem(golem, root, false);
		} else return null;
		getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.getFirst(), e.getSecond()));
		UUID ownConfigId = getOwnConfigId(stack);
		if (ownConfigId != null) {
			golem.setOwnConfigId(ownConfigId);
		} else if (!level.isClientSide()) {
			// 旧存档物品迁移后，把实体上的引用写回物品根标签，供后续召唤/回收沿用
			UUID migrated = golem.getOwnConfigId();
			if (migrated != null) setOwnConfigId(stack, migrated);
		}
		if (stack.hasCustomHoverName()) {
			golem.setCustomName(stack.getHoverName());
		}
		// 血量：新装配（只有 golem_materials、还没有 golem_entity）的傀儡走上面的 onCreate 分支，
		// 但 onCreate 里的 applyData 只在服务端跑；客户端的 dummy 于是停在构造器 setHealth(getMaxHealth())
		// 给的「默认最大血量」（金属 100 / 人形 20 / 犬 8），材质加成把真实最大血量抬高后，
		// getCrackiness() 的分数 < 0.75 → 首次打开界面的预览会显示成破损。
		// 与 ClientHolderManager#getEntityForDisplayInternal、GolemAssemblyJeiCategory 同一口径：
		// 存档里有血量就按它（夹到最大血量），没有就按满血。
		float health = getHealth(stack);
		golem.setGuardedDataImpl(health >= 0 ? Math.min(health, golem.getMaxHealth()) : golem.getMaxHealth());
		return golem;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		if (stack.getTag() != null && stack.getTag().contains(KEY_DISPLAY))
			return true;
		return getMaxHealth(stack) >= 0;
	}

	@Override
	public int getBarColor(ItemStack stack) {
		float f;
		if (stack.getTag() != null && stack.getTag().contains(KEY_DISPLAY)) {
			f = stack.getTag().getFloat(KEY_DISPLAY);
		} else {
			float health = getHealth(stack);
			float maxHealth = getMaxHealth(stack);
			f = Mth.clamp(health / maxHealth, 0f, 1f);
		}
		return Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		if (stack.getTag() != null && stack.getTag().contains(KEY_DISPLAY)) {
			float f = stack.getTag().getFloat(KEY_DISPLAY);
			return Math.round(f * 13.0F);
		}
		return Math.round(Mth.clamp(getHealth(stack) / getMaxHealth(stack), 0, 1) * 13.0F);
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(GolemBEWLR.EXTENSIONS);
	}

	public GolemType<T, P> getEntityType() {
		return type.get();
	}

	public void fillItemCategory(CreativeModeTabModifier tab) {
		for (ResourceLocation rl : GolemMaterialConfig.get().getAllMaterials()) {
			if (!GolemMaterialConfig.anyApplicable(this, rl)) continue;
			ItemStack stack = new ItemStack(this);
			for (P part : getEntityType().values()) {
				var mat = GolemMaterialConfig.mayApply(part.toItem(), rl) ? rl : getEntityType().defaultMaterial();
				addMaterial(stack, part.toItem(), mat);
			}
			tab.accept(stack);
		}
	}

	public ItemStack withUniformMaterial(ResourceLocation rl) {
		ItemStack stack = new ItemStack(this);
		for (P part : getEntityType().values()) {
			addMaterial(stack, part.toItem(), rl);
		}
		return stack;
	}

	public int getRemaining(ArrayList<GolemMaterial> mats, ArrayList<IUpgradeItem> upgrades) {
		int base = type.get().getUpgradeSlots();
		for (var e : upgrades) {
			if (e.consumesSlot()) {
				base--;
			}
		}
		var modifiers = GolemMaterial.collectModifiers(mats, upgrades);
		for (var ent : modifiers.entrySet()) {
			base += ent.getKey().addSlot(upgrades, ent.getValue());
		}
		return base;
	}

	@Override
	public void onDestroyed(ItemEntity entity, DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			for (var e : getUpgrades(entity.getItem())) {
				entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), e.asItem().getDefaultInstance()));
			}
		}
	}
}

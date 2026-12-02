package dev.xkmc.modulargolems.content.item.golem;

import com.mojang.datafixers.util.Pair;
import com.tterrag.registrate.util.CreativeModeTabModifier;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.core.GolemStatType;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.item.data.GolemBond;
import dev.xkmc.modulargolems.content.item.data.GolemConfigKey;
import dev.xkmc.modulargolems.content.item.data.GolemHolderMaterial;
import dev.xkmc.modulargolems.content.item.data.GolemIcon;
import dev.xkmc.modulargolems.content.item.data.GolemUpgrade;
import dev.xkmc.modulargolems.content.item.wand.GolemTransportHandler;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeSort;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class GolemHolder<T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> extends Item {

	public static ArrayList<GolemMaterial> getMaterial(ItemStack stack) {
		var ans = GolemItems.HOLDER_MAT.get(stack);
		return ans == null ? new ArrayList<>() : ans.toList();
	}


	@Nullable
	public static Ingredient getCraftingMaterial(ItemStack stack) {
		if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return null;
		var mats = GolemHolder.getMaterial(stack);
		var type = holder.getEntityType();
		var part = type.getBodyPart();
		if (mats.size() <= part.ordinal()) return null;
		var mat = mats.get(part.ordinal());
		return GolemMaterialConfig.get().getCraftIngredient(mat.id());
	}


	@Nullable
	public static Ingredient getHealingMaterial(ItemStack stack) {
		if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return null;
		var mats = GolemHolder.getMaterial(stack);
		var type = holder.getEntityType();
		var part = type.getBodyPart();
		if (mats.size() <= part.ordinal()) return null;
		var mat = mats.get(part.ordinal());
		return GolemMaterialConfig.get().getRepairIngredient(mat.id());
	}

	public static GolemUpgrade getUpgrades(ItemStack stack) {
		return GolemItems.UPGRADE.getOrDefault(stack, GolemUpgrade.EMPTY);
	}

	public static Optional<GolemConfigKey> getGolemConfig(ItemStack stack) {
		return Optional.ofNullable(GolemItems.CONFIG_KEY.get(stack));
	}

	public static void setGolemConfig(ItemStack stack, UUID id, int color) {
		GolemItems.CONFIG_KEY.set(stack, new GolemConfigKey(id, color));
	}

	public static <T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> ItemStack setEntity(T entity) {
		GolemHolder<T, P> holder = GolemType.getGolemHolder(entity.getType());
		ItemStack stack = new ItemStack(holder);
		var config = entity.getConfigEntry(null);
		if (config != null) {
			setGolemConfig(stack, config.getID(), config.getColor());
		}
		GolemItems.HOLDER_MAT.set(stack, GolemHolderMaterial.parse(entity.getMaterials()));
		GolemItems.UPGRADE.set(stack, entity.getUpgrades());
		entity.validateGuardedData();
		var hp = entity.getGuardedDataImpl();
		CustomData.update(GolemItems.ENTITY.get(), stack, entity::saveToItem);
		setHealth(stack, hp);
		Optional.ofNullable(entity.getCustomName()).ifPresent(e -> stack.set(DataComponents.CUSTOM_NAME, e));
		return stack;
	}

	// ------ 傀儡组 ------

	/** 建组：把 {@code others} 精简成「物品 + 名字 + 配置卡」写进本物品。 */
	public static void setBonds(ItemStack stack, List<ItemStack> others, java.util.UUID groupId) {
		ArrayList<ItemStack> list = new ArrayList<>();
		for (ItemStack other : others) {
			// 只存"成员标识 + 名字 + 配置"就够了：真正的召唤是拿背包里那件实物，
			// 靠 itemId 匹配；不存其它成员的完整物品快照（里面那一大坨 golem_entity 用不到）。
			ItemStack mini = new ItemStack(other.getItem());
			var bond = GolemItems.BOND.get(other);
			if (bond != null) mini.set(GolemItems.BOND, new GolemBond(groupId, bond.itemId(), new ArrayList<>()));
			// 保留配置卡信息，否则成员筛选（ConfigCard）会失效
			var cfg = GolemItems.CONFIG_KEY.get(other);
			if (cfg != null) mini.set(GolemItems.CONFIG_KEY, cfg);
			// 必须走 getHoverName()：GolemHolder 重写了 getName()，按材料动态生成
			// 「Iron Humanoid Golem」这类名字，它<b>不在</b> CUSTOM_NAME 组件里。
			// 直接读 CUSTOM_NAME 会拿到 null，mini 就只剩物品默认名（内部名）。
			mini.set(DataComponents.CUSTOM_NAME, other.getHoverName().copy());
			list.add(mini);
		}
		var self = GolemItems.BOND.get(stack);
		// itemId 缺失时补一个：召唤要靠它匹配背包里那件实物
		var selfId = self == null || self.itemId() == null ? java.util.UUID.randomUUID() : self.itemId();
		GolemItems.BOND.set(stack, new GolemBond(groupId, selfId, list));
	}

	public static List<ItemStack> getBonds(ItemStack stack) {
		var bond = GolemItems.BOND.get(stack);
		if (bond == null) return List.of();
		return bond.others();
	}

	@Nullable
	public static java.util.UUID getBondId(ItemStack stack) {
		var bond = GolemItems.BOND.get(stack);
		return bond == null ? null : bond.groupId();
	}

	@Nullable
	public static java.util.UUID getBondItemId(ItemStack stack) {
		var bond = GolemItems.BOND.get(stack);
		return bond == null ? null : bond.itemId();
	}

	public static void setBondItemId(ItemStack stack, java.util.UUID itemId) {
		var bond = GolemItems.BOND.get(stack);
		// 没有组时也要能打 itemId：回收流程会先给每件物品发 itemId，再统一 setBonds
		GolemItems.BOND.set(stack, bond == null
				? new GolemBond(null, itemId, new ArrayList<>())
				: new GolemBond(bond.groupId(), itemId, bond.others()));
	}

	/**
	 * 解除组关系，但<b>保留 itemId</b>。
	 * <p>
	 * 与 1.20 的 {@code tag.remove(KEY_BOND_ID)} 对应：回收流程会先给每件物品发 itemId，
	 * 再复制出「已解除组」的副本作为 {@code others} 传给 setBonds；若这里把 itemId 一起清掉，
	 * others 里的成员就会丢失标识，召唤时再也匹配不到背包里那件实物。
	 */
	public static void clearBound(ItemStack stack) {
		var bond = GolemItems.BOND.get(stack);
		if (bond == null) return;
		// 只解除组关系，<b>必须保留 itemId</b>：回收流程先给每件物品发 itemId，
		// 再复制出「已解除组」的副本作为 others 传给 setBonds；
		// 若这里把 itemId 一起清掉，others 里的成员就丢失标识，召唤时匹配不到背包里的实物。
		GolemItems.BOND.set(stack, new GolemBond(null, bond.itemId(), new ArrayList<>()));
	}

	public static float getHealth(ItemStack stack) {
		return Optional.ofNullable(stack.get(GolemItems.ENTITY))
				.map(e -> e.getUnsafe()).map(e -> e.getFloat("Health")).orElse(-1f);
	}

	public static float getMaxHealth(ItemStack stack) {
		var entity = Optional.ofNullable(stack.get(GolemItems.ENTITY));
		if (entity.isPresent()) {
			AttributeInstance ins = null;
			for (var e : entity.get().getUnsafe().getList("attributes", Tag.TAG_COMPOUND)) {
				if (!(e instanceof CompoundTag t)) continue;
				if (t.getString("id").equals("minecraft:generic.max_health")) {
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
		return Optional.ofNullable(stack.get(GolemItems.ENTITY))
				.map(e -> e.getUnsafe().getCompound("NeoForgeData").getInt("GolemReforge"))
				.orElse(0);
	}

	public static void setReforge(ItemStack stack, int reforge) {
		var entity = Optional.ofNullable(stack.get(GolemItems.ENTITY));
		if (entity.isPresent()) {
			entity.get().update(tag -> {
				tag.getCompound("NeoForgeData").putInt("GolemReforge", reforge);
				for (var e : tag.getList("attributes", Tag.TAG_COMPOUND)) {
					if (!(e instanceof CompoundTag t)) continue;
					if (t.getString("id").equals("minecraft:generic.max_health")) {
						t.getList("modifiers", Tag.TAG_COMPOUND).removeIf(x ->
								x instanceof CompoundTag comp && comp.getString("id").equals(AbstractGolemEntity.REFORGE_ID.toString()));
					}
				}
			});

		}
	}

	public static void setHealth(ItemStack result, float health) {
		CustomData.update(GolemItems.ENTITY.get(), result, e -> e.putFloat("Health", health));
	}

	public static ItemStack toEntityIcon(ItemStack golem, ItemStack... equipments) {
		return GolemItems.DC_ICON.set(golem, new GolemIcon(new ArrayList<>(List.of(equipments))));
	}

	public ItemStack toEntityWithItem(ItemStack golem, ItemStack... equipments) {
		var ctx = new GolemEquipUtil(false, null);
		for (var e : equipments) {
			var ans = ctx.applyItemOnHolder(this, golem, e);
			if (!ans.isEmpty()) golem = ans;
		}
		return golem;
	}

	private final Val<? extends GolemType<T, P>> type;

	public GolemHolder(Properties props, Val<? extends GolemType<T, P>> type) {
		super(props.stacksTo(1));
		this.type = type;
		GolemType.GOLEM_TYPE_TO_ITEM.put(type.id(), this);
	}


	public float getInvHeal(ItemStack stack, Entity entity) {
		var data = GolemItems.ENTITY.get(stack);
		if (data == null) return 0;
		var health = getHealth(stack);
		var maxHealth = getMaxHealth(stack);
		if (health < maxHealth) {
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
			double heal = attr.getOrDefault(GolemTypes.GOLEM_REGEN.holder(), Pair.of(GolemTypes.STAT_REGEN.get(), 0d)).getSecond();
			var ctx = new GolemModifier.HealingContext(health, maxHealth, entity);
			for (var entry : modifiers.entrySet()) {
				heal = entry.getKey().onInventoryHealTick(heal, ctx, entry.getValue());
			}
			if (heal > 0) {
				return Math.min(maxHealth, (float) heal + health) - health;
			}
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
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		Level level = player.level();
		Vec3 pos = target.position();
		// 召唤到可骑乘实体上时不展开绑定组：避免一次右键放出一整组，并防止回收时吞掉手持物品
		if (summon(stack, level, pos, player, e -> e.checkRide(target), false)) {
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

	@Override
	public Component getName(ItemStack stack) {
		if (stack.has(DataComponents.CUSTOM_NAME)) return super.getName(stack);
		var golemType = type.get();
		if (golemType == null) return super.getName(stack);
		var auto = golemType.describeByMaterial(getMaterial(stack));
		return auto != null ? auto : super.getName(stack);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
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
		if (dim.width() * dim.width() * dim.height() > 64) return;
		Vec3 vec3 = golem.position().add(0.0D, (double) dim.height() / 2.0D, 0.0D);
		double xz = dim.width() - 1 + 1e-6;
		double y = dim.height() - 1 + 1e-6;
		VoxelShape voxelshape = Shapes.create(AABB.ofSize(vec3, xz, y, xz));
		var opt = level.findFreePosition(golem, voxelshape, vec3, dim.width(), dim.height(), dim.width());
		if (opt.isPresent()) pos = opt.get().add(0.0D, (double) (-dim.height()) / 2.0D, 0.0D);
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
		List<ItemStack> bounds = getBonds(stack);
		java.util.UUID bondId = getBondId(stack);
		var data = GolemItems.ENTITY.get(stack);
		if (data != null && getMaxHealth(stack) >= 0) {
			if (getHealth(stack) <= 0)
				return false;
			if (!level.isClientSide()) {
				AbstractGolemEntity<?, ?> golem = type.get().create(level, data.getUnsafe());
				UUID id = player == null ? null : player.getUUID();
				golem.updateAttributes(getMaterial(stack), getUpgrades(stack), id);
				setPos(level, golem, pos);
				getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.id(), e.color()));
				Optional.ofNullable(stack.get(DataComponents.CUSTOM_NAME)).ifPresent(golem::setCustomName);
				if (!golem.initMode(player)) {
					return false;
				}
				level.addFreshEntity(golem);
				stack.remove(GolemItems.ENTITY);
				stack.shrink(1);
				if (callback != null) {
					callback.accept(golem);
				}
				if (processBound) summonBound(stack, bounds, level, player, golem, bondId);
			}
			return true;
		}
		var mat = GolemItems.HOLDER_MAT.get(stack);
		if (mat != null) {
			if (!level.isClientSide()) {
				AbstractGolemEntity<?, ?> golem = type.get().create(level);
				setPos(level, golem, pos);
				UUID id = player == null ? null : player.getUUID();
				golem.onCreate(getMaterial(stack), getUpgrades(stack), id);
				getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.id(), e.color()));
				GolemEquipUtil.addItemsToGolem(golem, stack, true);
				Optional.ofNullable(stack.get(DataComponents.CUSTOM_NAME)).ifPresent(golem::setCustomName);
				if (!golem.initMode(player)) {
					return false;
				}
				level.addFreshEntity(golem);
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

	private static void summonBound(ItemStack main, List<ItemStack> bounds, Level level, @Nullable Player player,
									 AbstractGolemEntity<?, ?> mainGolem, @Nullable java.util.UUID bondId) {
		clearBound(main);
		if (bounds.isEmpty() || level.isClientSide()) return;
		List<AbstractGolemEntity<?, ?>> spawned = new ArrayList<>();
		spawned.add(mainGolem);
		for (ItemStack bound : bounds) {
			ItemStack actual = player == null ? bound.copy()
					: GolemTransportHandler.takeBondItem(player, bondId, getBondItemId(bound), main);
			if (actual.isEmpty()) continue;
			clearBound(actual);
			if (actual.getItem() instanceof GolemHolder<?, ?> holder) {
				holder.summon(actual, level, mainGolem.position(), player, spawned::add);
			}
		}
		// 组里只要有犬形（或带肩鞍的大型傀儡）就让其它成员骑上去
		AbstractGolemEntity<?, ?> mount = null;
		for (var e : spawned) {
			if (e instanceof dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity) {
				mount = e;
				break;
			}
			if (e instanceof dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity metal
					&& metal.hasShoulderSaddle()) {
				mount = e;
			}
		}
		if (mount != null) {
			for (var e : spawned) {
				if (e != mount) e.startRiding(mount);
			}
		}
	}

	@Nullable
	public T createDummy(ItemStack stack, Level level) {
		T golem;
		var data = GolemItems.ENTITY.get(stack);
		var mat = GolemItems.HOLDER_MAT.get(stack);
		if (data != null) {
			golem = type.get().create(level, data.getUnsafe());
			golem.updateAttributes(getMaterial(stack), getUpgrades(stack), null);
		} else if (mat != null) {
			golem = type.get().create(level);
			golem.onCreate(getMaterial(stack), getUpgrades(stack), null);
			GolemEquipUtil.addItemsToGolem(golem, stack, true);
		} else return null;
		getGolemConfig(stack).ifPresent(e -> golem.setConfigCard(e.id(), e.color()));
		Optional.ofNullable(stack.get(DataComponents.CUSTOM_NAME)).ifPresent(golem::setCustomName);
		return golem;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		if (GolemItems.DC_DISP_HP.get(stack) != null)
			return true;
		return getMaxHealth(stack) >= 0;
	}

	@Override
	public int getBarColor(ItemStack stack) {
		float f;
		Double hp = GolemItems.DC_DISP_HP.get(stack);
		if (hp != null) f = hp.floatValue();
		else {
			float health = getHealth(stack);
			float maxHealth = getMaxHealth(stack);
			f = Mth.clamp(health / maxHealth, 0f, 1f);
		}
		return Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		Double hp = GolemItems.DC_DISP_HP.get(stack);
		if (hp != null) {
			return Math.round(hp.floatValue() * 13.0F);
		}
		return Math.round(Mth.clamp(getHealth(stack) / getMaxHealth(stack), 0, 1) * 13.0F);
	}

	public GolemType<T, P> getEntityType() {
		return type.get();
	}

	public void fillItemCategory(CreativeModeTabModifier tab) {
		for (ResourceLocation rl : GolemMaterialConfig.get().getAllMaterials()) {
			if (!GolemMaterialConfig.anyApplicable(this, rl)) continue;
			ItemStack stack = new ItemStack(this);
			ArrayList<GolemHolderMaterial.Entry> mats = new ArrayList<>();
			for (P part : getEntityType().values()) {
				var mat = GolemMaterialConfig.mayApply(part.toItem(), rl) ? rl : getEntityType().defaultMaterial();
				mats.add(new GolemHolderMaterial.Entry(part.toItem(), mat));
			}
			tab.accept(GolemItems.HOLDER_MAT.set(stack, new GolemHolderMaterial(mats)));
		}
	}

	public ItemStack withUniformMaterial(ResourceLocation rl) {
		ItemStack stack = new ItemStack(this);
		ArrayList<GolemHolderMaterial.Entry> list = new ArrayList<>();
		for (P part : getEntityType().values()) {
			list.add(new GolemHolderMaterial.Entry(part.toItem(), rl));
		}
		return GolemItems.HOLDER_MAT.set(stack, new GolemHolderMaterial(list));
	}

	public int getRemaining(ArrayList<GolemMaterial> mats, GolemUpgrade upgrades) {
		int base = getEntityType().getUpgradeSlots();
		base += upgrades.extraSlot();
		for (var e : upgrades.upgradeItems()) {
			if (e.consumesSlot()) {
				base--;
			}
		}
		var modifiers = GolemMaterial.collectModifiers(mats, upgrades);
		var list = upgrades.upgradeItems();
		for (var ent : modifiers.entrySet()) {
			base += ent.getKey().addSlot(list, ent.getValue());
		}
		return base;
	}

	@Override
	public void onDestroyed(ItemEntity entity, DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			for (var e : getUpgrades(entity.getItem()).upgrades()) {
				entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), e.getDefaultInstance()));
			}
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> list, TooltipFlag flag) {
		if (flag.hasAltDown()) {
			NBTAnalytic.analyze(stack, list);
			return;
		}
		var level = ctx.level();
		if (!flag.hasShiftDown()) {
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
				var id = config.get().id();
				var color = config.get().color();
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
			var sorted = new ArrayList<>(upgrades.upgradeItems());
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
			var sorted = new ArrayList<>(upgrades.upgradeItems());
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
				if (size > 4 && level != null) {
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

}

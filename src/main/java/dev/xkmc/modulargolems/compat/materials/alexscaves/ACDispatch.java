package dev.xkmc.modulargolems.compat.materials.alexscaves;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.CandyCaneHookEntity;
import com.github.alexmodguy.alexscaves.server.entity.item.SeekingArrowEntity;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity;
import com.github.alexmodguy.alexscaves.server.item.CandyCaneHookItem;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.github.alexmodguy.alexscaves.server.item.ResistorShieldItem;
import com.github.alexmodguy.alexscaves.server.message.UpdateItemTagMessage;
import com.github.alexmodguy.alexscaves.server.misc.ACDamageTypes;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import dev.xkmc.modulargolems.compat.materials.alexscaves.client.ACClientEffects;
import dev.xkmc.modulargolems.compat.materials.alexscaves.client.MagneticWeaponLightningRenderer;
import dev.xkmc.modulargolems.compat.materials.alexscaves.client.RaygunBeamRenderer;
import dev.xkmc.modulargolems.compat.materials.alexscaves.modifier.PolarizeModifier;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.entity.impl.GolemUseItemHook;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.items.IItemHandler;

import java.util.UUID;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import dev.xkmc.l2library.serial.recipe.ConditionalRecipeWrapper;
import dev.xkmc.modulargolems.compat.materials.common.ModDispatch;
import dev.xkmc.modulargolems.events.event.GolemEquipItemEvent;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.data.RecipeGen;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ACDispatch extends ModDispatch {

	public static final String MODID = "alexscaves";

	@SubscribeEvent
	public static void onGolemAcidDamage(LivingAttackEvent event) {
		if (!(event.getEntity() instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (!golem.hasFlag(GolemFlags.ACID_IMMUNE)) return;
		if (event.getSource().is(ACDamageTypes.ACID)) event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onGolemEquip(GolemEquipItemEvent event) {
		if (event.getEntity().getModifiers().containsKey(ACCompatRegistry.ATOMIC.get())) {
			if (ACCompatRegistry.DUMMY_URANIUM.get().isValid(event.getStack())) {
				event.setSlot(event.getStack().getCount(), EquipmentSlot.OFFHAND);
			}
		}
		if (event.getEntity().getModifiers().containsKey(ACCompatRegistry.REFORMATION.get())) {
			if (ACCompatRegistry.DUMMY_IRON.get().isValid(event.getStack())) {
				event.setSlot(event.getStack().getCount(), EquipmentSlot.OFFHAND);
			}
		}
	}

	/** 正在开火的傀儡 id，用来只播一次"开始使用"音效。 */
	private static final Set<Integer> RAYGUN_ACTIVE = new HashSet<>();
	/**
	 * 射线枪的充能（{@code ChargeUsed}）、蓄力进度（{@code UseTime}）和光束终点（{@code RayX/Y/Z}）
	 * 全部只写在<b>客户端</b>那份 ItemStack 的 tag 里（{@code RaygunItem} 的 {@code onUseTick} /
	 * {@code inventoryTick} 客户端分支）。原版玩家靠松手时的 {@code releaseUsing} 把它们发回服务端。
	 * <p>
	 * 傀儡不松手就一直用下去，服务端那份 tag 永远停在旧值；而装备每 tick 都参与
	 * {@code Mob#detectEquipmentUpdates} 的比较，一旦两边不一致，同步包就会把客户端改过的 tag
	 * 整个覆盖回旧值——表现为「充能涨一下又变回去」「光束永远不出现」（{@code UseTime} 到不了 5、
	 * {@code RayX/Y/Z} 被抹掉）。
	 * <p>
	 * 这里在客户端每 tick 把 tag 推回服务端，让两边始终一致，同步就不再覆盖任何东西。
	 * 只在「正在使用 + 手里是射线枪」时发包，开销可忽略。
	 */
	private static void syncUsingRaygunTag(AbstractGolemEntity<?, ?> golem) {
		if (!golem.level().isClientSide || !golem.isUsingItem()) {
			RAYGUN_ACTIVE.remove(golem.getId());
			return;
		}
		ItemStack use = golem.getUseItem();
		if (use.isEmpty()) {
			RAYGUN_ACTIVE.remove(golem.getId());
			return;
		}
		if (!(use.getItem() instanceof RaygunItem)) {
			RAYGUN_ACTIVE.remove(golem.getId());
			return;
		}
		if (RAYGUN_ACTIVE.add(golem.getId())) {
			// 原版在 RaygunItem#use 里播这个音效，傀儡不走 use()，这里补一次。
			golem.level().playLocalSound(golem.getX(), golem.getY(), golem.getZ(),
					ACSoundRegistry.RAYGUN_START.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
		}
		// UseTime 的推进与 PrevUseTime 对齐已由 MobWeaponAPI 的 UseTimeAnimation 系统接管；
		// 这里只负责把客户端那份 tag（充能 / 光束终点 / 进度）推回服务端。
		AlexsCaves.sendMSGToServer(new UpdateItemTagMessage(golem.getId(), use));
	}

	/**
	 * 射线枪充能耗尽后用铀棒装填，等价于原版 {@code RaygunItem#use} 里的换弹分支
	 * （那条只接受 {@code Player} 且从玩家背包找弹药，傀儡走不到）。
	 * <p>
	 * 查找方式和口香糖枪一致：走物品处理器能力而不是只看双手——傀儡的
	 * {@code CombinedInvWrapper} 把双手、装备槽和<b>专门的弹药槽</b>都聚合进同一个
	 * {@code IItemHandler}，这样放在弹药槽里的铀棒也能被找到。
	 */
	private static void reloadRaygun(AbstractGolemEntity<?, ?> golem) {
		ItemStack main = golem.getItemBySlot(EquipmentSlot.MAINHAND);
		if (!(main.getItem() instanceof RaygunItem)) return;
		if (RaygunItem.hasCharge(main)) return;
		var handler = golem.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve();
		if (handler.isEmpty()) return;
		IItemHandler inv = handler.get();
		for (int slot = 0; slot < inv.getSlots(); slot++) {
			ItemStack s = inv.getStackInSlot(slot);
			if (s.isEmpty() || !RaygunItem.AMMO.test(s)) continue;
			// 用 extractItem 而不是 s.shrink(1)：capability 返回的不一定是可写回的栈
			// （CombinedInvWrapper 之类返回副本），shrink 只改副本 → 弹药永远扣不掉 →
			// hasAmmo 恒为真 → checkSwitch 反复切手。口香糖枪是同一个坑。
			inv.extractItem(slot, 1, false);
			RaygunItem.setCharge(main, 0);
			golem.level().playSound(null, golem.getX(), golem.getY(), golem.getZ(),
					ACSoundRegistry.RAYGUN_RELOAD.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
			return;
		}
	}


	/**
	 * 阻尼盾的 {@code ARROW_INDUCTING} 附魔：格挡箭矢时把它变成追踪箭反弹回去。
	 * <p>
	 * 原版在 {@code CommonEvents#livingAttack} 里实现，条件写死了 {@code event.getEntity() instanceof Player}
	 * 且 {@code isBlocking()} —— 傀儡不格挡、也不是 {@code Player}，这段永远不执行。
	 * <p>
	 * 傀儡的"格挡"是 MG 自己复刻的极化效果，没有 vanilla 的 blocking 状态，所以这里放宽成
	 * "主手或副手持有带该附魔的阻尼盾"，效果与原版一致。
	 */
	@SubscribeEvent
	public static void onGolemArrowBlocked(LivingAttackEvent event) {
		if (!(event.getEntity() instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)) return;
		ItemStack shield = findShield(golem);
		if (shield.isEmpty()) return;
		if (shield.getEnchantmentLevel(ACEnchantmentRegistry.ARROW_INDUCTING.get()) <= 0) return;
		if (arrow.getType() == ACEntityRegistry.SEEKING_ARROW.get()) return;
		SeekingArrowEntity seeking = new SeekingArrowEntity(golem.level(), golem);
		seeking.copyPosition(arrow);
		seeking.setDeltaMovement(arrow.getDeltaMovement().scale(-0.4D));
		seeking.setYRot(arrow.getYRot() + 180.0F);
		golem.level().addFreshEntity(seeking);
		arrow.discard();
	}

	/** 找到傀儡身上带附魔判定用的阻尼盾（主手或副手）。 */
	private static ItemStack findShield(AbstractGolemEntity<?, ?> golem) {
		ItemStack main = golem.getItemBySlot(EquipmentSlot.MAINHAND);
		if (main.getItem() instanceof ResistorShieldItem) return main;
		ItemStack off = golem.getItemBySlot(EquipmentSlot.OFFHAND);
		return off.getItem() instanceof ResistorShieldItem ? off : ItemStack.EMPTY;
	}
	/**
	 * 拐杖糖钩锁：钩子消失后清理物品 NBT 里的 {@code LastLaunchedHookUUID}。
	 * <p>
	 * {@code CandyCaneHookItem#isActive()} 只看这个 UUID 存不存在，所以不清的话物品会永远停在
	 * "已扔出"状态。玩家版靠 {@code inventoryTick} 里"物品不在手上就收线"那条自动清理，
	 * 傀儡的装备槽不走背包 tick，必须自己补。
	 * <p>
	 * 必须每 tick 对所有槽位跑一遍，而不是只在 {@code trigger()} 里清：傀儡换到近战武器后
	 * 钩锁的 behavior 根本不会被调用，残留就永远清不掉。
	 */
	private static void cleanupHookNbt(AbstractGolemEntity<?, ?> golem) {
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack stack = golem.getItemBySlot(slot);
			if (!(stack.getItem() instanceof CandyCaneHookItem)) continue;
			if (!CandyCaneHookItem.isActive(stack)) continue;
			UUID uuid = CandyCaneHookItem.getLaunchedHookUUID(stack);
			Entity hook = uuid != null && golem.level() instanceof ServerLevel serverLevel
					? serverLevel.getEntity(uuid) : null;
			// 钩子已经不在了（消失 / 被回收 / 击杀后消散）→ 清掉 NBT
			if (hook instanceof CandyCaneHookEntity caneHook && caneHook.isAlive()) continue;
			CandyCaneHookItem.setLastLaunchedHookUUID(stack, null);
			CandyCaneHookItem.setReelingIn(stack, false);
		}
	}
	/**
	 * 灭绝长矛蓄力时的"洞穴角龙灵魂护盾"。
	 * <p>
	 * 原版在 {@code CommonEvents#livingHurt} 里实现：{@code event.getEntity() instanceof Player} 且手持
	 * 长矛时，消耗最近的一个 {@code GROTTOCERATOPS} 龙灵并取消伤害。傀儡不是 {@code Player}，
	 * 条件直接跳过，于是蓄力期间完全吃伤害。这里按同样的规则补一份。
	 */
	@SubscribeEvent
	public static void onGolemHurt(LivingDamageEvent event) {
		if (!(event.getEntity() instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (!golem.getUseItem().is(ACItemRegistry.EXTINCTION_SPEAR.get())) return;
		if (!consumeGrottoGhost(golem)) return;
		event.setCanceled(true);
		golem.level().playSound(null, golem.getX(), golem.getY(), golem.getZ(),
				SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	/** 消耗离傀儡最近的一个蓄力龙灵；没有可消耗的返回 false。 */
	private static boolean consumeGrottoGhost(AbstractGolemEntity<?, ?> golem) {
		DinosaurSpiritEntity closest = null;
		for (DinosaurSpiritEntity spirit : golem.level().getEntitiesOfClass(DinosaurSpiritEntity.class,
				golem.getBoundingBox().inflate(30, 30, 30))) {
			if (golem.getUUID().equals(spirit.getPlayerUUID())
					&& spirit.getDinosaurType() == DinosaurSpiritEntity.DinosaurType.GROTTOCERATOPS
					&& !spirit.isFading()) {
				if (closest == null || closest.distanceTo(golem) > spirit.distanceTo(golem)) {
					closest = spirit;
				}
			}
		}
		if (closest == null) return false;
		closest.setFading(true);
		return true;
	}

	@SubscribeEvent
	public static void onGolemAiStep(LivingEvent.LivingTickEvent event) {
		if (!(event.getEntity() instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (!golem.level().isClientSide) {
			reloadRaygun(golem);
			cleanupHookNbt(golem);
		}
		// 主手、副手都算：主手举盾同样能格挡，没理由只认副手。
		boolean holdingShield = golem.getItemBySlot(EquipmentSlot.MAINHAND).getItem() instanceof ResistorShieldItem
				|| golem.getItemBySlot(EquipmentSlot.OFFHAND).getItem() instanceof ResistorShieldItem;
		if (!holdingShield) return;
		// 已经有极化 modifier 的傀儡不重复执行（它自己的 onClientTick / onAiStep 会跑）
		if (golem.getModifiers().containsKey(ACCompatRegistry.POLARIZE.get())) return;
		if (golem.level().isClientSide) {
			// 客户端音效 + 护盾闪电粒子全在 ACClientEffects 里（客户端专属），
			// 经 DistExecutor 间接调用，服务端加载本类时不会去解析客户端类。
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ACClientEffects.shieldGolemTick(golem));
			return;
		}
		if (!golem.isAggressive()) return;
		PolarizeModifier.runOnce(golem, 1);
	}

	public ACDispatch() {
		ACCompatRegistry.register();
		MinecraftForge.EVENT_BUS.register(ACDispatch.class);
		// 必须挂在 tickClientUseItem 之后：挂 tick 开头会拿到上一 tick 的 tag，被服务端同步拉回去形成死循环
		GolemUseItemHook.HANDLERS.add(ACDispatch::syncUsingRaygunTag);
		// AC 的射线枪/方铅护手 UseTime 有专属单写入者，客户端跳过通用 inventoryTick（见 MGTagGen.SKIP_INVENTORY_TICK）
		// 第一人称补画傀儡射线枪光束：AC 的 postRenderLiving 只在非第一人称时画其它实体
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> MagneticWeaponLightningRenderer::register);
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> RaygunBeamRenderer::register);
	}
	public void genLang(RegistrateLangProvider pvd) {
		pvd.add("golem_material." + MODID + ".candy", "Candy");
		pvd.add("golem_material." + MODID + ".magnetic", "Magnetic");
		pvd.add("golem_material." + MODID + ".nuclear", "Nuclear");
	}

	@Override
	public void genRecipe(RegistrateRecipeProvider pvd) {


		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC,
								ACCompatRegistry.REPAIR_CANDY.get())::unlockedBy,
						ACItemRegistry.CARAMEL.get())
				.pattern("BBB").pattern("CDC").pattern("AAA")
				.define('A', ACBlockRegistry.FROSTED_GINGERBREAD_BLOCK.get())
				.define('B', ACBlockRegistry.CANDY_CANE_BLOCK.get())
				.define('C', ACItemRegistry.CARAMEL.get())
				.define('D', ACBlockRegistry.LICOROOT.get())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC,
								ACCompatRegistry.CRAFT_CANDY.get(), 3)::unlockedBy,
						ACItemRegistry.RADIANT_ESSENCE.get().asItem())
				.pattern("GBG").pattern("ZCZ").pattern("AAA")
				.define('A', ACCompatRegistry.REPAIR_CANDY.get())
				.define('B', ACItemRegistry.GUMBALL_PILE.get())
				.define('G', ACBlockRegistry.SUGAR_GLASS.get())
				.define('Z', ACItemRegistry.HOT_CHOCOLATE_BOTTLE.get())
				.define('C', ACItemRegistry.RADIANT_ESSENCE.get())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC,
								ACCompatRegistry.REPAIR_MAGNETIC.get())::unlockedBy,
						ACItemRegistry.SCARLET_NEODYMIUM_INGOT.get())
				.pattern("SBC").pattern("BCB").pattern("CBA")
				.define('A', ACItemRegistry.AZURE_NEODYMIUM_INGOT.get())
				.define('S', ACItemRegistry.SCARLET_NEODYMIUM_INGOT.get())
				.define('B', ACItemRegistry.FERROUSLIME_BALL.get())
				.define('C', ACBlockRegistry.PACKED_GALENA.get())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC,
								ACCompatRegistry.CRAFT_MAGNETIC.get(), 3)::unlockedBy,
						ACBlockRegistry.HEART_OF_IRON.get().asItem())
				.pattern("ANA").pattern("TCT").pattern("ANA")
				.define('A', ACCompatRegistry.REPAIR_MAGNETIC.get())
				.define('T', ACItemRegistry.TELECORE.get())
				.define('N', ACItemRegistry.NOTOR_COMPONENT.get())
				.define('C', ACBlockRegistry.HEART_OF_IRON.get())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));

		RecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC,
								ACCompatRegistry.CRAFT_NUCLEAR.get(), 3)::unlockedBy,
						ACBlockRegistry.HEART_OF_IRON.get().asItem())
				.pattern("AAA").pattern("CDC").pattern("BBB")
				.define('A', ACItemRegistry.POLYMER_PLATE.get())
				.define('B', ACItemRegistry.CHARRED_REMNANT.get())
				.define('C', ACBlockRegistry.URANIUM_ROD.get())
				.define('D', ACItemRegistry.FISSILE_CORE.get())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));

		safeUpgrade(pvd, new ShapelessRecipeBuilder(RecipeCategory.MISC,
						ACCompatRegistry.UPGRADE_ATOMIC_BREATH.get(), 1)::unlockedBy,
						ACBlockRegistry.NUCLEAR_BOMB.get().asItem())
				.requires(GolemItems.EMPTY_UPGRADE.get())
				.requires(ACBlockRegistry.TREMORZILLA_EGG.get().asItem())
				.requires(ACBlockRegistry.NUCLEAR_BOMB.get().asItem())
				.save(ConditionalRecipeWrapper.mod(pvd, MODID));
	}

	@Override
	public ConfigDataProvider getDataGen(DataGenerator gen) {
		return new ACConfigGen(gen);
	}

}

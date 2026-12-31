package dev.xkmc.modulargolems.events;

import dev.xkmc.modulargolems.content.capability.GolemConfigCapability;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.entity.targeting.TargetManager;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.modifier.special.GuardianRescueModifier;
import dev.xkmc.modulargolems.content.item.card.ClickEntityFilterCard;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.registrate.GolemModifiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ModularGolems.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModifierEventListeners {

	@SubscribeEvent
	public static void leaveLevel(ServerStoppedEvent event) {
		TargetManager.clear();
	}

	@SubscribeEvent
	public static void tickLevel(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		var server = event.getServer();
		if (server.overworld().getGameTime() % 100 == 0)
			TargetManager.prune();
	}

	@SubscribeEvent
	public static void onGolemSpawn(EntityJoinLevelEvent event) {
		// 首先检查事件是否发生在客户端，如果是，则直接返回，不执行任何逻辑
		if (event.getLevel().isClientSide()) return;
		// 检查事件中的实体是否为AbstractGolemEntity的实例
		if (event.getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			// 遍历该傀儡的所有修饰符（modifiers），并调用每个修饰符的onGolemSpawn方法，传入傀儡实例和修饰符的值，以便对傀儡的属性进行初始化或修改
			entity.getModifiers().forEach((k, v) -> k.onGolemSpawn(entity, v));
		}
	}

	/**
	 * 武器命中音效：照 eeeab 的做法挂在原生 {@code LivingHurtEvent} 上——
	 * 它们的 {@code ServerEventHandler#onLivingEntityHurt} 就是在这里判断攻击者主手物品、
	 * 再 {@code playSound}。不要用 l2damagetracker 的 {@code AttackCache} 回调，那条链路
	 * 要求 {@code source.is(L2DamageTypes.DIRECT)} 且只在特定 Stage 派发，实测拿不到。
	 */
	@SubscribeEvent
	public static void onWeaponMeleeHit(LivingHurtEvent event) {
		if (event.getEntity().level().isClientSide()) return;
		if (!(event.getSource().getEntity() instanceof MetalGolemEntity golem)) return;
		// 只处理「武器挥击」造成的伤害。这条事件挂的是通用 LivingHurtEvent，
		// 技能 / 爆炸 / 反伤 / 范围伤害都会进来；若不筛，拿着戍卫战斧放任何技能都会响战斧命中声。
		// 挥击标记由 MetalGolemEntity#doHurtTarget 在结算前后置位/复位。
		if (!golem.isMeleeSwingActive()) return;
		ItemStack stack = golem.getMainHandItem();
		if (stack.getItem() instanceof IAttackListenerWeapon weapon) {
			weapon.onMeleeHit(golem, stack, event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onHurtPre(LivingHurtEvent event) {
		DamageSource source = event.getSource();
		if (source.getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			entity.getModifiersExtended().forEach((k, v) -> k.onHurtTarget(entity, event, v));
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onAttackPre(LivingAttackEvent event) {
		if (event.getSource().getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			if (!entity.canAttack(event.getEntity())) {
				event.setCanceled(true);
				return;
			}
			entity.getModifiersExtended().forEach((k, v) -> k.onAttackTarget(entity, event, v));
		}
	}

	@SubscribeEvent
	public static void onAttacked(LivingAttackEvent event) {
		if (event.getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			entity.getModifiersExtended().forEach((k, v) -> k.onAttacked(entity, event, v));
		}
	}

	/**
	 * 霸体：免疫原版 knockback 通道产生的击退/击飞
	 * （近战附魔、多数模组攻击的 knockback 调用都会经过这里）。
	 */
	@SubscribeEvent
	public static void onKnockBack(LivingKnockBackEvent event) {
		if (event.getEntity() instanceof AbstractGolemEntity<?, ?> golem
				&& golem.isSuperBody()) {
			event.setCanceled(true);
		}
	}

	/** 霸体：免疫其他生物的抓取/叼起（灾变 boss 的投技都是把目标变成自己的乘客）。 */
	@SubscribeEvent
	public static void onEntityMount(EntityMountEvent event) {
		if (!event.isMounting()) return;
		if (event.getEntityMounting() instanceof AbstractGolemEntity<?, ?> golem
				&& golem.blocksForcedRiding(event.getEntityBeingMounted())) {
			event.setCanceled(true);
		}
	}

	/** 单骑救主：所有者受击时让带该升级的傀儡赶来救驾（服务端判定在 modifier 内）。 */
	@SubscribeEvent
	public static void onOwnerAttacked(LivingAttackEvent event) {
		if (event.getEntity() instanceof Player player) {
			GuardianRescueModifier.onOwnerAttacked(player, event);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onHurtPost(LivingHurtEvent event) {
		if (event.getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			entity.getModifiersExtended().forEach((k, v) -> k.onHurt(entity, event, v));
		}
	}

	@SubscribeEvent
	public static void onDamaged(LivingDamageEvent event) {
		if (event.getEntity() instanceof AbstractGolemEntity<?, ?> entity) {
			entity.getModifiersExtended().forEach((k, v) -> k.onDamaged(entity, event, v));

			// 冲锋中的傀儡由技能自己减伤，但技能只认自己的拥有者：
			// 同乘的另一只傀儡和骑乘者仍要在这里减伤
			DogGolemEntity mount = entity instanceof DogGolemEntity self ? self
					: entity.getVehicle() instanceof DogGolemEntity ride ? ride : null;
			if (mount != null && mount.isMountCharging()) {
				ChargeHelper.Instance rider = mount.getChargeRider();
				ChargeHelper.Instance own = mount.getChargeMount();
				boolean covered = entity == mount
						? own != null && own.owner() == mount
						: rider != null && rider.owner() == entity;
				if (!covered) {
					event.setAmount(event.getAmount() * ChargeHelper.CHARGE_DAMAGE_MULT);
				}
			}
		} else if (event.getEntity() instanceof Player player
				&& player.getVehicle() instanceof DogGolemEntity mount && mount.isMountCharging()) {
			// 骑乘者算作其所驾身体的一部分
			event.setAmount(event.getAmount() * ChargeHelper.CHARGE_DAMAGE_MULT);
		}
	}

	@SubscribeEvent
	public static void onKillTarget(LivingDeathEvent event) {
		if (event.getSource().getEntity() instanceof AbstractGolemEntity<?, ?> golem) {
			golem.getModifiersExtended().forEach((k, v) -> k.onKillTarget(golem, event.getEntity(), event, v));
		}
	}


	@SubscribeEvent
	public static void onExplosion(ExplosionEvent.Detonate event) {
		var direct = event.getExplosion().getDirectSourceEntity();
		var owner = event.getExplosion().getIndirectSourceEntity();
		if (direct != null && (owner instanceof AbstractGolemEntity<?, ?> golem)) {
			event.getAffectedBlocks().clear();
			event.getAffectedEntities().removeIf(e -> {
				if (e instanceof ItemEntity) return true;
				if (e instanceof LivingEntity le) {
					if (!golem.canAttack(le)) return true;
				}
				if (e instanceof TraceableEntity proj) {
					return proj.getOwner() == golem;
				}
				return false;
			});
		}
		for (var e : event.getAffectedEntities()) {
			// 如果有傀儡实体
			if (e instanceof AbstractGolemEntity<?, ?> golem) {
				// 且实体有爆炸抗性修饰符,并且其值大于0，则取消爆炸对所有方块的影响
				if (golem.getModifiersExtended().getOrDefault(GolemModifiers.EXPLOSION_RES.get(), 0) > 0) {
					event.getAffectedBlocks().clear();
					return;
				}
			}
		}
	}

	@SubscribeEvent
	public static void onEntityJoinWorld(EntityJoinLevelEvent event) {
		if (!MGConfig.COMMON.doEnemyAggro.get()) return;
		if (event.getEntity() instanceof Mob mob && !event.getLevel().isClientSide()) {
			if (mob instanceof Enemy && !(mob instanceof Creeper)) {
				int priority = 0;
				TargetGoal ans = null;
				for (var goal : mob.targetSelector.getAvailableGoals()) {
					if (goal.getGoal() instanceof NearestAttackableTargetGoal<?> target) {
						if (target.targetType == IronGolem.class) {
							priority = goal.getPriority();
							ans = new NearestAttackableTargetGoal<>(mob, AbstractGolemEntity.class,
									target.randomInterval, target.mustSee, target.mustReach,
									e -> e instanceof AbstractGolemEntity<?, ?> golem && !golem.isHostile());
							break;
						}
					}
				}
				if (ans != null) {
					mob.targetSelector.addGoal(priority, ans);
				}
			}
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onLivingDrop(LivingDropsEvent event) {
		// 检查掉落物品的来源是否为AbstractGolemEntity实例
		if (event.getSource().getEntity() instanceof AbstractGolemEntity<?, ?> e) {
			// 进一步检查该傀儡是否具有拾取掉落物的标志（GolemFlags.PICKUP）
			if (e.hasFlag(GolemFlags.PICKUP)) {
				// 如果具有，则将所有掉落物移动到该傀儡所在的位置
				event.getDrops().forEach(x -> x.moveTo(e.position()));
			}
		}
	}

	@SubscribeEvent
	public static void onAttachLevelCapabilities(AttachCapabilitiesEvent<Level> event) {
		if (event.getObject() instanceof ServerLevel level) {
			if (level.dimension() == Level.OVERWORLD) {
				event.addCapability(new ResourceLocation(ModularGolems.MODID, "command"),
						new GolemConfigCapability(level));
			}
		}
	}

	@SubscribeEvent
	public static void onTargetCardClick(PlayerInteractEvent.EntityInteract event) {
		if (event.getItemStack().getItem() instanceof ClickEntityFilterCard<?>) {
			if (event.getTarget() instanceof LivingEntity le) {
				event.setCancellationResult(event.getItemStack().interactLivingEntity(event.getEntity(),
						le, event.getHand()));
				event.setCanceled(true);
			}
		}
	}

	@SubscribeEvent
	public static void onMobGrief(EntityMobGriefingEvent event) {
		var e = event.getEntity();
		if (e instanceof TraceableEntity te) e = te.getOwner();
		if (e instanceof AbstractGolemEntity<?, ?> golem && !golem.isHostile())
			event.setResult(Event.Result.DENY);
	}

}

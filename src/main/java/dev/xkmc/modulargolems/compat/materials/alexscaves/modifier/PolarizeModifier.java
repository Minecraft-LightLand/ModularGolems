package dev.xkmc.modulargolems.compat.materials.alexscaves.modifier;

import dev.xkmc.modulargolems.compat.materials.alexscaves.client.ACClientEffects;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

public class PolarizeModifier extends GolemModifier {

	public static double range(int lv) {
		return (4 + lv) * 0.2 * MGConfig.COMMON.polarizeRange.get();
	}

	public static double damage(int lv) {
		return (1 + lv) / 2f * MGConfig.COMMON.polarizeDamage.get();
	}

	public static double force() {
		return MGConfig.COMMON.polarizeForce.get();
	}

	public PolarizeModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	/**
	 * 客户端循环音 + 护盾闪电粒子。这些只能在客户端跑，而且引用了客户端专属的
	 * {@code GolemPolarizeSound}（继承 {@code AbstractTickableSoundInstance}），
	 * 所以通过 {@link DistExecutor} 间接调用 {@link ACClientEffects}，
	 * 避免服务端加载本类时去解析客户端类而崩溃。
	 */
	@Override
	public void onClientTick(AbstractGolemEntity<?, ?> golem, int level) {
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ACClientEffects.polarizeTick(golem, level));
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		runAiStep(golem, level);
	}

	private static void runAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		var target = golem.getTarget();
		if (target == null) return;
		boolean dmg = golem.tickCount % 10 == 0;
		float damage = (float) damage(level);
		double r = range(level);
		boolean ranged = golem.isInRangedMode() || golem.hasRangeAttack();
		var aabb = golem.getBoundingBox().inflate(r);
		List<LivingEntity> list = golem.level().getEntities(EntityTypeTest.forClass(LivingEntity.class), aabb,
				e -> e != golem && GolemTargetUtil.canTarget(golem, e));
		Vec3 pos = golem.position().add(0, golem.getBbHeight() / 2, 0);
		Vec3 forward = target.position().add(0, target.getBbHeight() / 2, 0).subtract(pos);
		forward = forward.length() < 1 ? golem.getForward().normalize() : forward.normalize();
		double val = golem.getAttributeValue(ForgeMod.ENTITY_REACH.get()) * 0.8;
		if (val < 1) val = 1;
		forward = forward.scale(val);
		for (var e : list) {
			Vec3 tar = e.position().add(0, e.getBbHeight() / 2, 0);
			if (tar.distanceTo(pos) > r) continue;
			Vec3 dir;
			if (ranged) {
				dir = tar.subtract(pos);
				if (dir.length() > 1) dir = dir.normalize();
			} else {
				dir = pos.add(forward).subtract(tar);
			}
			if (dir.length() > 1) dir = dir.normalize();
			dir = dir.scale(force());
			e.push(dir.x, dir.y, dir.z);
			if (dmg) e.hurt(golem.damageSources().mobAttack(golem), damage);
		}
	}

	/**
	 * 不依赖 modifier 挂载，直接执行一次极化效果（服务端）。
	 * <p>
	 * 供阻尼盾等「临时获得极化」的场景使用：与 {@link #onAiStep} 同一套公式，
	 * 区别只在于 level 由调用方给定。客户端表现走 {@link ACClientEffects#shieldGolemTick}。
	 */
	public static void runOnce(AbstractGolemEntity<?, ?> golem, int level) {
		runAiStep(golem, level);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		int num = (int) Math.round(damage(v));
		var val = Component.literal("" + num).withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", val).withStyle(ChatFormatting.GREEN));
	}

}

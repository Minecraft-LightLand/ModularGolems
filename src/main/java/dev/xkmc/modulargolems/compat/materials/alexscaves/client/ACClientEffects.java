package dev.xkmc.modulargolems.compat.materials.alexscaves.client;

import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.item.ResistorShieldItem;
import dev.xkmc.modulargolems.compat.materials.alexscaves.ACCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.alexscaves.modifier.PolarizeModifier;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;

/**
 * Alex 洞穴兼容里所有<b>客户端专属</b>的音效 / 粒子表现都收在这里。
 * <p>
 * 之所以要单独一个类：{@link GolemPolarizeSound} / {@link AtomicBeamSound} 继承
 * {@code AbstractTickableSoundInstance}（{@code net.minecraft.client.*}），
 * 专用服务端根本没有这些类。之前 {@code ACDispatch} / {@code PolarizeModifier} /
 * {@code AtomicBreathModifier} 这些服务端也会加载的类直接在方法体里 new / 调用了它们，
 * 服务端链接/校验这些类时会去解析客户端类，导致 {@code NoClassDefFoundError} 崩溃。
 * <p>
 * 现在这些 common 类只通过 {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)} 间接调用本类，
 * 服务端不会加载本类，问题消除。
 */
@OnlyIn(Dist.CLIENT)
public class ACClientEffects {

	/** 磁力极化循环音，按实体 id 索引。 */
	private static final Map<Integer, GolemPolarizeSound> POLARIZE_SOUNDS = new HashMap<>();
	/** 阻尼盾循环音，按实体 id 索引。 */
	private static final Map<Integer, GolemPolarizeSound> SHIELD_SOUNDS = new HashMap<>();

	/** 原子吐息光束循环音。 */
	public static void atomicBeamTick(AbstractGolemEntity<?, ?> golem) {
		AtomicBeamSound.update(golem);
	}

	/** 磁力极化的客户端表现：循环音 + 护盾闪电粒子。 */
	public static void polarizeTick(AbstractGolemEntity<?, ?> golem, int level) {
		boolean ranged = golem.isInRangedMode() || golem.hasRangeAttack();
		updatePolarizeSound(golem, ranged);
		if (golem.tickCount % 5 != 0) return;
		if (!golem.isAggressive()) return;
		double r = PolarizeModifier.range(level);
		Vec3 src = golem.position().add(0.0, 0.2, 0.0);
		float particleMax = (float) (5 + golem.getRandom().nextInt(5));
		for (int particles = 0; (float) particles < particleMax; ++particles) {
			Vec3 dst = new Vec3(
					(golem.getRandom().nextFloat() - 0.5) * 0.3,
					(golem.getRandom().nextFloat() - 0.5) * 0.3,
					(r * 0.5F + r * 0.5F * golem.getRandom().nextFloat())
			).yRot((float) ((particles / particleMax) * Math.PI * 2.0)).add(src);
			if (!ranged) {
				golem.level().addParticle(ACParticleRegistry.SCARLET_SHIELD_LIGHTNING.get(),
						dst.x, dst.y, dst.z, src.x, src.y, src.z);
			} else {
				golem.level().addParticle(ACParticleRegistry.AZURE_SHIELD_LIGHTNING.get(),
						src.x, src.y, src.z, dst.x, dst.y, dst.z);
			}
		}
	}

	private static void updatePolarizeSound(AbstractGolemEntity<?, ?> golem, boolean ranged) {
		GolemPolarizeSound sound = POLARIZE_SOUNDS.get(golem.getId());
		if (!golem.isAlive() || golem.isRemoved() || !golem.isAggressive()) {
			if (sound != null) {
				sound.stopSound();
				POLARIZE_SOUNDS.remove(golem.getId());
			}
			return;
		}
		if (sound != null && sound.isAzure() == ranged) return;
		if (sound != null) sound.stopSound();
		GolemPolarizeSound created = new GolemPolarizeSound(golem, ranged,
				g -> g.getModifiers().containsKey(ACCompatRegistry.POLARIZE.get()));
		POLARIZE_SOUNDS.put(golem.getId(), created);
		Minecraft.getInstance().getSoundManager().play(created);
	}

	/** 阻尼盾（没有极化 modifier 的临时极化）的客户端表现：循环音 + 护盾闪电粒子。 */
	public static void shieldGolemTick(AbstractGolemEntity<?, ?> golem) {
		playShieldSound(golem);
		polarizeTick(golem, 1);
	}

	private static void playShieldSound(AbstractGolemEntity<?, ?> golem) {
		ItemStack shield = ItemStack.EMPTY;
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
			ItemStack s = golem.getItemBySlot(slot);
			if (s.getItem() instanceof ResistorShieldItem) {
				shield = s;
				break;
			}
		}
		if (shield.isEmpty() || !golem.isAggressive()) {
			GolemPolarizeSound old = SHIELD_SOUNDS.remove(golem.getId());
			if (old != null) old.stopSound();
			return;
		}
		boolean azure = !ResistorShieldItem.isScarlet(shield);
		GolemPolarizeSound sound = SHIELD_SOUNDS.get(golem.getId());
		if (sound != null && sound.isAzure() == azure) return;
		if (sound != null) sound.stopSound();
		GolemPolarizeSound created = new GolemPolarizeSound(golem, azure, g -> g.isAggressive() && hasShield(g));
		SHIELD_SOUNDS.put(golem.getId(), created);
		Minecraft.getInstance().getSoundManager().play(created);
	}

	private static boolean hasShield(AbstractGolemEntity<?, ?> golem) {
		return golem.getItemBySlot(EquipmentSlot.MAINHAND).getItem() instanceof ResistorShieldItem
				|| golem.getItemBySlot(EquipmentSlot.OFFHAND).getItem() instanceof ResistorShieldItem;
	}

}

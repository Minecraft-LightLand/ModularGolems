package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.eeeab.eeeabsmobs.client.particle.lib.AdvancedParticleBase;
import com.eeeab.eeeabsmobs.client.particle.lib.AnimData;
import com.eeeab.eeeabsmobs.client.particle.lib.component.ParticleComponent;
import com.eeeab.eeeabsmobs.client.particle.lib.component.RibbonComponent;
import com.eeeab.eeeabsmobs.client.particle.lib.component.RibbonComponent.PropertyOverLength;
import com.eeeab.eeeabsmobs.client.particle.lib.component.RibbonComponent.PropertyOverLength.EnumRibbonProperty;
import com.eeeab.eeeabsmobs.sever.entity.effect.EntityInfraredRay;
import com.eeeab.eeeabsmobs.sever.entity.mob.relicron.EntityAbsRelicron;
import com.eeeab.eeeabsmobs.sever.init.ParticleInit;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;

/**
 * 湮灭激光的客户端粒子特效，还原原 boss 的 {@code EntityRelicAnnihilator#doShotLaserEffect}
 * 与 {@code EntityGuardianLaser#beamTick} / {@code #spawnExplosionParticles}。
 * <p>
 * 蓄力光晕发生在激光生成<b>之前</b>的预警阶段（原 boss 动画 t10~50，施法者手部）；
 * MG 的预警期对应 {@code EntityInfraredRay} 存活期间，所以在 {@link #onClientTick} 里跟着
 * 红外预警线喷。激光生成后只剩发射气浪（t52）与打墙粒子。
 * <p>
 * 必须放在 {@code @OnlyIn(Dist.CLIENT)} 类里：这里是 eeeab 的客户端粒子系统。
 */
@OnlyIn(Dist.CLIENT)
public class MGGuardianLaserClient {

	/** 预警期：跟着 MG 傀儡的红外预警线，在发射点喷蓄力光晕 + 气浪环（照 doShotLaserEffect 的 t10~40）。 */
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		for (EntityInfraredRay ray : mc.level.getEntitiesOfClass(EntityInfraredRay.class,
				mc.player.getBoundingBox().inflate(160))) {
			if (!(ray.getOwner() instanceof AbstractGolemEntity<?, ?> golem)) continue;
			int t = ray.tickCount;
			Vec3 pos = mouth(golem);
			var rnd = mc.level.random;
			if (t % 4 == 1) {
				glow(mc.level, pos);
				ring(ray, golem, pos);
			}
			if (t % 3 == 1) {
				chargeOrb(mc.level, pos, rnd);
			}
		}
	}

	/** 激光发射瞬间（生成后第 3 tick）：三圈 ADV_RING2 气浪环 + 打墙粒子。 */
	public static void spawn(MGGuardianLaserEntity beam) {
		var level = beam.level();
		var rnd = level.random;
		if (beam.tickCount == 3) {
			muzzleRing(beam);
			muzzleBurst(beam);
		}
		// 命中方块：裂纹 + 烟 + 岩浆，照 EntityGuardianLaser#spawnExplosionParticles。
		if (!beam.isAccumulating() || beam.blockSide == null) return;
		Vec3 hit = new Vec3(beam.collidePosX, beam.collidePosY, beam.collidePosZ);
		for (int i = 0; i < 2; i++) {
			EntityAbsRelicron.doFractalEffect(beam, hit, hit.offsetRandom(rnd, 3.0F), 0.1F, 0.2F);
			float ang = rnd.nextFloat() * 2.0F * (float) Math.PI;
			double vx = 0.2F * Mth.cos(ang);
			double vy = rnd.nextFloat() * 0.2F;
			double vz = 0.2F * Mth.sin(ang);
			level.addParticle(ParticleTypes.SMOKE, hit.x, hit.y + 0.1D, hit.z, vx, vy, vz);
		}
		if (rnd.nextFloat() < 0.2F) {
			level.addParticle(ParticleTypes.LAVA, hit.x, hit.y, hit.z, 0.0D, 0.0D, 0.0D);
		}
	}

	/** 发射点（头部挂点沿光束方向前移）。 */
	private static Vec3 mouth(AbstractGolemEntity<?, ?> golem) {
		double yaw = Math.toRadians(golem.yHeadRot + 90);
		double pitch = Math.toRadians(-golem.getXRot());
		double f = MGGuardianLaserEntity.MUZZLE_FORWARD;
		return golem.getBeamOrigin().add(Math.cos(yaw) * Math.cos(pitch) * f,
				Math.sin(pitch) * f, Math.sin(yaw) * Math.cos(pitch) * f);
	}

	/** 青色 GLOW 发光光晕（doShotLaserEffect 蓄力期 t%4 分支的 GLOW）。 */
	private static void glow(net.minecraft.world.level.Level level, Vec3 pos) {
		AdvancedParticleBase.spawnParticle(level, ParticleInit.GLOW.get(),
				pos.x, pos.y, pos.z,
				0.0, 0.0, 0.0,
				true,
				0.0, 0.0, 0.0, 0.0, 0.0,
				0.77, 0.25, 0.25,
				0.7, 1.0, 4.0,
				true, false, false,
				new ParticleComponent[]{
						new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.SCALE,
								AnimData.startAndEnd(18.0F, 14.0F), false),
						new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.ALPHA,
								AnimData.startAndEnd(0.9F, 0.0F), false)
				});
	}

	/** 蓄力期的 ADV_RING 气浪环（doShotLaserEffect 蓄力期 t%4 分支）。 */
	private static void ring(EntityInfraredRay ray, AbstractGolemEntity<?, ?> golem, Vec3 pos) {
		double rotX = Math.toRadians(-golem.getYRot() + 180.0);
		double rotY = Math.toRadians(-golem.getXRot());
		AdvancedParticleBase.spawnParticle(ray.level(), ParticleInit.ADV_RING.get(),
				pos.x, pos.y, pos.z,
				0.0, 0.0, 0.0,
				true,
				rotX, rotY, 0.0, 0.0, 1.0,
				0.77, 0.25, 0.25,
				1.0, 1.0, 4.0,
				true, false, false,
				new ParticleComponent[]{
						new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.SCALE,
								AnimData.startAndEnd(12.0F, 0.0F), false),
						new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.ALPHA,
								AnimData.startAndEnd(0.9F, 0.0F), false)
				});
	}

	/** 蓄力期的 ADV_ORB 汇聚球（doShotLaserEffect t%3==1 分支），靠 Ribbon 丝带才可见。 */
	private static void chargeOrb(net.minecraft.world.level.Level level, Vec3 pos, RandomSource rnd) {
		Vec3 off = pos.offsetRandom(rnd, 5.0F);
		AdvancedParticleBase.spawnParticle(level, ParticleInit.ADV_ORB.get(),
				off.x, off.y, off.z,
				0.0, 0.0, 0.0,
				true,
				0.0, 0.0, 0.0, 0.0, 0.0,
				0.77, 0.25, 0.25,
				1.0, 1.0, 3.0,
				true, false, false,
				new ParticleComponent[]{
						new ParticleComponent.Attractor(new Vec3[]{pos}, 1.4F, 1.0F,
								ParticleComponent.Attractor.EnumAttractorBehavior.EXPONENTIAL),
						ribbon(6, 0.05, 1.0, 0.4, 0.4, 1.0)
				});
	}

	/** 发射瞬间的 12 条 ADV_ORB 锥形飞溅（doShotLaserEffect t52 分支）。 */
	private static void muzzleBurst(MGGuardianLaserEntity beam) {
		var level = beam.level();
		var rnd = level.random;
		Vec3 pos = beam.position();
		double yr = Math.toRadians(beam.getYRot());
		double xr = Math.toRadians(beam.getXRot());
		Vec3 dir = new Vec3(-Math.sin(yr) * Math.cos(xr), -Math.sin(xr), Math.cos(yr) * Math.cos(xr)).normalize();
		for (int i = 0; i < 12; i++) {
			Vec3 cone = randomCone(dir, Math.toRadians(45.0), rnd);
			double speed = 0.8 * (0.5 + rnd.nextDouble() * 0.7);
			Vec3 vel = cone.scale(speed);
			Vec3 pp = pos.offsetRandom(rnd, 0.5F);
			AdvancedParticleBase.spawnParticle(level, ParticleInit.ADV_ORB.get(),
					pp.x, pp.y, pp.z,
					vel.x, vel.y, vel.z,
					true,
					0.0, 0.0, 0.0, 0.0, 0.0,
					1.0, 1.0, 1.0,
					1.0, 1.0, 4.0,
					true, true, false,
					new ParticleComponent[]{ribbon(5, 0.05, 0.49, 0.9, 1.0, 1.0)});
		}
	}

	/** FLAT_RIBBON 丝带组件（让 ADV_ORB 可见）。参数照 doShotLaserEffect，用统一的长度渐变。 */
	private static RibbonComponent ribbon(int count, double d4, double d5, double d6, double d7, double d8) {
		return new RibbonComponent(ParticleInit.FLAT_RIBBON.get(), count, 0.0, 0.0, 0.0, d4, d5, d6, d7, d8,
				true, true,
				new ParticleComponent[]{
						new PropertyOverLength(EnumRibbonProperty.ALPHA, AnimData.startAndEnd(1.0F, 0.0F)),
						new PropertyOverLength(EnumRibbonProperty.SCALE,
								new AnimData.KeyTrack(new float[]{0.8F, 1.0F, 0.8F}, new float[]{0.0F, 0.5F, 1.0F}))
				}, false);
	}

	/** 在给定方向周围 angle 弧度的圆锥内随机取一个单位向量。 */
	private static Vec3 randomCone(Vec3 dir, double angle, RandomSource rnd) {
		double cosMax = Math.cos(angle);
		double z = cosMax + (1.0 - cosMax) * rnd.nextDouble();
		double phi = rnd.nextDouble() * Math.PI * 2.0;
		double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
		Vec3 up = Math.abs(dir.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
		Vec3 ax = dir.cross(up).normalize();
		Vec3 ay = dir.cross(ax).normalize();
		return ax.scale(r * Math.cos(phi)).add(ay.scale(r * Math.sin(phi))).add(dir.scale(z)).normalize();
	}

	/** 发射瞬间的三圈 ADV_RING2 气浪环，逐项照抄 doShotLaserEffect 的 t52 分支。 */
	private static void muzzleRing(MGGuardianLaserEntity beam) {
		var level = beam.level();
		Vec3 pos = beam.position();
		double yr = Math.toRadians(beam.getYRot());
		double xr = Math.toRadians(beam.getXRot());
		double dx = -Math.sin(yr) * Math.cos(xr);
		double dy = -Math.sin(xr);
		double dz = Math.cos(yr) * Math.cos(xr);
		double rotX = Math.toRadians(-beam.getYRot() + 180.0);
		double rotY = Math.toRadians(-beam.getXRot());
		for (int i = 0; i < 3; i++) {
			double speed = 0.1 + i * 0.2;
			AdvancedParticleBase.spawnParticle(level, ParticleInit.ADV_RING2.get(),
					pos.x, pos.y, pos.z,
					dx * speed, dy * speed, dz * speed,
					false,
					rotX, rotY, 0.0, 0.0, 1.0,
					0.8, 0.8, 0.8,
					1.0, 1.0, 6.0,
					true, false, false,
					new ParticleComponent[]{
							new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.SCALE,
									AnimData.startAndEnd(6.0F, 14.0F + i * 2.5F), false),
							new ParticleComponent.PropertyControl(ParticleComponent.PropertyControl.EnumParticleProperty.ALPHA,
									AnimData.startAndEnd(1.0F, 0.2F), false)
					});
		}
	}
}

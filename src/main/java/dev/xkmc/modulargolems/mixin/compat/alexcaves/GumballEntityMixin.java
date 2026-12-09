package dev.xkmc.modulargolems.mixin.compat.alexcaves;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.item.GumballEntity")
public abstract class GumballEntityMixin {

	@WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"),
			require = 0)
	private Entity modulargolems$inheritSplitOwner(EntityType<?> type, Level level, Operation<Entity> original) {
		Entity spawned = original.call(type, level);
		Entity owner = ((Object) this) instanceof Projectile self ? self.getOwner() : null;
		if (owner != null && spawned instanceof Projectile projectile) {
			projectile.setOwner(owner);
		}
		return spawned;
	}

}

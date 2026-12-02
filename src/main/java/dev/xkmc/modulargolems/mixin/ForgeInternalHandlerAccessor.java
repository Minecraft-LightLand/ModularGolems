package dev.xkmc.modulargolems.mixin;

import net.minecraftforge.common.ForgeInternalHandler;
import net.minecraftforge.common.loot.LootModifierManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 读取 Forge 已解析的 {@code loot_modifiers} 注册表。
 * <p>
 * {@code LootModifierManager} 是包级私有单例，只能经 {@code ForgeInternalHandler} 的
 * {@code getLootModifierManager()} 拿到；那是 data-pack 驱动的运行期结果，
 * 比在客户端重新扫 {@code data/} 更准确（客户端资源管理器里根本没有 {@code data/}）。
 */
@Pseudo
@Mixin(ForgeInternalHandler.class)
public interface ForgeInternalHandlerAccessor {

	@Invoker(value = "getLootModifierManager", remap = false)
	static LootModifierManager callGetLootModifierManager() {
		throw new AssertionError();
	}

}

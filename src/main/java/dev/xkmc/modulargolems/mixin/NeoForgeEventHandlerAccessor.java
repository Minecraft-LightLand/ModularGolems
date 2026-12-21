package dev.xkmc.modulargolems.mixin;

import net.neoforged.neoforge.common.NeoForgeEventHandler;
import net.neoforged.neoforge.common.loot.LootModifierManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 读取 NeoForge 已解析的 {@code loot_modifiers} 注册表（1.20 的 ForgeInternalHandlerAccessor 的 1.21 版）。
 * <p>
 * {@code LootModifierManager} 在 NeoForge 里由 {@code NeoForgeEventHandler} 持有，
 * 它的 {@code getLootModifierManager()} 是包私有 static，只能经 {@code @Invoker} 取；
 * 那是 data-pack 驱动的运行期结果，客户端资源管理器里没有 {@code data/}，不能自己扫。
 */
@Mixin(NeoForgeEventHandler.class)
public interface NeoForgeEventHandlerAccessor {

	@Invoker(value = "getLootModifierManager", remap = false)
	static LootModifierManager callGetLootModifierManager() {
		throw new AssertionError();
	}

}

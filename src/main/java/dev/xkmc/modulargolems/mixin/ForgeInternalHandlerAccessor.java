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
 * <p>
 * {@code @Invoker} 支持 {@code static} 目标方法：mixin 会把本方法重命名后转发到目标，
 * stub 里的 {@code throw new AssertionError()} 只在 mixin 未生效时才会执行。
 * （曾因 {@code build.gradle} 的 {@code MixinConfigs} 写成 Groovy List 导致整个
 * mixin 配置在正式环境被跳过，表现为进服时这里直接抛 AssertionError。）
 */
@Pseudo
@Mixin(ForgeInternalHandler.class)
public interface ForgeInternalHandlerAccessor {

	@Invoker(value = "getLootModifierManager", remap = false)
	static LootModifierManager callGetLootModifierManager() {
		throw new AssertionError();
	}

}

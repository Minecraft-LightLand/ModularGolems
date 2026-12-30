package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.serialization.codec.TagCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import javax.annotation.Nullable;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 配置数据在网络上按 NBT 字节分块传输。
 * <p>
 * 过滤器里可以放带大量 NBT 的物品，整份 {@link GolemConfigEntry} 直接塞进单个包很容易超过
 * 原版 2MB 的包上限，表现为「配置页打不开 / 改完不同步」。这里只负责把 NBT 拆成小块，
 * 由接收端按顺序拼回完整条目。
 */
public final class GolemConfigNetwork {

	public static final int CHUNK_SIZE = 32 * 1024;
	public static final int MAX_CHUNKS = 1024;

	private static final Assembler<String> SERVER_ASSEMBLER = new Assembler<>();

	private GolemConfigNetwork() {
	}

	public static byte[] encode(GolemConfigEntry entry) {
		CompoundTag tag = TagCodec.toTag(new CompoundTag(), entry);
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		buf.writeNbt(tag);
		byte[] data = new byte[buf.readableBytes()];
		buf.readBytes(data);
		return data;
	}

	public static GolemConfigEntry decode(byte[] data) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
		CompoundTag tag = buf.readAnySizeNbt();
		return GolemOwnConfigEditor.readTag(tag);
	}

	public static int chunkCount(byte[] data) {
		return Math.max(1, (data.length + CHUNK_SIZE - 1) / CHUNK_SIZE);
	}

	public static byte[] chunk(byte[] data, int index) {
		int from = index * CHUNK_SIZE;
		int to = Math.min(data.length, from + CHUNK_SIZE);
		return from >= to ? new byte[0] : Arrays.copyOfRange(data, from, to);
	}

	@Nullable
	public static GolemConfigEntry acceptServer(UUID player, String target, int index, int total, byte[] data) {
		return SERVER_ASSEMBLER.accept(player + "|" + target, index, total, data);
	}

	public static final class Assembler<K> {

		private static final class Pending {
			private final int total;
			private final ByteArrayOutputStream out = new ByteArrayOutputStream();
			private int next;

			private Pending(int total) {
				this.total = total;
			}
		}

		private final Map<K, Pending> pending = new HashMap<>();

		@Nullable
		public synchronized GolemConfigEntry accept(K key, int index, int total, byte[] data) {
			if (total <= 0 || total > MAX_CHUNKS || index < 0 || index >= total || data.length > CHUNK_SIZE) {
				pending.remove(key);
				return null;
			}
			Pending p = pending.get(key);
			if (index == 0) {
				p = new Pending(total);
				pending.put(key, p);
			}
			if (p == null || p.total != total || p.next != index) {
				pending.remove(key);
				return null;
			}
			p.out.write(data, 0, data.length);
			p.next++;
			if (p.next < p.total) return null;
			pending.remove(key);
			return decode(p.out.toByteArray());
		}

	}

}

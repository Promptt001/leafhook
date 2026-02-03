package dev.leafhook.leafhook;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Raw-bytes {@link CustomPayload} used to send a token to a server via a plugin message channel.
 *
 * <p>On modern Minecraft (1.20.5+), Fabric's {@code ClientPlayNetworking.send(...)} requires a
 * {@link CustomPayload} instance whose type has been registered with
 * {@code PayloadTypeRegistry.playC2S()}. This payload intentionally keeps the body as opaque bytes
 * so it can be consumed by a vanilla/Paper server as a standard plugin message.
 */
public final class LeafhookTokenPayload implements CustomPayload {
    /**
     * Fallback ID used when decoding. (Decoding is not used by this addon, but PacketCodec needs it.)
     */
    private static final CustomPayload.Id<LeafhookTokenPayload> DEFAULT_ID = new CustomPayload.Id<>(
        Identifier.of("leafhook", "main")
    );

    /**
     * Codec that writes/reads the remaining bytes as-is.
     *
     * <p>The enclosing packet (CustomPayloadC2SPacket) already carries the channel ID; this codec
     * is only responsible for the payload body.
     */
    public static final PacketCodec<PacketByteBuf, LeafhookTokenPayload> CODEC = PacketCodec.of(
        // NOTE: In modern MC networking, the encoder signature is (value, buf) — not (buf, value).
        (payload, buf) -> {
            // Write the payload body as raw bytes without mutating the source buffer's indices.
            PacketByteBuf src = payload.data();

            int readable = src.readableBytes();
            byte[] bytes = new byte[readable];
            // Use getBytes(...) so we don't advance the reader index.
            src.getBytes(src.readerIndex(), bytes);
            buf.writeBytes(bytes);
        },
        buf -> {
            // Read all remaining bytes into a new buffer.
            int readable = buf.readableBytes();
            byte[] bytes = new byte[readable];
            buf.readBytes(bytes);
            return new LeafhookTokenPayload(DEFAULT_ID, new PacketByteBuf(Unpooled.wrappedBuffer(bytes)));
        }
    );

    private final CustomPayload.Id<LeafhookTokenPayload> id;
    private final PacketByteBuf data;

    public LeafhookTokenPayload(CustomPayload.Id<LeafhookTokenPayload> id, PacketByteBuf data) {
        this.id = id;
        this.data = data;
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return id;
    }

    public PacketByteBuf data() {
        return data;
    }
}

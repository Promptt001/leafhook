package dev.leafhook.leafhook;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

/**
 * Small helper that sends leafhook token payloads to a given plugin-message channel.
 *
 * <p>Shared by both the ClickGUI module and the standalone (slash) commands.
 */
public final class LeafhookSender {
    private static final int PROTOCOL_VERSION = 2;
    private static final int MAX_STR_LEN = 32767;

    /** Tracks which channels we've registered with the 1.20.5+ payload registry. */
    private static final Set<Identifier> REGISTERED_CHANNELS = new HashSet<>();

    private LeafhookSender() {}

    /**
     * Sends a token on the given channel.
     *
     * @return true if the payload was sent, false otherwise.
     */
    public static boolean send(Identifier channelId, String tokenValue) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return false;
        if (channelId == null) return false;

        String t = tokenValue == null ? "" : tokenValue;

        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        try {
            buf.writeVarInt(PROTOCOL_VERSION);
            buf.writeString(t, MAX_STR_LEN);
        } catch (IllegalArgumentException e) {
            mc.player.sendMessage(Text.literal("[leafhook] Token is too long (max " + MAX_STR_LEN + " chars)."), false);
            return false;
        } catch (Throwable e) {
            mc.player.sendMessage(Text.literal("[leafhook] Failed to encode token: " + e.getMessage()), false);
            return false;
        }

        ensureRegistered(channelId);
        if (!ClientPlayNetworking.canSend(channelId)) {
            mc.player.sendMessage(Text.literal("[leafhook] Server does not accept payloads on channel: " + channelId), false);
            return false;
        }

        try {
            ClientPlayNetworking.send(new LeafhookTokenPayload(new net.minecraft.network.packet.CustomPayload.Id<>(channelId), buf));
        } catch (Throwable e) {
            mc.player.sendMessage(Text.literal("[leafhook] Failed to send token: " + e.getMessage()), false);
            return false;
        }

        return true;
    }

    private static void ensureRegistered(Identifier channelId) {
        if (REGISTERED_CHANNELS.contains(channelId)) return;

        try {
            PayloadTypeRegistry.playC2S().register(
                new net.minecraft.network.packet.CustomPayload.Id<>(channelId),
                LeafhookTokenPayload.CODEC
            );
        } catch (IllegalArgumentException ignored) {
            // Already registered (or conflicting registration). Treat as ok for sending.
        }

        REGISTERED_CHANNELS.add(channelId);
    }
}

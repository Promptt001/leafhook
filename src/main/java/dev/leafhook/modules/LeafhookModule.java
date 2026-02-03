package dev.leafhook.modules;

import dev.leafhook.LeafhookAddon;
import dev.leafhook.leafhook.LeafhookTokenPayload;
import dev.leafhook.leafhook.Payload;
import dev.leafhook.leafhook.PayloadStore;
import io.netty.buffer.Unpooled;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

/**
 * "leafhook" payload sender.
 *
 * <p>This module sends a simple token over a namespaced plugin message channel.
 * The server-side Paper plugin can map specific tokens to commands.
 */
public class LeafhookModule extends Module {
    private static final int PROTOCOL_VERSION = 2;
    private static final int MAX_STR_LEN = 32767;

    /** Tracks which channels we've registered with the 1.20.5+ payload registry. */
    private static final Set<Identifier> REGISTERED_CHANNELS = new HashSet<>();

    private final PayloadStore store = new PayloadStore();
    private final SettingGroup sgGeneral = this.settings.getDefaultGroup();

    private final Setting<String> channel = sgGeneral.add(new StringSetting.Builder()
        .name("channel")
        .description("Plugin message channel to send tokens to (must match the Paper plugin).")
        .defaultValue("leafhook:main")
        .build()
    );

    private final Setting<String> selectedPayload = sgGeneral.add(new StringSetting.Builder()
        .name("selected")
        .description("Name of a saved payload to load/delete. (Type the name; use payloads.json to see available names.)")
        .defaultValue("")
        .build()
    );

    private final Setting<String> payloadName = sgGeneral.add(new StringSetting.Builder()
        .name("payload-name")
        .description("Name used when saving/updating the current token.")
        .defaultValue("")
        .build()
    );

    private final Setting<String> token = sgGeneral.add(new StringSetting.Builder()
        .name("token")
        .description("Arbitrary trigger token to send.")
        .defaultValue("")
        .build()
    );

    // "Button"-like settings (BoolSetting used for compatibility with Meteor snapshots lacking ButtonSetting)
    private final Setting<Boolean> loadSelectedBtn = addActionToggle(
        "load-selected",
        "Load the saved payload named in 'selected' into token.",
        this::loadSelected
    );

    private final Setting<Boolean> saveOrUpdateBtn = addActionToggle(
        "save-or-update",
        "Save/update a payload with the given payload-name (using current token).",
        this::saveOrUpdate
    );

    private final Setting<Boolean> deleteSelectedBtn = addActionToggle(
        "delete-selected",
        "Delete the saved payload named in 'selected'.",
        this::deleteSelected
    );

    private final Setting<Boolean> sendBtn = addActionToggle(
        "send",
        "Send the current token to the server.",
        this::sendNow
    );

    public LeafhookModule() {
        super(LeafhookAddon.CATEGORY, "leafhook", "Send a leafhook payload to a server-side plugin via a plugin message channel.");
    }

    private Setting<Boolean> addActionToggle(String name, String description, Runnable action) {
        @SuppressWarnings("unchecked")
        final Setting<Boolean>[] ref = new Setting[1];

        ref[0] = sgGeneral.add(new BoolSetting.Builder()
            .name(name)
            .description(description)
            .defaultValue(false)
            .onChanged(v -> {
                if (!v) return;
                try {
                    action.run();
                } finally {
                    // Reset to false so it behaves like a button.
                    ref[0].set(false);
                }
            })
            .build()
        );

        return ref[0];
    }

    private void loadSelected() {
        store.load();
        String name = selectedPayload.get();
        if (name == null || name.isBlank()) {
            info("No payload selected.");
            return;
        }

        Payload p = store.get(name);
        if (p == null) {
            info("Payload not found: %s", name);
            return;
        }

        payloadName.set(p.name);
        token.set(p.token == null ? "" : p.token);
        info("Loaded payload: %s", p.name);
    }

    private void saveOrUpdate() {
        String name = payloadName.get();
        if (name == null || name.isBlank()) {
            info("payload-name is required.");
            return;
        }

        store.upsert(new Payload(name, token.get()));
        selectedPayload.set(name);
        info("Saved payload: %s", name);
    }

    private void deleteSelected() {
        store.load();
        String name = selectedPayload.get();
        if (name == null || name.isBlank()) {
            info("No payload selected.");
            return;
        }

        store.delete(name);
        selectedPayload.set("");
        info("Deleted payload: %s", name);
    }

    /**
     * Sends the provided token immediately using the configured {@code channel}.
     * Used by both the ClickGUI setting and the {@code .leafhook <token>} command.
     */
    public void sendToken(String tokenValue) {
        if (mc.player == null) return;

        Identifier id = Identifier.tryParse(channel.get());
        if (id == null) {
            info("Invalid channel: %s", channel.get());
            return;
        }

        String t = tokenValue == null ? "" : tokenValue;

        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        try {
            buf.writeVarInt(PROTOCOL_VERSION);
            buf.writeString(t, MAX_STR_LEN);
        } catch (IllegalArgumentException e) {
            info("Token is too long (max %d chars).", MAX_STR_LEN);
            return;
        } catch (Throwable e) {
            info("Failed to encode token: %s", e.getMessage());
            return;
        }

        // 1.20.5+ networking: we must register a CustomPayload type + codec, then send a payload instance.
        ensureRegistered(id);
        if (!ClientPlayNetworking.canSend(id)) {
            info("Server does not accept payloads on channel: %s", id);
            return;
        }

        try {
            ClientPlayNetworking.send(new LeafhookTokenPayload(new net.minecraft.network.packet.CustomPayload.Id<>(id), buf));
        } catch (Throwable e) {
            info("Failed to send token: %s", e.getMessage());
            return;
        }

        mc.player.sendMessage(Text.literal("[leafhook] Sent token on " + id), false);
    }

    private static void ensureRegistered(Identifier channelId) {
        if (REGISTERED_CHANNELS.contains(channelId)) return;

        // Register a raw "bytes" payload codec for this channel.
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

    private void sendNow() {
        sendToken(token.get());
    }
}

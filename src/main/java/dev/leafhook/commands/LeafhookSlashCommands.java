package dev.leafhook.commands;

import dev.leafhook.leafhook.LeafhookSender;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Client-side slash commands:
 *
 * <pre>
 *   /leafhook <channel> <token>
 *   /lh      <channel> <token>
 * </pre>
 *
 * <p>These are handled entirely client-side (Fabric client commands) and are not sent to the server.
 */
public final class LeafhookSlashCommands {
    private LeafhookSlashCommands() {}

<<<<<<< HEAD
    public static void register() {
=======
    private static boolean REGISTERED = false;

    public static void register() {
        if (REGISTERED) return;
        REGISTERED = true;

>>>>>>> 1662018 (Making independent from Meteor)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(
                ClientCommandManager.literal("leafhook")
                    .then(ClientCommandManager.argument("channel", IdentifierArgumentType.identifier())
                        .then(ClientCommandManager.argument("token", StringArgumentType.greedyString())
                            .executes(ctx -> execute(
                                ctx.getSource(),
                                ctx.getArgument("channel", Identifier.class),
                                StringArgumentType.getString(ctx, "token")
                            ))
                        )
                    )
                    .executes(ctx -> {
                        ctx.getSource().sendError(Text.literal("Usage: /leafhook <channel> <token>  (e.g. /leafhook leafhook:main ec)"));
                        return 0;
                    })
            );

            dispatcher.register(
                ClientCommandManager.literal("lh")
                    .then(ClientCommandManager.argument("channel", IdentifierArgumentType.identifier())
                        .then(ClientCommandManager.argument("token", StringArgumentType.greedyString())
                            .executes(ctx -> execute(
                                ctx.getSource(),
                                ctx.getArgument("channel", Identifier.class),
                                StringArgumentType.getString(ctx, "token")
                            ))
                        )
                    )
                    .executes(ctx -> {
                        ctx.getSource().sendError(Text.literal("Usage: /lh <channel> <token>  (e.g. /lh leafhook:main ec)"));
                        return 0;
                    })
            );
        });
    }

    private static int execute(FabricClientCommandSource src, Identifier channelId, String token) {
        if (channelId == null) {
            src.sendError(Text.literal("[leafhook] Invalid channel."));
            return 0;
        }

        // Common user mistake: "leafhook" without a namespace becomes minecraft:leafhook.
        // In almost all cases you want your configured LeafAPI channel, e.g. leafhook:main.
        if ("minecraft".equals(channelId.getNamespace()) && "leafhook".equals(channelId.getPath())) {
            src.sendError(Text.literal("[leafhook] Channel \"leafhook\" resolves to minecraft:leafhook. Use leafhook:main (or your server\'s configured channel)."));
            return 0;
        }

        boolean ok = LeafhookSender.send(channelId, token);
        if (ok) src.sendFeedback(Text.literal("[leafhook] Sent token on " + channelId));
        else src.sendError(Text.literal("[leafhook] Failed to send token on " + channelId));
        return ok ? 1 : 0;
    }
}

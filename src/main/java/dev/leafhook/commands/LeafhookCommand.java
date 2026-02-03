package dev.leafhook.commands;

import dev.leafhook.modules.LeafhookModule;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.command.CommandSource;

/**
 * Chat command that sends an arbitrary token to the configured plugin-message channel.
 *
 * Usage:
 *   .leafhook <token>
 */
public class LeafhookCommand extends Command {
    public LeafhookCommand() {
        super("leafhook", "Send a leafhook payload to the server.");
    }

    @Override
    public void build(LiteralArgumentBuilder<CommandSource> builder) {
        builder.then(argument("token", StringArgumentType.greedyString()).executes(ctx -> {
            String token = StringArgumentType.getString(ctx, "token");

            LeafhookModule mod = Modules.get().get(LeafhookModule.class);
            if (mod == null) {
                error("leafhook module not found.");
                return SINGLE_SUCCESS;
            }

            mod.sendToken(token);
            info("Sent token: %s", token);
            return SINGLE_SUCCESS;
        }));

        builder.executes(ctx -> {
            error("Usage: .leafhook <token>");
            return SINGLE_SUCCESS;
        });
    }
}

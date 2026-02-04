package dev.leafhook;

import dev.leafhook.commands.LeafhookSlashCommands;
import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric client entrypoint.
 *
 * <p>This keeps the mod functional (slash commands) even when Meteor Client is not installed.
 * Meteor-specific features (module + .leafhook command) are still provided via {@link LeafhookAddon}
 * when Meteor is present.
 */
public final class LeafhookClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LeafhookSlashCommands.register();
    }
}

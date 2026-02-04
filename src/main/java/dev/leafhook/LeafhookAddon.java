package dev.leafhook;

import dev.leafhook.commands.LeafhookCommand;
import dev.leafhook.commands.LeafhookSlashCommands;
import dev.leafhook.modules.LeafhookModule;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

/**
 * Meteor addon entrypoint for leafhook.
 *
 * <p>Registers the {@link LeafhookModule} (ClickGUI module) and {@link LeafhookCommand} (.leafhook).
 */
public class LeafhookAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("leafhook");

    @Override
    public void onInitialize() {
        LOG.info("Initializing leafhook");

        Modules.get().add(new LeafhookModule());
        Commands.add(new LeafhookCommand());

        // Standalone client-side slash commands: /leafhook and /lh
        LeafhookSlashCommands.register();
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "dev.leafhook";
    }

    /**
     * Used by Meteor for update checks.
     *
     * <p>If you publish this addon under a different GitHub repository, update this value.
     */
    @Override
    public GithubRepo getRepo() {
        // Used by Meteor for update checks.
        // If you publish this addon under a different GitHub repository, update this value.
        return new GithubRepo("seasnail", "LeafTools");
    }
}

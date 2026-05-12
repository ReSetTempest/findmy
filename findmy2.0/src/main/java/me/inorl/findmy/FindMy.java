package me.inorl.findmy;

import co.aikar.commands.PaperCommandManager;
import me.inorl.findmy.command.FindMyCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class FindMy extends JavaPlugin {
    private static FindMy energy;

    @Override
    public void onEnable() {
        energy = this;

        // Command Manager
        PaperCommandManager manager = new PaperCommandManager(this);
        manager.registerCommand(new FindMyCommand(this));

        getLogger().info("FindMy is now the captain of this ship. Navigation bar online!");
    }

    public static FindMy getEnergy() {
        return energy;
    }
}
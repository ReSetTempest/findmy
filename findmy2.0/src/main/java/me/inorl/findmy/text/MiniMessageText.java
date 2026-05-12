package me.inorl.findmy.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

public final class MiniMessageText {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private MiniMessageText() {}

    public static void send(CommandSender sender, String miniMessage) {
        // i don't wanna see § codes ever again
        sender.sendMessage(parse(miniMessage));
    }

    public static Component parse(String miniMessage) {
        return MM.deserialize(miniMessage);
    }
}

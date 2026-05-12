package me.inorl.findmy.command;

import com.Acrobot.ChestShop.Signs.ChestShopSign;
import com.Acrobot.ChestShop.Utils.uBlock;
import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Optional;
import co.aikar.commands.annotation.Subcommand;
import co.aikar.commands.annotation.Default;
import me.inorl.findmy.FindMy;
import me.inorl.findmy.text.MiniMessageText;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

@CommandAlias("findmy|shiny")
public class FindMyCommand extends BaseCommand {

    private final FindMy boss;
    private final HashMap<UUID, BukkitRunnable> spinnyTasks = new HashMap<>();

    public FindMyCommand(FindMy boss) {
        this.boss = boss;
    }

    @Default
    @Subcommand("locate|shop")
    public void findTheGoodies(Player p, @Optional Integer radiusBlocks) {
        // yeah this is basically "nearest shop in loaded chunks" and pray
        int radius = (radiusBlocks == null ? 256 : Math.max(16, Math.min(4096, radiusBlocks)));

        Location shopLoc = findNearestChestShopContainer(p, radius, null, null);
        if (shopLoc == null) {
            MiniMessageText.send(p, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <red>No ChestShop found in loaded chunks within <white>" + radius + "</white> blocks.</red>");
            MiniMessageText.send(p, "<gray>Tip: walk closer to shops so their chunks are loaded, then run <white>/findmy shop " + radius + "</white> again.</gray>");
            return;
        }

        MiniMessageText.send(p, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <white>Target locked! Check your <yellow>location bar</yellow> above the XP.</white>");
        MiniMessageText.send(p, "<gray>Nearest shop: <white>" + shopLoc.getWorld().getName() + " " +
                shopLoc.getBlockX() + " " + shopLoc.getBlockY() + " " + shopLoc.getBlockZ() + "</white></gray>");

        // this is the whole trick: paper's compass target drives the new location bar thing
        p.setCompassTarget(shopLoc);

        // stop old tracker if they're spamming the command
        if (spinnyTasks.containsKey(p.getUniqueId())) {
            spinnyTasks.get(p.getUniqueId()).cancel();
        }

        // keep it "sticky" (client likes to forget sometimes)
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!p.isOnline()) {
                    this.cancel();
                    return;
                }
                // keeps the bar pointing at the loot
                p.setCompassTarget(shopLoc);
            }
        };
        task.runTaskTimer(boss, 0L, 20L);
        spinnyTasks.put(p.getUniqueId(), task);
    }

    @Subcommand("reset|forget")
    public void forgetEverything(Player p) {
        if (spinnyTasks.containsKey(p.getUniqueId())) {
            spinnyTasks.get(p.getUniqueId()).cancel();
            spinnyTasks.remove(p.getUniqueId());
            p.setCompassTarget(p.getWorld().getSpawnLocation());
            MiniMessageText.send(p, "<gray><bold>FindMy</bold> Location bar cleared.</gray>");
        } else {
            MiniMessageText.send(p, "<gray><bold>FindMy</bold> Nothing to reset.</gray>");
        }
    }

    @Subcommand("shop owner")
    @CommandCompletion("@players")
    public void findShopByOwner(Player p, @Name("owner") String ownerName, @Optional Integer radiusBlocks) {
        // owner = first line of the sign. it's... good enough
        int radius = (radiusBlocks == null ? 256 : Math.max(16, Math.min(4096, radiusBlocks)));
        Location shopLoc = findNearestChestShopContainer(p, radius, ownerName, null);
        if (shopLoc == null) {
            MiniMessageText.send(p, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <red>No shop owned by <white>" + ownerName + "</white> found within <white>" + radius + "</white> blocks (loaded chunks only).</red>");
            return;
        }
        startTracking(p, shopLoc, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <white>Tracking shops owned by <yellow>" + ownerName + "</yellow>.</white>");
    }

    @Subcommand("shop item")
    @CommandCompletion("@materials")
    public void findShopByItem(Player p, @Name("item") String itemQuery, @Optional Integer radiusBlocks) {
        // item = last line of sign, and yes aliases can be weird
        int radius = (radiusBlocks == null ? 256 : Math.max(16, Math.min(4096, radiusBlocks)));
        Location shopLoc = findNearestChestShopContainer(p, radius, null, itemQuery);
        if (shopLoc == null) {
            MiniMessageText.send(p, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <red>No shop selling <white>" + itemQuery + "</white> found within <white>" + radius + "</white> blocks (loaded chunks only).</red>");
            return;
        }
        startTracking(p, shopLoc, "<gradient:#d946ef:#a855f7><bold>FindMy</bold></gradient> <white>Tracking shops selling <yellow>" + itemQuery + "</yellow>.</white>");
    }

    private void startTracking(Player p, Location target, String startMessage) {
        // one tracker per player, no fancy stuff
        MiniMessageText.send(p, startMessage);
        p.setCompassTarget(target);

        if (spinnyTasks.containsKey(p.getUniqueId())) {
            spinnyTasks.get(p.getUniqueId()).cancel();
        }

        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!p.isOnline()) {
                    this.cancel();
                    return;
                }
                // spam target so the UI stays locked
                p.setCompassTarget(target);
            }
        };
        task.runTaskTimer(boss, 0L, 20L);
        spinnyTasks.put(p.getUniqueId(), task);
    }

    private Location findNearestChestShopContainer(Player p, int radiusBlocks, String ownerName, String itemQuery) {
        World world = p.getWorld();
        Location origin = p.getLocation();

        int originChunkX = origin.getBlockX() >> 4;
        int originChunkZ = origin.getBlockZ() >> 4;
        int chunkRadius = (int) Math.ceil(radiusBlocks / 16.0);
        double bestDist2 = (double) radiusBlocks * (double) radiusBlocks;
        Location best = null;

        // chestshop doesn't really give a "list all shops" api here, so we do sign-hunting
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = originChunkX + dx;
                int cz = originChunkZ + dz;
                if (!world.isChunkLoaded(cx, cz)) continue; // don't load chunks (would be rude)

                Chunk chunk = world.getChunkAt(cx, cz);
                for (BlockState state : chunk.getTileEntities()) {
                    if (!(state instanceof Sign sign)) continue;
                    if (!ChestShopSign.isValid(sign)) continue;

                    if (ownerName != null && !ownerMatches(sign, ownerName)) continue;
                    if (itemQuery != null && !itemMatches(sign, itemQuery)) continue;

                    Container container = uBlock.findConnectedContainer(sign);
                    if (container == null) continue;

                    // middle-of-block so distance calc doesn't do dumb ties
                    Location loc = container.getLocation().add(0.5, 0.5, 0.5);
                    if (loc.getWorld() != world) continue;

                    double dist2 = loc.distanceSquared(origin);
                    if (dist2 < bestDist2) {
                        bestDist2 = dist2;
                        best = loc;
                    }
                }
            }
        }

        return best;
    }

    private boolean ownerMatches(Sign sign, String ownerQuery) {
        String q = ownerQuery.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;

        String ownerLine = safeGetLine(sign, ChestShopSign.NAME_LINE);
        return ownerLine != null && ownerLine.trim().toLowerCase(Locale.ROOT).equals(q);
    }

    private boolean itemMatches(Sign sign, String itemQuery) {
        String q = itemQuery.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;

        String itemLine = safeGetLine(sign, ChestShopSign.ITEM_LINE);
        if (itemLine == null) return false;

        String normalizedLine = itemLine.trim().toLowerCase(Locale.ROOT);

        // try material matching first (lets ppl type "diamond", "minecraft:diamond", etc)
        String qNoNamespace = q.startsWith("minecraft:") ? q.substring("minecraft:".length()) : q;
        Material mat = Material.matchMaterial(qNoNamespace.toUpperCase(Locale.ROOT));
        if (mat != null) {
            return normalizedLine.equals(mat.name().toLowerCase(Locale.ROOT)) || normalizedLine.contains(mat.name().toLowerCase(Locale.ROOT));
        }

        // fallback to substring match for chestshop aliases (kinda cursed sometimes)
        return normalizedLine.contains(q);
    }

    private String safeGetLine(Sign sign, byte lineIndex) {
        try {
            return sign.getLine((int) lineIndex);
        } catch (Throwable ignored) {
            // If Paper ever changes Sign#getLine behavior, we just fail the match.
            return null;
        }
    }
}
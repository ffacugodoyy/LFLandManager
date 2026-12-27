package com.lowfire.lflandmanager.manager;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import com.lowfire.lowfiresynt.LowFireSyntParser;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HologramManager {
    private final LFLandManager plugin;
    private final NamespacedKey holoKey;
    private final Map<String, UUID> activeDisplays = new ConcurrentHashMap<>();

    public HologramManager(LFLandManager plugin) {
        this.plugin = plugin;
        this.holoKey = new NamespacedKey(plugin, "hologram_id");
    }

    public void removeHologram(Land land) {
        UUID uuid = activeDisplays.remove(land.getId());
        if (uuid != null) {
            Entity e = Bukkit.getEntity(uuid);
            if (e != null) e.remove();
        }
        if (land.getHologramUuid() != null) {
            Entity e = Bukkit.getEntity(land.getHologramUuid());
            if (e != null) e.remove();
            land.setHologramUuid(null);
        }
    }

    public void removeAll() {
        for (UUID uuid : activeDisplays.values()) {
            Entity e = Bukkit.getEntity(uuid);
            if (e != null) e.remove();
        }
        activeDisplays.clear();
    }

    public void updateVisibility() {
        double maxDist = plugin.getConfig().getDouble("rules.HologramViewDistance", 20.0);
        double maxDistSq = maxDist * maxDist;

        for (Land land : plugin.getLandManager().getAllLands()) {
            if (!land.isDefined() || !land.isEnabled() || !land.getFlag("ShowDisplayName", true)) {
                removeHologram(land);
                continue;
            }
            Location holoLoc = land.getHologramLocation();
            if (holoLoc == null) continue;

            boolean anyoneNear = false;
            for (Player p : holoLoc.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(holoLoc) <= maxDistSq) {
                    anyoneNear = true;
                    break;
                }
            }

            if (!anyoneNear) {
                removeHologram(land);
                continue;
            }

            TextDisplay display = getOrCreateDisplay(land, holoLoc);
            if (display == null) continue;

            String text = land.getDisplayName();
            if (land.getOwner() == null) {
                if (land.isForSale() && land.getSellerName() != null) {
                    text += "\n&6&lEN VENTA POR " + land.getSellerName();
                } else {
                    text += "\n&c&lEN VENTA";
                }
            }
            display.text(LowFireSyntParser.colorize(text));

            for (Player p : holoLoc.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(holoLoc) <= maxDistSq) {
                    p.showEntity(plugin, display);
                } else {
                    p.hideEntity(plugin, display);
                }
            }
        }
    }

    private TextDisplay getOrCreateDisplay(Land land, Location loc) {
        UUID existing = activeDisplays.get(land.getId());
        if (existing != null) {
            Entity e = Bukkit.getEntity(existing);
            if (e instanceof TextDisplay td && td.isValid()) {
                if (td.getLocation().distanceSquared(loc) > 1.0) {
                    td.teleport(loc);
                }
                return td;
            }
        }
        removeHologram(land);

        TextDisplay td = loc.getWorld().spawn(loc, TextDisplay.class, entity -> {
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setSeeThrough(false);
            entity.setShadowed(true);
            entity.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
            entity.setVisibleByDefault(false);
            entity.setPersistent(false);
            entity.getPersistentDataContainer().set(holoKey, PersistentDataType.STRING, land.getId());
        });
        activeDisplays.put(land.getId(), td.getUniqueId());
        land.setHologramUuid(td.getUniqueId());
        return td;
    }
}

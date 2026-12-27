package com.lowfire.lflandmanager.manager;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class LandManager {
    private final LFLandManager plugin;
    private final File file;
    private final Map<String, Land> lands = new HashMap<>();

    // Selecciones de azada
    private final Map<UUID, String> definingLand = new HashMap<>();
    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();

    // Confirmaciones de /land sell
    private final Map<UUID, String> pendingSell = new HashMap<>();

    public LandManager(LFLandManager plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "lands.yml");
    }

    public Land createLand(String id) {
        String key = id.toLowerCase();
        if (lands.containsKey(key)) return null;
        Land land = new Land(key);
        lands.put(key, land);
        save();
        return land;
    }

    public boolean deleteLand(String id) {
        Land removed = lands.remove(id.toLowerCase());
        if (removed != null) {
            plugin.getHologramManager().removeHologram(removed);
            save();
            return true;
        }
        return false;
    }

    public Land getLand(String id) {
        return lands.get(id.toLowerCase());
    }

    public Collection<Land> getAllLands() {
        return lands.values();
    }

    public Land getLandAt(Location loc) {
        for (Land land : lands.values()) {
            if (land.isEnabled() && land.contains(loc)) return land;
        }
        return null;
    }

    public List<Land> getLandsOwnedBy(UUID uuid) {
        List<Land> result = new ArrayList<>();
        for (Land land : lands.values()) {
            if (uuid.equals(land.getOwner())) result.add(land);
        }
        return result;
    }

    public void setDefining(UUID player, String landId) {
        definingLand.put(player, landId.toLowerCase());
        pos1Map.remove(player);
        pos2Map.remove(player);
    }

    public String getDefining(UUID player) { return definingLand.get(player); }
    public void clearDefining(UUID player) {
        definingLand.remove(player);
        pos1Map.remove(player);
        pos2Map.remove(player);
    }

    public void setPos1(UUID player, Location loc) { pos1Map.put(player, loc); }
    public void setPos2(UUID player, Location loc) { pos2Map.put(player, loc); }
    public Location getPos1(UUID player) { return pos1Map.get(player); }
    public Location getPos2(UUID player) { return pos2Map.get(player); }

    public void setPendingSell(UUID player, String landId) { pendingSell.put(player, landId); }
    public String getPendingSell(UUID player) { return pendingSell.remove(player); }

    public void load() {
        lands.clear();
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("lands");
        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            ConfigurationSection ls = sec.getConfigurationSection(id);
            if (ls == null) continue;
            Land land = new Land(id);
            land.setDisplayName(ls.getString("display_name", "&a&l" + id.toUpperCase()));
            land.setEnabled(ls.getBoolean("enabled", true));
            land.setForSale(ls.getBoolean("for_sale", false));
            land.setSellerName(ls.getString("seller_name", null));
            land.setClaimedAt(ls.getLong("claimed_at", 0L));
            land.setLastAlarmInfo(ls.getString("last_alarm", "Ninguna"));

            String ownerStr = ls.getString("owner");
            if (ownerStr != null && !ownerStr.isEmpty()) {
                land.setOwner(UUID.fromString(ownerStr));
                land.setOwnerName(ls.getString("owner_name", "Desconocido"));
            }
            if (ls.getBoolean("defined", false)) {
                land.setBounds(
                        ls.getString("world", "world"),
                        ls.getInt("minX"), ls.getInt("minY"), ls.getInt("minZ"),
                        ls.getInt("maxX"), ls.getInt("maxY"), ls.getInt("maxZ")
                );
            }
            if (ls.contains("spawn")) {
                land.setSpawnLocation(ls.getLocation("spawn"));
            }
            for (String u : ls.getStringList("added")) land.getAdded().add(UUID.fromString(u));
            for (String u : ls.getStringList("trusted")) land.getTrusted().add(UUID.fromString(u));
            for (String u : ls.getStringList("alarms")) land.getAlarms().add(UUID.fromString(u));

            ConfigurationSection fs = ls.getConfigurationSection("flags");
            if (fs != null) {
                for (String fk : fs.getKeys(false)) land.getFlags().put(fk, fs.getBoolean(fk));
            }
            ConfigurationSection afs = ls.getConfigurationSection("adminflags");
            if (afs != null) {
                for (String afk : afs.getKeys(false)) land.getAdminFlags().put(afk, afs.getBoolean(afk));
            }
            lands.put(id.toLowerCase(), land);
        }
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Land land : lands.values()) {
            String p = "lands." + land.getId() + ".";
            cfg.set(p + "display_name", land.getDisplayName());
            cfg.set(p + "enabled", land.isEnabled());
            cfg.set(p + "defined", land.isDefined());
            cfg.set(p + "for_sale", land.isForSale());
            cfg.set(p + "seller_name", land.getSellerName());
            cfg.set(p + "claimed_at", land.getClaimedAt());
            cfg.set(p + "last_alarm", land.getLastAlarmInfo());
            cfg.set(p + "owner", land.getOwner() != null ? land.getOwner().toString() : null);
            cfg.set(p + "owner_name", land.getOwnerName());
            if (land.isDefined()) {
                cfg.set(p + "world", land.getWorldName());
                cfg.set(p + "minX", land.getMinX());
                cfg.set(p + "minY", land.getMinY());
                cfg.set(p + "minZ", land.getMinZ());
                cfg.set(p + "maxX", land.getMaxX());
                cfg.set(p + "maxY", land.getMaxY());
                cfg.set(p + "maxZ", land.getMaxZ());
            }
            if (land.getSpawnLocation() != null) {
                cfg.set(p + "spawn", land.getSpawnLocation());
            }
            cfg.set(p + "added", land.getAdded().stream().map(UUID::toString).toList());
            cfg.set(p + "trusted", land.getTrusted().stream().map(UUID::toString).toList());
            cfg.set(p + "alarms", land.getAlarms().stream().map(UUID::toString).toList());
            land.getFlags().forEach((k, v) -> cfg.set(p + "flags." + k, v));
            land.getAdminFlags().forEach((k, v) -> cfg.set(p + "adminflags." + k, v));
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar lands.yml: " + e.getMessage());
        }
    }
}

package com.lowfire.lflandmanager.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.*;

public class Land {
    private final String id;
    private String displayName;
    private boolean enabled = true;

    private String worldName;
    private int minX, minY, minZ;
    private int maxX, maxY, maxZ;
    private boolean defined = false;

    private UUID owner;
    private String ownerName;
    private long claimedAt = 0L;
    private boolean forSale = false;
    private String sellerName = null;

    private Location spawnLocation;
    private UUID hologramUuid;

    private final Set<UUID> added = new HashSet<>();
    private final Set<UUID> trusted = new HashSet<>();
    private final Set<UUID> alarms = new HashSet<>();
    private final Map<String, Boolean> flags = new HashMap<>();
    private final Map<String, Boolean> adminFlags = new HashMap<>();
    private String lastAlarmInfo = "Ninguna";

    public Land(String id) {
        this.id = id.toLowerCase();
        this.displayName = "&a&l" + id.toUpperCase();
        // User flags por defecto
        flags.put("ShowDisplayName", true);
        flags.put("CanAnybodyBreak", false);
        flags.put("CanAnybodyPlace", false);
        flags.put("CanAnybodyUse", false);
        flags.put("CanAnybodyPvP", false);
        // Admin flags por defecto
        adminFlags.put("MobSpawning", true);
        adminFlags.put("FireSpread", false);
        adminFlags.put("Explosions", false);
    }

    public boolean contains(Location loc) {
        if (!defined || loc == null || loc.getWorld() == null) return false;
        if (!loc.getWorld().getName().equals(worldName)) return false;
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public Location getHologramLocation() {
        World w = Bukkit.getWorld(worldName);
        if (w == null || !defined) return null;
        double cx = (minX + maxX) / 2.0 + 0.5;
        double cz = (minZ + maxZ) / 2.0 + 0.5;
        int highest = Math.max(w.getHighestBlockYAt((int) cx, (int) cz) + 2, minY + 3);
        return new Location(w, cx, Math.min(highest, maxY + 2), cz);
    }

    public Location getSafeSpawn() {
        if (spawnLocation != null && spawnLocation.getWorld() != null) {
            return spawnLocation.clone();
        }
        World w = Bukkit.getWorld(worldName);
        if (w == null || !defined) return null;
        double cx = (minX + maxX) / 2.0 + 0.5;
        double cz = (minZ + maxZ) / 2.0 + 0.5;
        int y = w.getHighestBlockYAt((int) cx, (int) cz) + 1;
        return new Location(w, cx, y, cz);
    }

    public void setBounds(String worldName, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.worldName = worldName;
        this.minX = Math.min(x1, x2);
        this.maxX = Math.max(x1, x2);
        this.minY = Math.min(y1, y2);
        this.maxY = Math.max(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxZ = Math.max(z1, z2);
        this.defined = true;
    }

    public boolean canInteract(UUID uuid) {
        if (owner == null) return false;
        if (owner.equals(uuid)) return true;
        if (trusted.contains(uuid)) return true;
        if (added.contains(uuid) && Bukkit.getPlayer(owner) != null) return true;
        return false;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getWorldName() { return worldName; }
    public int getMinX() { return minX; }
    public int getMinY() { return minY; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxY() { return maxY; }
    public int getMaxZ() { return maxZ; }
    public boolean isDefined() { return defined; }
    public void setDefined(boolean defined) { this.defined = defined; }
    public UUID getOwner() { return owner; }
    public void setOwner(UUID owner) { this.owner = owner; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public long getClaimedAt() { return claimedAt; }
    public void setClaimedAt(long claimedAt) { this.claimedAt = claimedAt; }
    public boolean isForSale() { return forSale; }
    public void setForSale(boolean forSale) { this.forSale = forSale; }
    public String getSellerName() { return sellerName; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }
    public Location getSpawnLocation() { return spawnLocation; }
    public void setSpawnLocation(Location spawnLocation) { this.spawnLocation = spawnLocation; }
    public UUID getHologramUuid() { return hologramUuid; }
    public void setHologramUuid(UUID hologramUuid) { this.hologramUuid = hologramUuid; }
    public Set<UUID> getAdded() { return added; }
    public Set<UUID> getTrusted() { return trusted; }
    public Set<UUID> getAlarms() { return alarms; }
    public Map<String, Boolean> getFlags() { return flags; }
    public Map<String, Boolean> getAdminFlags() { return adminFlags; }
    public String getLastAlarmInfo() { return lastAlarmInfo; }
    public void setLastAlarmInfo(String lastAlarmInfo) { this.lastAlarmInfo = lastAlarmInfo; }

    public boolean getFlag(String key, boolean def) {
        return flags.getOrDefault(key, def);
    }

    public boolean getAdminFlag(String key, boolean def) {
        return adminFlags.getOrDefault(key, def);
    }
}

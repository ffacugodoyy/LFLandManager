package com.lowfire.lflandmanager.listener;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import com.lowfire.lowfiresynt.LowFireSyntParser;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LandListener implements Listener {

    private final LFLandManager plugin;
    private final Map<String, Long> alarmCooldowns = new ConcurrentHashMap<>();

    public LandListener(LFLandManager plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        ItemStack item = p.getInventory().getItemInMainHand();

        // 1. Selector de azada
        String definingId = plugin.getLandManager().getDefining(p.getUniqueId());
        if (definingId != null && item.getType() == Material.WOODEN_HOE && e.getClickedBlock() != null) {
            e.setCancelled(true);
            Location loc = e.getClickedBlock().getLocation();
            if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
                plugin.getLandManager().setPos1(p.getUniqueId(), loc);
                p.sendMessage(LowFireSyntParser.colorize("&aPos1 establecida en &f" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()));
            } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
                plugin.getLandManager().setPos2(p.getUniqueId(), loc);
                p.sendMessage(LowFireSyntParser.colorize("&aPos2 establecida en &f" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()));
            }
            Location p1 = plugin.getLandManager().getPos1(p.getUniqueId());
            Location p2 = plugin.getLandManager().getPos2(p.getUniqueId());
            if (p1 != null && p2 != null && p1.getWorld().equals(p2.getWorld())) {
                Land land = plugin.getLandManager().getLand(definingId);
                if (land != null) {
                    land.setBounds(p1.getWorld().getName(), p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(),
                            p2.getBlockX(), p2.getBlockY(), p2.getBlockZ());
                    plugin.getLandManager().save();
                    plugin.getLandManager().clearDefining(p.getUniqueId());
                    plugin.getHologramManager().updateVisibility();
                    p.sendMessage(LowFireSyntParser.colorize("&a&l¡Terreno " + land.getId() + " definido correctamente!"));
                }
            }
            return;
        }

        // 2. Reclamar Título de Propiedad
        if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            String titleLandId = plugin.getTitleItemManager().getValidLandId(item);
            if (titleLandId != null) {
                e.setCancelled(true);
                Land land = plugin.getLandManager().getLand(titleLandId);
                if (land == null) {
                    p.sendMessage(LowFireSyntParser.colorize("&cEste terreno ya no existe."));
                    return;
                }
                if (land.getOwner() != null) {
                    p.sendMessage(LowFireSyntParser.colorize("&c&lTERRENO YA RECLAMADO"));
                    return;
                }
                land.setOwner(p.getUniqueId());
                land.setOwnerName(p.getName());
                land.setClaimedAt(System.currentTimeMillis());
                land.setForSale(false);
                land.setSellerName(null);
                item.setAmount(item.getAmount() - 1);
                plugin.getLandManager().save();
                plugin.getHologramManager().updateVisibility();
                p.sendMessage(LowFireSyntParser.colorize("&a&l¡Felicidades! Ahora eres el dueño de " + land.getDisplayName()));
                return;
            }
        }

        // 3. Protección de uso
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && !p.hasPermission("lflandmanager.admin")) {
            Land land = plugin.getLandManager().getLandAt(e.getClickedBlock().getLocation());
            if (land != null && !land.getFlag("CanAnybodyUse", false) && !land.canInteract(p.getUniqueId())) {
                e.setCancelled(true);
                p.sendMessage(LowFireSyntParser.colorize("&cNo puedes interactuar en este terreno."));
            }
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("lflandmanager.admin")) return;
        Land land = plugin.getLandManager().getLandAt(e.getBlock().getLocation());
        if (land != null && !land.getFlag("CanAnybodyBreak", false) && !land.canInteract(p.getUniqueId())) {
            e.setCancelled(true);
            p.sendMessage(LowFireSyntParser.colorize("&cNo puedes romper bloques aquí."));
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("lflandmanager.admin")) return;
        Land land = plugin.getLandManager().getLandAt(e.getBlock().getLocation());
        if (land != null && !land.getFlag("CanAnybodyPlace", false) && !land.canInteract(p.getUniqueId())) {
            e.setCancelled(true);
            p.sendMessage(LowFireSyntParser.colorize("&cNo puedes colocar bloques aquí."));
        }
    }

    @EventHandler
    public void onPvP(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim) || !(e.getDamager() instanceof Player)) return;
        Land land = plugin.getLandManager().getLandAt(victim.getLocation());
        if (land != null && !land.getFlag("CanAnybodyPvP", false)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (!plugin.getConfig().getBoolean("rules.AlarmsEnabled", true)) return;
        if (e.getFrom().getBlockX() == e.getTo().getBlockX() && e.getFrom().getBlockZ() == e.getTo().getBlockZ()) return;
        Land to = plugin.getLandManager().getLandAt(e.getTo());
        if (to == null) return;
        Land from = plugin.getLandManager().getLandAt(e.getFrom());
        if (from != null && from.getId().equals(to.getId())) return;

        Player p = e.getPlayer();
        if (to.getAlarms().contains(p.getUniqueId())) {
            String key = to.getId() + ":" + p.getUniqueId();
            long now = System.currentTimeMillis();
            long cd = plugin.getConfig().getLong("rules.AlarmCooldownSeconds", 45) * 1000L;
            if (now - alarmCooldowns.getOrDefault(key, 0L) < cd) return;
            alarmCooldowns.put(key, now);
            to.setLastAlarmInfo(p.getName() + " (" + new java.util.Date(now) + ")");
            if (to.getOwner() != null) {
                Player owner = Bukkit.getPlayer(to.getOwner());
                if (owner != null) {
                    owner.sendMessage(LowFireSyntParser.colorize("&c&lSUENA UNA ALARMA EN EL TERRENO " + to.getDisplayName() + " &7(" + p.getName() + ")"));
                }
            }
        }
    }

    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent e) {
        Land land = plugin.getLandManager().getLandAt(e.getLocation());
        if (land != null && !land.getAdminFlag("MobSpawning", true)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> {
            Land land = plugin.getLandManager().getLandAt(b.getLocation());
            return land != null && !land.getAdminFlag("Explosions", false);
        });
    }

    @EventHandler
    public void onFireSpread(BlockSpreadEvent e) {
        if (e.getSource().getType() != Material.FIRE) return;
        Land land = plugin.getLandManager().getLandAt(e.getBlock().getLocation());
        if (land != null && !land.getAdminFlag("FireSpread", false)) {
            e.setCancelled(true);
        }
    }
}

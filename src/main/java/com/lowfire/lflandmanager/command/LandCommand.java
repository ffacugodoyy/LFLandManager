package com.lowfire.lflandmanager.command;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import com.lowfire.lowfiresynt.LowFireSyntParser;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Date;
import java.util.List;
import java.util.UUID;

public class LandCommand implements CommandExecutor {

    private final LFLandManager plugin;

    public LandCommand(LFLandManager plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;

        if (args.length == 0) {
            List<Land> owned = plugin.getLandManager().getLandsOwnedBy(p.getUniqueId());
            if (owned.isEmpty()) {
                p.sendMessage(LowFireSyntParser.colorize("&7No posees ningún terreno actualmente."));
                return true;
            }
            p.sendMessage(LowFireSyntParser.colorize("&6&lTus terrenos:"));
            for (Land l : owned) {
                p.sendMessage(LowFireSyntParser.colorize("&e- " + l.getDisplayName() + " &7- &f" + l.getId()));
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        Land here = plugin.getLandManager().getLandAt(p.getLocation());

        switch (sub) {
            case "info" -> {
                if (here == null) {
                    p.sendMessage(LowFireSyntParser.colorize("&7No estás dentro de ningún terreno."));
                    return true;
                }
                p.sendMessage(LowFireSyntParser.colorize("&6&lInfo de " + here.getDisplayName() + " &8(" + here.getId() + ")"));
                if (here.getOwner() == null) {
                    String status = here.isForSale() && here.getSellerName() != null
                            ? "&6EN VENTA POR " + here.getSellerName()
                            : "&cEN VENTA (Virgen)";
                    p.sendMessage(LowFireSyntParser.colorize("&7Estado: " + status));
                } else {
                    p.sendMessage(LowFireSyntParser.colorize("&7Dueño: &f" + here.getOwnerName()));
                }
            }
            case "admininfo" -> {
                if (!p.hasPermission("lflandmanager.admininfo")) {
                    p.sendMessage(LowFireSyntParser.colorize("&cSin permisos."));
                    return true;
                }
                if (here == null) {
                    p.sendMessage(LowFireSyntParser.colorize("&7No estás dentro de ningún terreno."));
                    return true;
                }
                p.sendMessage(LowFireSyntParser.colorize("&c&lAdminInfo: " + here.getId()));
                p.sendMessage(LowFireSyntParser.colorize("&7Dueño: &f" + here.getOwnerName() + " &7| Desde: &f" + (here.getClaimedAt() > 0 ? new Date(here.getClaimedAt()) : "N/A")));
                p.sendMessage(LowFireSyntParser.colorize("&7Added: &f" + here.getAdded().size() + " &7| Trusted: &f" + here.getTrusted().size() + " &7| Alarms: &f" + here.getAlarms().size()));
                p.sendMessage(LowFireSyntParser.colorize("&7Última alarma: &e" + here.getLastAlarmInfo()));
                p.sendMessage(LowFireSyntParser.colorize("&7Flags: &f" + here.getFlags()));
            }
            case "add", "trust", "alarm", "remove" -> {
                if (here == null || !p.getUniqueId().equals(here.getOwner())) {
                    p.sendMessage(LowFireSyntParser.colorize("&cDebes estar dentro de un terreno que sea tuyo."));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(LowFireSyntParser.colorize("&cUso: /land " + sub + " <jugador>"));
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                UUID tid = target.getUniqueId();
                if (sub.equals("add")) {
                    int max = plugin.getConfig().getInt("rules.MaxAddedPerLand", 15);
                    if (here.getAdded().size() >= max) {
                        p.sendMessage(LowFireSyntParser.colorize("&cLímite de compañeros alcanzado."));
                        return true;
                    }
                    here.getAdded().add(tid);
                    p.sendMessage(LowFireSyntParser.colorize("&aAgregaste a &f" + args[1] + " &acomo compañero (solo cuando estés online)."));
                } else if (sub.equals("trust")) {
                    int max = plugin.getConfig().getInt("rules.MaxTrustedPerLand", 10);
                    if (here.getTrusted().size() >= max) {
                        p.sendMessage(LowFireSyntParser.colorize("&cLímite de trusted alcanzado."));
                        return true;
                    }
                    here.getTrusted().add(tid);
                    p.sendMessage(LowFireSyntParser.colorize("&aAgregaste a &f" + args[1] + " &acomo trusted (acceso permanente)."));
                } else if (sub.equals("alarm")) {
                    here.getAlarms().add(tid);
                    p.sendMessage(LowFireSyntParser.colorize("&eAlarma activada para &f" + args[1]));
                } else {
                    here.getAdded().remove(tid);
                    here.getTrusted().remove(tid);
                    here.getAlarms().remove(tid);
                    p.sendMessage(LowFireSyntParser.colorize("&aRemoviste a &f" + args[1] + " &ade todas las listas."));
                }
                plugin.getLandManager().save();
            }
            case "sell" -> {
                if (here == null || !p.getUniqueId().equals(here.getOwner())) {
                    p.sendMessage(LowFireSyntParser.colorize("&cDebes estar dentro de un terreno que sea tuyo."));
                    return true;
                }
                plugin.getLandManager().setPendingSell(p.getUniqueId(), here.getId());
                p.sendMessage(LowFireSyntParser.colorize("&eEscribe &f/land confirm &epara poner en venta &a" + here.getDisplayName() + " &ey recibir el Título de Propiedad."));
            }
            case "confirm" -> {
                String id = plugin.getLandManager().getPendingSell(p.getUniqueId());
                if (id == null) {
                    p.sendMessage(LowFireSyntParser.colorize("&cNo tienes ninguna venta pendiente."));
                    return true;
                }
                if (p.getInventory().firstEmpty() == -1) {
                    p.sendMessage(LowFireSyntParser.colorize("&cNecesitas un espacio libre en el inventario para recibir el título."));
                    return true;
                }
                Land land = plugin.getLandManager().getLand(id);
                if (land == null || !p.getUniqueId().equals(land.getOwner())) return true;
                land.setOwner(null);
                land.setOwnerName(null);
                land.setForSale(true);
                land.setSellerName(p.getName());
                land.getAdded().clear();
                land.getTrusted().clear();
                plugin.getLandManager().save();
                plugin.getHologramManager().updateVisibility();
                p.getInventory().addItem(plugin.getTitleItemManager().createTitleItem(land));
                p.sendMessage(LowFireSyntParser.colorize("&aTerreno puesto en venta. Recibiste tu Título de Propiedad."));
            }
            case "go" -> {
                if (!plugin.getConfig().getBoolean("rules.CanLandGo", true)) {
                    p.sendMessage(LowFireSyntParser.colorize("&c/land go está deshabilitado actualmente."));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(LowFireSyntParser.colorize("&cUso: /land go <id>"));
                    return true;
                }
                Land target = plugin.getLandManager().getLand(args[1]);
                if (target == null || !target.isDefined()) {
                    p.sendMessage(LowFireSyntParser.colorize("&cTerreno no encontrado o sin área definida."));
                    return true;
                }
                Location loc = target.getSafeSpawn();
                if (loc != null) {
                    p.teleport(loc);
                    p.sendMessage(LowFireSyntParser.colorize("&aTeletransportado a " + target.getDisplayName()));
                }
            }
            case "setspawn" -> {
                if (here == null || !p.getUniqueId().equals(here.getOwner())) {
                    p.sendMessage(LowFireSyntParser.colorize("&cDebes estar dentro de tu terreno."));
                    return true;
                }
                here.setSpawnLocation(p.getLocation());
                plugin.getLandManager().save();
                p.sendMessage(LowFireSyntParser.colorize("&aPunto de spawn del terreno actualizado."));
            }
            case "border" -> {
                if (here == null || !here.isDefined()) {
                    p.sendMessage(LowFireSyntParser.colorize("&cNo estás dentro de un terreno."));
                    return true;
                }
                showBorderParticles(p, here);
                p.sendMessage(LowFireSyntParser.colorize("&eMostrando límites de &f" + here.getId() + " &epor 10 segundos."));
            }
            default -> p.sendMessage(LowFireSyntParser.colorize("&cSubcomando desconocido."));
        }
        return true;
    }

    private void showBorderParticles(Player p, Land l) {
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= 10 || !p.isOnline()) {
                    cancel();
                    return;
                }
                int y = p.getLocation().getBlockY() + 1;
                World w = p.getWorld();
                for (int x = l.getMinX(); x <= l.getMaxX(); x += 2) {
                    p.spawnParticle(Particle.HAPPY_VILLAGER, new Location(w, x + 0.5, y, l.getMinZ() + 0.5), 1, 0, 0, 0, 0);
                    p.spawnParticle(Particle.HAPPY_VILLAGER, new Location(w, x + 0.5, y, l.getMaxZ() + 0.5), 1, 0, 0, 0, 0);
                }
                for (int z = l.getMinZ(); z <= l.getMaxZ(); z += 2) {
                    p.spawnParticle(Particle.HAPPY_VILLAGER, new Location(w, l.getMinX() + 0.5, y, z + 0.5), 1, 0, 0, 0, 0);
                    p.spawnParticle(Particle.HAPPY_VILLAGER, new Location(w, l.getMaxX() + 0.5, y, z + 0.5), 1, 0, 0, 0, 0);
                }
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }
}

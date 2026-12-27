package com.lowfire.lflandmanager.command;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import com.lowfire.lowfiresynt.LowFireSyntModule;
import com.lowfire.lowfiresynt.LowFireSyntParser;
import com.lowfire.lowfiresynt.LowFireSyntRegistry;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class LandManagerCommand implements CommandExecutor, TabCompleter {

    private final LFLandManager plugin;
    private final LowFireSyntRegistry registry = new LowFireSyntRegistry();

    public LandManagerCommand(LFLandManager plugin) {
        this.plugin = plugin;
        registry.register(new LowFireSyntModule("land")
                .addProperties("display_name", "flags.ShowDisplayName", "flags.CanAnybodyBreak",
                        "flags.CanAnybodyPlace", "flags.CanAnybodyUse", "flags.CanAnybodyPvP",
                        "adminflags.MobSpawning", "adminflags.FireSpread", "adminflags.Explosions")
                .addActions("define", "autodefineh", "givetitle", "expropriate"));

        registry.register(new LowFireSyntModule("config")
                .addRules("CanLandGo", "AlarmsEnabled", "MaxTrustedPerLand", "MaxAddedPerLand",
                        "AutoDefineMinY", "AutoDefineMaxY", "HologramViewDistance", "AlarmCooldownSeconds")
                .addActions("reload"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] rawArgs) {
        if (!sender.hasPermission("lflandmanager.admin")) {
            sender.sendMessage(LowFireSyntParser.colorize("&cSin permisos."));
            return true;
        }
        List<String> args = LowFireSyntParser.tokenize(rawArgs);
        if (args.isEmpty()) {
            sender.sendMessage(LowFireSyntParser.colorize("&6[LFLandManager] &7Uso: /landmanager <land|config|reload> ..."));
            return true;
        }

        if (args.get(0).equalsIgnoreCase("reload")) {
            plugin.reloadAll();
            sender.sendMessage(LowFireSyntParser.colorize("&a[LFLandManager] Configuración y terrenos recargados."));
            return true;
        }

        String module = args.get(0).toLowerCase();
        if (module.equals("config")) {
            handleConfig(sender, args);
            return true;
        }
        if (module.equals("land")) {
            handleLand(sender, args);
            return true;
        }

        sender.sendMessage(LowFireSyntParser.colorize("&cMódulo desconocido. Usa: land, config o reload."));
        return true;
    }

    private void handleConfig(CommandSender sender, List<String> args) {
        if (args.size() >= 2 && args.get(1).equalsIgnoreCase("reload")) {
            plugin.reloadAll();
            sender.sendMessage(LowFireSyntParser.colorize("&a[LFLandManager] Recargado."));
            return;
        }
        if (args.size() >= 5 && args.get(1).equalsIgnoreCase("modify") && args.get(2).equalsIgnoreCase("rule")) {
            String rule = args.get(3);
            String val = args.get(4);
            if (val.equalsIgnoreCase("true") || val.equalsIgnoreCase("false")) {
                plugin.getConfig().set("rules." + rule, Boolean.parseBoolean(val));
            } else {
                try {
                    plugin.getConfig().set("rules." + rule, Double.parseDouble(val));
                } catch (NumberFormatException e) {
                    plugin.getConfig().set("rules." + rule, val);
                }
            }
            plugin.saveConfig();
            sender.sendMessage(LowFireSyntParser.colorize("&aRegla &f" + rule + " &aactualizada a &e" + val));
            return;
        }
        sender.sendMessage(LowFireSyntParser.colorize("&cUso: /landmanager config modify rule <Regla> <valor>"));
    }

    private void handleLand(CommandSender sender, List<String> args) {
        if (args.size() < 2) {
            sender.sendMessage(LowFireSyntParser.colorize("&cUso: /landmanager land <create|delete|list|enable|disable|id> ..."));
            return;
        }
        String sub = args.get(1).toLowerCase();

        // Lifecycle
        switch (sub) {
            case "list" -> {
                sender.sendMessage(LowFireSyntParser.colorize("&6&lTerrenos (" + plugin.getLandManager().getAllLands().size() + "):"));
                for (Land l : plugin.getLandManager().getAllLands()) {
                    String owner = l.getOwnerName() != null ? l.getOwnerName() : (l.isForSale() ? "EN VENTA (" + l.getSellerName() + ")" : "LIBRE");
                    sender.sendMessage(LowFireSyntParser.colorize("&7- " + l.getDisplayName() + " &8(" + l.getId() + ") &7| " + owner));
                }
                return;
            }
            case "create" -> {
                if (args.size() < 3) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cUso: /landmanager land create <id>"));
                    return;
                }
                Land created = plugin.getLandManager().createLand(args.get(2));
                if (created == null) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cYa existe un terreno con ese ID."));
                } else {
                    sender.sendMessage(LowFireSyntParser.colorize("&aTerreno &f" + created.getId() + " &acreado. Usa &e/landmanager land " + created.getId() + " define"));
                }
                return;
            }
            case "delete" -> {
                if (args.size() < 3) return;
                boolean ok = plugin.getLandManager().deleteLand(args.get(2));
                sender.sendMessage(LowFireSyntParser.colorize(ok ? "&aTerreno eliminado." : "&cNo existe ese terreno."));
                return;
            }
            case "enable", "disable" -> {
                if (args.size() < 3) return;
                Land land = plugin.getLandManager().getLand(args.get(2));
                if (land == null) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cNo existe ese terreno."));
                    return;
                }
                land.setEnabled(sub.equals("enable"));
                plugin.getLandManager().save();
                plugin.getHologramManager().updateVisibility();
                sender.sendMessage(LowFireSyntParser.colorize("&aTerreno &f" + land.getId() + (land.isEnabled() ? " &ahabilitado." : " &cdeshabilitado.")));
                return;
            }
        }

        // Entity operations: /landmanager land <id> <modify|action> ...
        Land land = plugin.getLandManager().getLand(sub);
        if (land == null) {
            sender.sendMessage(LowFireSyntParser.colorize("&cTerreno '&f" + sub + "&c' no encontrado."));
            return;
        }
        if (args.size() < 3) return;
        String op = args.get(2).toLowerCase();

        if (op.equals("modify")) {
            if (args.size() < 5) {
                sender.sendMessage(LowFireSyntParser.colorize("&cUso: /landmanager land " + land.getId() + " modify <propiedad> <valor>"));
                return;
            }
            String prop = args.get(3);
            String val = args.get(4);
            if (prop.equalsIgnoreCase("display_name")) {
                land.setDisplayName(val);
            } else if (prop.toLowerCase().startsWith("flags.")) {
                String flagKey = prop.substring(6);
                land.getFlags().put(flagKey, Boolean.parseBoolean(val));
            } else if (prop.toLowerCase().startsWith("adminflags.")) {
                if (!sender.hasPermission("lflandmanager.adminflags")) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cNo tienes permiso para adminflags."));
                    return;
                }
                String flagKey = prop.substring(11);
                land.getAdminFlags().put(flagKey, Boolean.parseBoolean(val));
            } else {
                sender.sendMessage(LowFireSyntParser.colorize("&cPropiedad desconocida: " + prop));
                return;
            }
            plugin.getLandManager().save();
            plugin.getHologramManager().updateVisibility();
            sender.sendMessage(LowFireSyntParser.colorize("&aPropiedad &f" + prop + " &aactualizada."));
            return;
        }

        // Actions
        switch (op) {
            case "define" -> {
                if (!(sender instanceof Player p)) return;
                plugin.getLandManager().setDefining(p.getUniqueId(), land.getId());
                ItemStack hoe = new ItemStack(Material.WOODEN_HOE);
                ItemMeta meta = hoe.getItemMeta();
                if (meta != null) {
                    meta.displayName(LowFireSyntParser.colorize("&6&lSelector de Terreno: &f" + land.getId()));
                    hoe.setItemMeta(meta);
                }
                p.getInventory().addItem(hoe);
                p.sendMessage(LowFireSyntParser.colorize("&eGolpea con clic &fizquierdo (Pos1) &ey &fderecho (Pos2) &epara definir &a" + land.getId()));
            }
            case "autodefineh" -> {
                if (!land.isDefined()) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cPrimero define el área X/Z con 'define'."));
                    return;
                }
                int minY = plugin.getConfig().getInt("rules.AutoDefineMinY", 0);
                int maxY = plugin.getConfig().getInt("rules.AutoDefineMaxY", 100);
                land.setBounds(land.getWorldName(), land.getMinX(), minY, land.getMinZ(), land.getMaxX(), maxY, land.getMaxZ());
                plugin.getLandManager().save();
                sender.sendMessage(LowFireSyntParser.colorize("&aAltura auto-definida de Y=&f" + minY + " &aa Y=&f" + maxY));
            }
            case "givetitle" -> {
                if (args.size() < 4) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cUso: /landmanager land " + land.getId() + " givetitle <jugador>"));
                    return;
                }
                Player target = Bukkit.getPlayer(args.get(3));
                if (target == null) {
                    sender.sendMessage(LowFireSyntParser.colorize("&cJugador offline."));
                    return;
                }
                target.getInventory().addItem(plugin.getTitleItemManager().createTitleItem(land));
                sender.sendMessage(LowFireSyntParser.colorize("&aTítulo entregado a &f" + target.getName()));
            }
            case "expropriate" -> {
                land.setOwner(null);
                land.setOwnerName(null);
                land.setForSale(false);
                land.setSellerName(null);
                land.getAdded().clear();
                land.getTrusted().clear();
                plugin.getLandManager().save();
                plugin.getHologramManager().updateVisibility();
                sender.sendMessage(LowFireSyntParser.colorize("&aTerreno &f" + land.getId() + " &aexpropiado."));
            }
            default -> sender.sendMessage(LowFireSyntParser.colorize("&cAcción desconocida: " + op));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] rawArgs) {
        List<String> out = new ArrayList<>();
        if (rawArgs.length == 1) {
            out.addAll(registry.getModuleNames());
            out.add("reload");
        } else if (rawArgs.length == 2 && rawArgs[0].equalsIgnoreCase("land")) {
            out.addAll(registry.get("land").getLifecycle());
            plugin.getLandManager().getAllLands().forEach(l -> out.add(l.getId()));
        } else if (rawArgs.length == 2 && rawArgs[0].equalsIgnoreCase("config")) {
            out.add("modify");
            out.add("reload");
        } else if (rawArgs.length == 3 && rawArgs[0].equalsIgnoreCase("config") && rawArgs[1].equalsIgnoreCase("modify")) {
            out.add("rule");
        } else if (rawArgs.length == 4 && rawArgs[0].equalsIgnoreCase("config")) {
            out.addAll(registry.get("config").getRules());
        } else if (rawArgs.length == 3 && rawArgs[0].equalsIgnoreCase("land")) {
            out.add("modify");
            out.addAll(registry.get("land").getActions());
        } else if (rawArgs.length == 4 && rawArgs[0].equalsIgnoreCase("land") && rawArgs[2].equalsIgnoreCase("modify")) {
            out.addAll(registry.get("land").getProperties());
        } else if (rawArgs.length == 5 && rawArgs[0].equalsIgnoreCase("land") && rawArgs[2].equalsIgnoreCase("modify")) {
            out.add("true");
            out.add("false");
        }
        String last = rawArgs[rawArgs.length - 1].toLowerCase();
        return out.stream().filter(s -> s.toLowerCase().startsWith(last)).toList();
    }
}

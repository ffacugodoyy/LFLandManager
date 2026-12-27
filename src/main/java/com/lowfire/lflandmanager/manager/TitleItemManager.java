package com.lowfire.lflandmanager.manager;

import com.lowfire.lflandmanager.LFLandManager;
import com.lowfire.lflandmanager.model.Land;
import com.lowfire.lowfiresynt.LowFireSyntParser;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class TitleItemManager {
    private final NamespacedKey landIdKey;
    private final NamespacedKey validKey;

    public TitleItemManager(LFLandManager plugin) {
        this.landIdKey = new NamespacedKey(plugin, "title_land_id");
        this.validKey = new NamespacedKey(plugin, "title_valid");
    }

    public ItemStack createTitleItem(Land land) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LowFireSyntParser.colorize("&e&lTítulo de Propiedad &r" + land.getDisplayName()));
            meta.lore(List.of(
                    LowFireSyntParser.colorize("&7ID: &f" + land.getId()),
                    LowFireSyntParser.colorize("&7Click derecho para reclamar este terreno."),
                    LowFireSyntParser.colorize("&8Documento oficial de LuckyLand")
            ));
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(landIdKey, PersistentDataType.STRING, land.getId());
            pdc.set(validKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public String getValidLandId(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        if (pdc.getOrDefault(validKey, PersistentDataType.BYTE, (byte) 0) != (byte) 1) return null;
        return pdc.get(landIdKey, PersistentDataType.STRING);
    }
}

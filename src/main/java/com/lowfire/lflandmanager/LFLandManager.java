package com.lowfire.lflandmanager;

import com.lowfire.lflandmanager.command.LandCommand;
import com.lowfire.lflandmanager.command.LandManagerCommand;
import com.lowfire.lflandmanager.listener.LandListener;
import com.lowfire.lflandmanager.manager.HologramManager;
import com.lowfire.lflandmanager.manager.LandManager;
import com.lowfire.lflandmanager.manager.TitleItemManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LFLandManager extends JavaPlugin {

    private LandManager landManager;
    private HologramManager hologramManager;
    private TitleItemManager titleItemManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.titleItemManager = new TitleItemManager(this);
        this.hologramManager = new HologramManager(this);
        this.landManager = new LandManager(this);
        this.landManager.load();

        LandManagerCommand lmCmd = new LandManagerCommand(this);
        getCommand("landmanager").setExecutor(lmCmd);
        getCommand("landmanager").setTabCompleter(lmCmd);
        getCommand("land").setExecutor(new LandCommand(this));

        getServer().getPluginManager().registerEvents(new LandListener(this), this);

        // Actualización de hologramas cada 2 segundos (40 ticks)
        getServer().getScheduler().runTaskTimer(this, () -> hologramManager.updateVisibility(), 40L, 40L);

        getLogger().info("LFLandManager habilitado con LowFireSynt.");
    }

    @Override
    public void onDisable() {
        if (hologramManager != null) hologramManager.removeAll();
        if (landManager != null) landManager.save();
    }

    public void reloadAll() {
        reloadConfig();
        hologramManager.removeAll();
        landManager.load();
        hologramManager.updateVisibility();
    }

    public LandManager getLandManager() { return landManager; }
    public HologramManager getHologramManager() { return hologramManager; }
    public TitleItemManager getTitleItemManager() { return titleItemManager; }
}

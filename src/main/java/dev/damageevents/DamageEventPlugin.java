package dev.damageevents;

import org.bukkit.plugin.java.JavaPlugin;

public class DamageEventPlugin extends JavaPlugin {

    private static DamageEventPlugin instance;
    private EventManager eventManager;

    @Override
    public void onEnable() {
        instance = this;
        eventManager = new EventManager(this);

        getServer().getPluginManager().registerEvents(new DamageListener(this), this);
        getCommand("damageevents").setExecutor(new DamageEventsCommand(this));

        getLogger().info("DamageEvents Plugin aktiviert!");
    }

    @Override
    public void onDisable() {
        getLogger().info("DamageEvents Plugin deaktiviert!");
    }

    public static DamageEventPlugin getInstance() { return instance; }
    public EventManager getEventManager() { return eventManager; }
}
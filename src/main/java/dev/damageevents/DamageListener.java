package dev.damageevents;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.entity.Player;

public class DamageListener implements Listener {

    private final DamageEventPlugin plugin;

    public DamageListener(DamageEventPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!plugin.getEventManager().isEnabled()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getFinalDamage() <= 0) return;

        plugin.getEventManager().fireRandomEvent(
                player,
                player.getWorld().getPlayers()
        );
    }
}
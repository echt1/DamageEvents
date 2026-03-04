package dev.damageevents;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class EventManager {

    private final DamageEventPlugin plugin;
    private boolean enabled = true;

    // Cooldown damit nicht jeder Tick ein Event feuert
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 2000;

    public EventManager(DamageEventPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /**
     * Gewichtungssystem:
     * COMMON   (60%) - nervig aber run bleibt machbar
     * UNCOMMON (25%) - spürbare Behinderung
     * RARE     (10%) - krasse Behinderung
     * EPIC      (5%) - potentieller Run-Killer
     */
    public enum Rarity {
        COMMON(60), UNCOMMON(25), RARE(10), EPIC(5);
        final int weight;
        Rarity(int weight) { this.weight = weight; }
    }

    public record GameEvent(String name, String description, Rarity rarity, Runnable action) {}

    public void fireRandomEvent(Player damagedPlayer, Collection<? extends Player> allPlayers) {
        // Cooldown check
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(damagedPlayer.getUniqueId())) {
            if (now - cooldowns.get(damagedPlayer.getUniqueId()) < COOLDOWN_MS) return;
        }
        cooldowns.put(damagedPlayer.getUniqueId(), now);

        List<GameEvent> events = buildEventList(damagedPlayer, allPlayers);
        GameEvent chosen = pickWeighted(events);

        // Ankündigung an alle
        String rarityColor = switch (chosen.rarity()) {
            case COMMON -> "§a";
            case UNCOMMON -> "§e";
            case RARE -> "§c";
            case EPIC -> "§5";
        };

        for (Player p : allPlayers) {
            p.sendMessage("§8[§6DamageEvent§8] " + rarityColor + "§l" + chosen.rarity().name()
                    + " §r§7| §f" + chosen.name());
            p.sendMessage("§7→ " + chosen.description());
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }

        chosen.action().run();
    }

    private GameEvent pickWeighted(List<GameEvent> events) {
        int totalWeight = events.stream().mapToInt(e -> e.rarity().weight).sum();
        int roll = new Random().nextInt(totalWeight);
        int cumulative = 0;
        for (GameEvent e : events) {
            cumulative += e.rarity().weight;
            if (roll < cumulative) return e;
        }
        return events.get(0);
    }

    private List<GameEvent> buildEventList(Player victim, Collection<? extends Player> allPlayers) {
        List<GameEvent> events = new ArrayList<>();
        Random rng = new Random();

        // ─── COMMON ───────────────────────────────────────────────────────────

        events.add(new GameEvent(
                "Hunger",
                "Alle bekommen für 15s Hunger III",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.HUNGER, 300, 2)))
        ));

        events.add(new GameEvent(
                "Langsam",
                "Alle bekommen für 10s Slowness II",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.SLOWNESS, 200, 1)))
        ));

        events.add(new GameEvent(
                "Blindflug",
                "Alle haben für 5s Blindness",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.BLINDNESS, 100, 0)))
        ));

        events.add(new GameEvent(
                "Hunger reset",
                "Alle Spieler verlieren all ihren Hunger",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.setFoodLevel(0))
        ));

        events.add(new GameEvent(
                "Nausea",
                "Alle haben für 10s Nausea",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.NAUSEA, 200, 0)))
        ));

        events.add(new GameEvent(
                "Keine Sicht",
                "Alle haben für 8s Night Vision weg + Darkness",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> {
                    p.removePotionEffect(PotionEffectType.NIGHT_VISION);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 160, 0));
                })
        ));

        events.add(new GameEvent(
                "Speed boost",
                "Alle bekommen für 20s Speed III (Chaos!)",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.SPEED, 400, 2)))
        ));

        events.add(new GameEvent(
                "Levitation kurz",
                "Alle schweben für 3s",
                Rarity.COMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.LEVITATION, 60, 0)))
        ));

        // ─── UNCOMMON ─────────────────────────────────────────────────────────

        events.add(new GameEvent(
                "Hotbar shuffle",
                "Der Hotbar-Inhalt von " + victim.getName() + " wird durchgemischt",
                Rarity.UNCOMMON,
                () -> {
                    ItemStack[] hotbar = new ItemStack[9];
                    for (int i = 0; i < 9; i++) hotbar[i] = victim.getInventory().getItem(i);
                    List<ItemStack> list = new ArrayList<>(Arrays.asList(hotbar));
                    Collections.shuffle(list);
                    for (int i = 0; i < 9; i++) victim.getInventory().setItem(i, list.get(i));
                    victim.updateInventory();
                }
        ));

        events.add(new GameEvent(
                "Zufälliger Teleport",
                victim.getName() + " wird 50-150 Blöcke in eine zufällige Richtung getp'd",
                Rarity.UNCOMMON,
                () -> {
                    double angle = rng.nextDouble() * 2 * Math.PI;
                    double dist = 50 + rng.nextDouble() * 100;
                    Location loc = victim.getLocation().clone().add(
                            Math.cos(angle) * dist, 0, Math.sin(angle) * dist);
                    loc.setY(victim.getWorld().getHighestBlockYAt(loc) + 1);
                    victim.teleport(loc);
                }
        ));

        events.add(new GameEvent(
                "Alle tauschen Positionen",
                "Alle Spieler werden zu zufälligen anderen Spielern getp'd",
                Rarity.UNCOMMON,
                () -> {
                    List<Player> players = new ArrayList<>(allPlayers);
                    if (players.size() < 2) return;
                    List<Location> locs = new ArrayList<>();
                    for (Player p : players) locs.add(p.getLocation().clone());
                    Collections.shuffle(locs);
                    for (int i = 0; i < players.size(); i++) players.get(i).teleport(locs.get(i));
                }
        ));

        events.add(new GameEvent(
                "Tickspeed x5",
                "Tickspeed wird für 5s auf 100 gesetzt",
                Rarity.UNCOMMON,
                () -> {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule randomTickSpeed 100");
                    new BukkitRunnable() {
                        @Override public void run() {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule randomTickSpeed 3");
                        }
                    }.runTaskLater(plugin, 100L);
                }
        ));

        events.add(new GameEvent(
                "Mining Fatigue",
                "Alle haben für 30s Mining Fatigue III",
                Rarity.UNCOMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.MINING_FATIGUE, 600, 2)))
        ));

        events.add(new GameEvent(
                "Schwerkraft aus",
                "Alle haben für 6s Levitation V",
                Rarity.UNCOMMON,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.LEVITATION, 120, 4)))
        ));

        events.add(new GameEvent(
                "Held Item drop",
                victim.getName() + " droppt sein aktuell gehaltenes Item",
                Rarity.UNCOMMON,
                () -> {
                    ItemStack held = victim.getInventory().getItemInMainHand();
                    if (held.getType() != Material.AIR) {
                        victim.getWorld().dropItemNaturally(victim.getLocation(), held);
                        victim.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
                    }
                }
        ));

        // ─── RARE ─────────────────────────────────────────────────────────────

        events.add(new GameEvent(
                "Rüstung weg",
                victim.getName() + " verliert seine Rüstung (dropped auf dem Boden)",
                Rarity.RARE,
                () -> {
                    ItemStack[] armor = victim.getInventory().getArmorContents();
                    for (ItemStack piece : armor) {
                        if (piece != null && piece.getType() != Material.AIR)
                            victim.getWorld().dropItemNaturally(victim.getLocation(), piece);
                    }
                    victim.getInventory().setArmorContents(new ItemStack[4]);
                    victim.updateInventory();
                }
        ));

        events.add(new GameEvent(
                "Alle Effekte weg",
                "Alle aktiven Potioneffekte werden entfernt",
                Rarity.RARE,
                () -> allPlayers.forEach(p -> p.getActivePotionEffects()
                        .forEach(e -> p.removePotionEffect(e.getType())))
        ));

        events.add(new GameEvent(
                "Dimension Roulette",
                victim.getName() + " wird in den Nether teleportiert (oder zurück wenn schon drin)",
                Rarity.RARE,
                () -> {
                    World overworld = Bukkit.getWorlds().get(0);
                    World nether = Bukkit.getWorld("world_nether");
                    if (nether == null) return;
                    if (victim.getWorld().getEnvironment() == World.Environment.NETHER) {
                        victim.teleport(overworld.getSpawnLocation());
                    } else {
                        victim.teleport(nether.getSpawnLocation());
                    }
                }
        ));

        events.add(new GameEvent(
                "Speed -100%",
                victim.getName() + " hat für 20s Slowness X (quasi eingefroren)",
                Rarity.RARE,
                () -> victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 400, 9))
        ));

        events.add(new GameEvent(
                "Zufälliges Attribut geändert",
                victim.getName() + " bekommt zufällig geänderte Max-Health oder Speed",
                Rarity.RARE,
                () -> {
                    if (rng.nextBoolean()) {
                        AttributeInstance health = victim.getAttribute(Attribute.MAX_HEALTH);
                        if (health != null) {
                            double newVal = Math.max(2, health.getBaseValue() + (rng.nextBoolean() ? -4 : 4));
                            health.setBaseValue(Math.min(newVal, 40));
                            victim.setHealth(Math.min(victim.getHealth(), newVal));
                        }
                    } else {
                        AttributeInstance speed = victim.getAttribute(Attribute.MOVEMENT_SPEED);
                        if (speed != null) {
                            double base = 0.1;
                            speed.setBaseValue(rng.nextBoolean() ? base * 0.4 : base * 2.0);
                            // Reset nach 30s
                            new BukkitRunnable() {
                                @Override public void run() { speed.setBaseValue(base); }
                            }.runTaskLater(plugin, 600L);
                        }
                    }
                }
        ));

        // ─── EPIC ─────────────────────────────────────────────────────────────

        events.add(new GameEvent(
                "💀 Inventar clear",
                victim.getName() + " verliert ALLES im Inventar (dropped auf dem Boden)",
                Rarity.EPIC,
                () -> {
                    for (ItemStack item : victim.getInventory().getContents()) {
                        if (item != null && item.getType() != Material.AIR)
                            victim.getWorld().dropItemNaturally(victim.getLocation(), item);
                    }
                    victim.getInventory().clear();
                    victim.updateInventory();
                }
        ));

        events.add(new GameEvent(
                "💀 Alle sterben",
                "Alle Spieler werden auf 0.5 Herzen gesetzt",
                Rarity.EPIC,
                () -> allPlayers.forEach(p -> p.setHealth(1.0))
        ));

        events.add(new GameEvent(
                "💀 Welt-Tickspeed x50",
                "Tickspeed auf 1000 für 3 Sekunden – Chaos pur",
                Rarity.EPIC,
                () -> {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule randomTickSpeed 1000");
                    new BukkitRunnable() {
                        @Override public void run() {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule randomTickSpeed 3");
                        }
                    }.runTaskLater(plugin, 60L);
                }
        ));

        events.add(new GameEvent(
                "💀 Alle tauschen Inventare",
                "Alle Spieler tauschen ihre kompletten Inventare",
                Rarity.EPIC,
                () -> {
                    List<Player> players = new ArrayList<>(allPlayers);
                    if (players.size() < 2) return;
                    List<ItemStack[]> inventories = new ArrayList<>();
                    for (Player p : players) inventories.add(p.getInventory().getContents().clone());
                    Collections.shuffle(inventories);
                    for (int i = 0; i < players.size(); i++) {
                        players.get(i).getInventory().setContents(inventories.get(i));
                        players.get(i).updateInventory();
                    }
                }
        ));

        events.add(new GameEvent(
                "💀 Schwerkraft 0",
                "Alle schweben für 30s ins Nichts (Levitation VIII)",
                Rarity.EPIC,
                () -> allPlayers.forEach(p -> p.addPotionEffect(
                        new PotionEffect(PotionEffectType.LEVITATION, 600, 7)))
        ));

        return events;
    }
}
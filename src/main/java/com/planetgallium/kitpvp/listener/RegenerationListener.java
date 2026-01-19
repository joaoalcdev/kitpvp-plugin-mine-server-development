package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Handles custom slow regeneration for players in the arena.
 * Disables natural Minecraft regeneration and applies a configurable slow regen.
 */
public class RegenerationListener implements Listener {

    private final Game plugin;
    private final Resource config;
    
    // Configuration values
    private final boolean enabled;
    private final double regenAmount;      // Amount of HP to regenerate (1 HP = 0.5 hearts)
    private final long regenInterval;      // Interval in ticks (20 ticks = 1 second)
    private final boolean blockNaturalRegen;
    private final double minHunger;        // Minimum hunger to regenerate

    public RegenerationListener(Game plugin) {
        this.plugin = plugin;
        this.config = plugin.getResources().getConfig();
        
        // Load configuration with defaults
        this.enabled = config.contains("Regeneration.Enabled") ? 
                config.getBoolean("Regeneration.Enabled") : true;
        this.regenAmount = config.contains("Regeneration.Amount") ? 
                config.getDouble("Regeneration.Amount") : 1.0;  // 0.5 hearts = 1 HP
        this.regenInterval = config.contains("Regeneration.Interval") ? 
                config.getLong("Regeneration.Interval") : 30L;  // 1.5 seconds = 30 ticks
        this.blockNaturalRegen = config.contains("Regeneration.BlockNaturalRegen") ? 
                config.getBoolean("Regeneration.BlockNaturalRegen") : true;
        this.minHunger = config.contains("Regeneration.MinHunger") ? 
                config.getDouble("Regeneration.MinHunger") : 6.0;  // Minimum hunger level
        
        // Start the regeneration task if enabled
        if (enabled) {
            startRegenTask();
        }
    }

    /**
     * Block natural Minecraft regeneration
     */
    @EventHandler
    public void onNaturalRegen(EntityRegainHealthEvent e) {
        if (!enabled || !blockNaturalRegen) {
            return;
        }
        
        if (!(e.getEntity() instanceof Player)) {
            return;
        }
        
        Player player = (Player) e.getEntity();
        
        // Only block regeneration for players in arena
        if (!Toolkit.inArena(player)) {
            return;
        }
        
        // Block natural regeneration (saturation and hunger-based regen)
        if (e.getRegainReason() == RegainReason.SATIATED || 
            e.getRegainReason() == RegainReason.REGEN) {
            e.setCancelled(true);
        }
    }

    /**
     * Start the custom regeneration task
     */
    private void startRegenTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    // Only regenerate players in arena
                    if (!Toolkit.inArena(player)) {
                        continue;
                    }
                    
                    // Check if player has a kit (optional, for protection)
                    if (!plugin.getArena().getKits().playerHasKit(player.getName())) {
                        continue;
                    }
                    
                    // Check hunger level
                    if (player.getFoodLevel() < minHunger) {
                        continue;
                    }
                    
                    // Check if player needs healing
                    double currentHealth = player.getHealth();
                    double maxHealth = getMaxHealth(player);
                    
                    if (currentHealth >= maxHealth) {
                        continue;
                    }
                    
                    // Apply regeneration
                    double newHealth = Math.min(currentHealth + regenAmount, maxHealth);
                    player.setHealth(newHealth);
                }
            }
        }.runTaskTimer(plugin, regenInterval, regenInterval);
    }
    
    /**
     * Get the max health of a player (compatible with different Minecraft versions)
     */
    private double getMaxHealth(Player player) {
        try {
            // 1.9+ method
            return player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
        } catch (NoSuchMethodError | NoClassDefFoundError e) {
            // Fallback for older versions
            return player.getMaxHealth();
        }
    }
}

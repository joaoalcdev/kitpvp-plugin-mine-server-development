package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.util.Vector;

public class StomperListener implements Listener {

    private final Game plugin;
    private final Arena arena;
    private final Resource config;

    // Configuration values
    private final double radius;
    private final double damageMultiplier;
    private final boolean cancelFallDamage;
    private final boolean knockbackEnabled;
    private final double knockbackStrength;
    private final boolean particlesEnabled;
    private final boolean soundEnabled;

    public StomperListener(Game plugin) {
        this.plugin = plugin;
        this.arena = plugin.getArena();
        this.config = plugin.getResources().getConfig();

        // Load configuration values with defaults
        this.radius = config.contains("Stomper.Radius") ? 
                config.getDouble("Stomper.Radius") : 5.0;
        this.damageMultiplier = config.contains("Stomper.DamageMultiplier") ? 
                config.getDouble("Stomper.DamageMultiplier") : 1.0;
        this.cancelFallDamage = config.contains("Stomper.CancelFallDamage") ? 
                config.getBoolean("Stomper.CancelFallDamage") : true;
        this.knockbackEnabled = config.contains("Stomper.Knockback.Enabled") ? 
                config.getBoolean("Stomper.Knockback.Enabled") : true;
        this.knockbackStrength = config.contains("Stomper.Knockback.Strength") ? 
                config.getDouble("Stomper.Knockback.Strength") : 0.5;
        this.particlesEnabled = config.contains("Stomper.Particles.Enabled") ? 
                config.getBoolean("Stomper.Particles.Enabled") : true;
        this.soundEnabled = config.contains("Stomper.Sound.Enabled") ? 
                config.getBoolean("Stomper.Sound.Enabled") : true;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFallDamage(EntityDamageEvent e) {
        // Check if it's a player taking fall damage
        if (!(e.getEntity() instanceof Player)) {
            return;
        }

        if (e.getCause() != DamageCause.FALL) {
            return;
        }

        Player stomper = (Player) e.getEntity();

        // Check if player is in arena
        if (!Toolkit.inArena(stomper)) {
            return;
        }

        // Check if player has the Stomper kit
        if (!arena.getKits().playerHasKit(stomper.getName())) {
            return;
        }

        String playerKit = arena.getKits().getKitOfPlayer(stomper.getName()).getName();
        if (!playerKit.equalsIgnoreCase("Stomper")) {
            return;
        }

        // ALWAYS cancel fall damage for Stomper kit
        e.setCancelled(true);

        // Get the fall damage that would be applied
        double fallDamage = e.getDamage();

        // Minimum fall damage to trigger stomp (prevent accidental small jumps)
        if (fallDamage < 1.0) {
            return;
        }

        // Calculate damage to apply to nearby players
        double damageToApply = fallDamage * damageMultiplier;
        Location stomperLocation = stomper.getLocation();

        // Find and damage nearby players
        int playersHit = 0;
        int playersBlocked = 0;
        
        for (Player nearbyPlayer : stomper.getWorld().getPlayers()) {
            // Skip the stomper himself
            if (nearbyPlayer.getName().equals(stomper.getName())) {
                continue;
            }

            // Check if nearby player is in arena
            if (!Toolkit.inArena(nearbyPlayer)) {
                continue;
            }

            // Check if nearby player has a kit (protected players without kit)
            if (!arena.getKits().playerHasKit(nearbyPlayer.getName())) {
                if (config.getBoolean("Arena.NoKitProtection")) {
                    continue;
                }
            }

            // Check distance
            double distance = nearbyPlayer.getLocation().distance(stomperLocation);
            if (distance > radius) {
                continue;
            }

            // CHECK: Anti-Stomper protection
            if (arena.getAntiKitManager().hasAntiKit(nearbyPlayer.getName(), "Stomper")) {
                // Player has Anti-Stomper, they are immune
                String antiKitMessage = config.contains("Stomper.AntiKitMessage") ?
                        config.fetchString("Stomper.AntiKitMessage") :
                        "%prefix% &7Your &bAnti-Stomper &7blocked the stomp attack!";
                nearbyPlayer.sendMessage(Toolkit.translate(antiKitMessage));
                Toolkit.playSoundToPlayer(nearbyPlayer, "ITEM_SHIELD_BLOCK", 1);
                playersBlocked++;
                continue;
            }

            // CHECK: Sneaking (shift) protection
            if (nearbyPlayer.isSneaking()) {
                // Player is sneaking, they blocked the stomp
                String sneakMessage = config.contains("Stomper.SneakBlockMessage") ?
                        config.fetchString("Stomper.SneakBlockMessage") :
                        "%prefix% &7You blocked the stomp by sneaking!";
                nearbyPlayer.sendMessage(Toolkit.translate(sneakMessage));
                Toolkit.playSoundToPlayer(nearbyPlayer, "ITEM_SHIELD_BLOCK", 1);
                playersBlocked++;
                continue;
            }

            // Calculate damage based on distance (closer = more damage)
            double distanceMultiplier = 1.0 - (distance / radius);
            double finalDamage = damageToApply * distanceMultiplier;

            // Apply damage
            nearbyPlayer.damage(finalDamage, stomper);

            // Apply knockback (push players away from stomper)
            if (knockbackEnabled) {
                Vector knockback = nearbyPlayer.getLocation().toVector()
                        .subtract(stomperLocation.toVector())
                        .normalize()
                        .multiply(knockbackStrength)
                        .setY(0.3);
                nearbyPlayer.setVelocity(knockback);
            }

            // Update hit cache for death messages
            arena.getHitCache().put(nearbyPlayer.getName(), stomper.getName());

            playersHit++;
        }

        // Only cancel fall damage and play effects if we hit someone
        if (playersHit > 0) {
            // Cancel fall damage to stomper
            if (cancelFallDamage) {
                e.setCancelled(true);
            }

            // Play effects
            if (particlesEnabled) {
                playStompEffects(stomperLocation);
            }

            if (soundEnabled) {
                playStompSound(stomper);
            }

            // Send message to stomper
            String message = config.contains("Stomper.Message") ?
                    config.fetchString("Stomper.Message") :
                    "%prefix% &7You stomped &b%count% &7player(s) for &c%damage% &7damage!";
            
            message = message.replace("%count%", String.valueOf(playersHit))
                    .replace("%damage%", String.format("%.1f", damageToApply));
            stomper.sendMessage(Toolkit.translate(message));
        }
    }

    private void playStompEffects(Location location) {
        // Play ground pound effect
        location.getWorld().playEffect(location, Effect.STEP_SOUND, 1);
        
        // Create a circle of particles around the stomp location
        for (int i = 0; i < 20; i++) {
            double angle = 2 * Math.PI * i / 20;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            Location particleLoc = location.clone().add(x, 0.1, z);
            location.getWorld().playEffect(particleLoc, Effect.STEP_SOUND, 1);
        }
    }

    private void playStompSound(Player stomper) {
        String soundName = config.contains("Stomper.Sound.Sound") ?
                config.fetchString("Stomper.Sound.Sound") : "ENTITY_GENERIC_EXPLODE";
        int pitch = config.contains("Stomper.Sound.Pitch") ?
                config.getInt("Stomper.Sound.Pitch") : 1;

        Toolkit.playSoundToPlayer(stomper, soundName, pitch);
        
        // Also play sound to nearby players
        for (Player nearbyPlayer : stomper.getWorld().getPlayers()) {
            if (nearbyPlayer.getLocation().distance(stomper.getLocation()) <= radius * 2) {
                Toolkit.playSoundToPlayer(nearbyPlayer, soundName, pitch);
            }
        }
    }
}

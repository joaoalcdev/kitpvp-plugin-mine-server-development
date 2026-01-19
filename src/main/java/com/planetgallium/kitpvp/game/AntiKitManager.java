package com.planetgallium.kitpvp.game;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Manages Anti-Kits for players.
 * Anti-Kits provide immunity against specific kit abilities.
 */
public class AntiKitManager {

    private final Game plugin;
    private final Resources resources;
    private final Resource config;
    
    // Map of player name -> Set of anti-kit names they have active
    private final Map<String, Set<String>> playerAntiKits;
    
    // Available anti-kits (loaded from antikits/ folder)
    private final Set<String> availableAntiKits;

    public AntiKitManager(Game plugin) {
        this.plugin = plugin;
        this.resources = plugin.getResources();
        this.config = plugin.getResources().getConfig();
        this.playerAntiKits = new HashMap<>();
        this.availableAntiKits = new HashSet<>();
        
        loadAvailableAntiKits();
    }

    private void loadAvailableAntiKits() {
        availableAntiKits.clear();
        
        // Load anti-kits from the antikits/ folder
        for (Resource antiKitResource : resources.getAntiKitResources()) {
            if (antiKitResource.contains("AntiKit.TargetKit")) {
                String targetKit = antiKitResource.fetchString("AntiKit.TargetKit");
                availableAntiKits.add(targetKit.toLowerCase());
                Toolkit.printToConsole("§7[§b§lKIT-PVP§7] §7Loaded Anti-Kit: §b" + targetKit);
            }
        }
        
        // Fallback: if no anti-kits were loaded from folder, add default
        if (availableAntiKits.isEmpty()) {
            availableAntiKits.add("stomper");
            Toolkit.printToConsole("§7[§b§lKIT-PVP§7] §7Loaded default Anti-Kit: §bStomper");
        }
    }

    /**
     * Reload anti-kits from the folder
     */
    public void reload() {
        loadAvailableAntiKits();
    }

    /**
     * Check if a player has a specific anti-kit active
     */
    public boolean hasAntiKit(String playerName, String kitName) {
        if (!playerAntiKits.containsKey(playerName)) {
            return false;
        }
        return playerAntiKits.get(playerName).contains(kitName.toLowerCase());
    }

    /**
     * Add an anti-kit to a player
     */
    public void addAntiKit(Player player, String kitName) {
        String playerName = player.getName();
        String kitNameLower = kitName.toLowerCase();
        
        if (!playerAntiKits.containsKey(playerName)) {
            playerAntiKits.put(playerName, new HashSet<>());
        }
        
        playerAntiKits.get(playerName).add(kitNameLower);
        
        // Try to get message from anti-kit specific config first
        Resource antiKitConfig = resources.getAntiKit(kitName);
        String message;
        
        if (antiKitConfig != null && antiKitConfig.contains("Messages.Selected")) {
            message = antiKitConfig.fetchString("Messages.Selected");
        } else if (config.contains("AntiKit.Messages.Selected")) {
            message = config.fetchString("AntiKit.Messages.Selected");
        } else {
            message = "%prefix% &7Você selecionou &bAnti-%kit%&7. Agora você está imune às habilidades do &b%kit%&7!";
        }
        
        player.sendMessage(Toolkit.translate(message.replace("%kit%", kitName)));
        Toolkit.playSoundToPlayer(player, "ENTITY_PLAYER_LEVELUP", 1);
    }

    /**
     * Remove an anti-kit from a player
     */
    public void removeAntiKit(Player player, String kitName) {
        String playerName = player.getName();
        String kitNameLower = kitName.toLowerCase();
        
        if (playerAntiKits.containsKey(playerName)) {
            playerAntiKits.get(playerName).remove(kitNameLower);
            
            // Try to get message from anti-kit specific config first
            Resource antiKitConfig = resources.getAntiKit(kitName);
            String message;
            
            if (antiKitConfig != null && antiKitConfig.contains("Messages.Removed")) {
                message = antiKitConfig.fetchString("Messages.Removed");
            } else if (config.contains("AntiKit.Messages.Removed")) {
                message = config.fetchString("AntiKit.Messages.Removed");
            } else {
                message = "%prefix% &7Você removeu &bAnti-%kit%&7. Você não está mais imune às habilidades do &b%kit%&7.";
            }
            
            player.sendMessage(Toolkit.translate(message.replace("%kit%", kitName)));
            Toolkit.playSoundToPlayer(player, "UI_BUTTON_CLICK", 1);
        }
    }

    /**
     * Toggle an anti-kit for a player
     */
    public void toggleAntiKit(Player player, String kitName) {
        if (hasAntiKit(player.getName(), kitName)) {
            removeAntiKit(player, kitName);
        } else {
            addAntiKit(player, kitName);
        }
    }

    /**
     * Clear all anti-kits for a player
     */
    public void clearAntiKits(String playerName) {
        playerAntiKits.remove(playerName);
    }

    /**
     * Get all active anti-kits for a player
     */
    public Set<String> getPlayerAntiKits(String playerName) {
        if (!playerAntiKits.containsKey(playerName)) {
            return new HashSet<>();
        }
        return new HashSet<>(playerAntiKits.get(playerName));
    }

    /**
     * Get all available anti-kits
     */
    public Set<String> getAvailableAntiKits() {
        return new HashSet<>(availableAntiKits);
    }

    /**
     * Check if an anti-kit exists
     */
    public boolean isValidAntiKit(String kitName) {
        return availableAntiKits.contains(kitName.toLowerCase());
    }

    /**
     * Add a new available anti-kit
     */
    public void registerAntiKit(String kitName) {
        availableAntiKits.add(kitName.toLowerCase());
    }
    
    /**
     * Get the configuration resource for a specific anti-kit
     */
    public Resource getAntiKitConfig(String kitName) {
        return resources.getAntiKit(kitName);
    }
}

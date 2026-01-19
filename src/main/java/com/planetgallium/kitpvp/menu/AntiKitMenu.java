package com.planetgallium.kitpvp.menu;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.AntiKitManager;
import com.planetgallium.kitpvp.util.Menu;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Set;

/**
 * Menu for selecting Anti-Kits
 */
public class AntiKitMenu {

    private final Resources resources;
    private final AntiKitManager antiKitManager;

    public AntiKitMenu(Resources resources, AntiKitManager antiKitManager) {
        this.resources = resources;
        this.antiKitManager = antiKitManager;
    }

    public void open(Player player) {
        Resource antiKitConfig = resources.getAntiKitMenu();
        
        String title = antiKitConfig.contains("AntiKitMenu.General.Title") ?
                antiKitConfig.fetchString("AntiKitMenu.General.Title") : "Anti-Kits";
        int size = antiKitConfig.contains("AntiKitMenu.General.Size") ?
                antiKitConfig.getInt("AntiKitMenu.General.Size") : 27;

        Menu menu = new Menu(title, new AntiKitHolder(), size);

        // Get player's active anti-kits
        Set<String> activeAntiKits = antiKitManager.getPlayerAntiKits(player.getName());

        // Load items from config
        if (antiKitConfig.contains("AntiKitMenu.Items")) {
            ConfigurationSection section = antiKitConfig.getConfigurationSection("AntiKitMenu.Items");

            for (String slot : section.getKeys(false)) {
                String itemPath = "AntiKitMenu.Items." + slot;

                String name = antiKitConfig.fetchString(itemPath + ".Name");
                String materialName = antiKitConfig.fetchString(itemPath + ".Material");
                String activeMaterialName = antiKitConfig.contains(itemPath + ".ActiveMaterial") ?
                        antiKitConfig.fetchString(itemPath + ".ActiveMaterial") : materialName;
                
                String antiKitName = antiKitConfig.contains(itemPath + ".AntiKit") ?
                        antiKitConfig.fetchString(itemPath + ".AntiKit") : "";
                
                List<String> lore = antiKitConfig.getStringList(itemPath + ".Lore");
                List<String> activeLore = antiKitConfig.contains(itemPath + ".ActiveLore") ?
                        antiKitConfig.getStringList(itemPath + ".ActiveLore") : lore;

                // Check if this anti-kit is active for the player
                boolean isActive = !antiKitName.isEmpty() && activeAntiKits.contains(antiKitName.toLowerCase());
                
                // Use active material and lore if the anti-kit is active
                Material material = Toolkit.safeMaterial(isActive ? activeMaterialName : materialName);
                List<String> finalLore = isActive ? activeLore : lore;
                
                // Replace status placeholder
                String status = isActive ? "&a&lATIVO" : "&c&lINATIVO";
                name = name.replace("%status%", status);
                
                menu.addItem(name, material, finalLore, Integer.parseInt(slot));
            }
        }

        menu.openMenu(player);
    }
}

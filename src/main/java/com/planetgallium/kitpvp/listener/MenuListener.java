package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.menu.AntiKitHolder;
import com.planetgallium.kitpvp.menu.KitHolder;
import com.planetgallium.kitpvp.menu.PreviewHolder;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitRunnable;

public class MenuListener implements Listener {

    private final Game plugin;
    private final Arena arena;
    private final Resources resources;
    private final Resource config;
    private final Resource menuConfig;

    public MenuListener(Game plugin) {
        this.plugin = plugin;
        this.arena = plugin.getArena();
        this.resources = plugin.getResources();
        this.config = plugin.getResources().getConfig();
        this.menuConfig = plugin.getResources().getMenu();
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getClickedInventory() != null) {
            Player p = (Player) e.getWhoClicked();

            Inventory originInventory = e.getClickedInventory();
            Inventory clickedInventory = e.getInventory();

            // to prevent adding items into the inventory
            if (originInventory.getType() == InventoryType.PLAYER && clickedInventory.getType() == InventoryType.CHEST) {
                if (clickedInventory.getHolder() instanceof KitHolder ||
                        clickedInventory.getHolder() instanceof PreviewHolder ||
                        clickedInventory.getHolder() instanceof AntiKitHolder) {
                    e.setCancelled(true);
                    return;
                }
            }

            if (e.getClickedInventory().getHolder() instanceof KitHolder) {

                Inventory openMenu = e.getClickedInventory();
                String itemPath = "Menu.Items." + e.getSlot();

                if (menuConfig.contains(itemPath)) {
                    if (openMenu.getItem(e.getSlot()) != null) {
                        e.setCancelled(true);
                        p.closeInventory();

                        String clickType = e.getClick() == ClickType.LEFT ? "Left-Click" : "Right-Click";

                        if (menuConfig.contains(itemPath + ".Commands")) {
                            new BukkitRunnable() {
                                @Override
                                public void run() {
                                    Toolkit.runCommands(p,
                                            menuConfig.getStringList(itemPath + ".Commands." + clickType),
                                            "none", "none");
                                }
                            }.runTaskLater(plugin, 1L);
                        }
                    }
                }

            } else if (e.getClickedInventory().getHolder() instanceof PreviewHolder) {

                if (e.getSlot() == 8) {
                    p.closeInventory();

                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            Toolkit.runCommands(p, config.getStringList("PreviewMenuBackArrowCommands"), "none", "none");
                        }
                    }.runTaskLater(plugin, 1L);

                } else {
                    e.setCancelled(true);
                }
                
            } else if (e.getClickedInventory().getHolder() instanceof AntiKitHolder) {
                e.setCancelled(true);
                
                Resource antiKitConfig = resources.getAntiKitMenu();
                String itemPath = "AntiKitMenu.Items." + e.getSlot();
                
                if (antiKitConfig.contains(itemPath)) {
                    Inventory openMenu = e.getClickedInventory();
                    
                    if (openMenu.getItem(e.getSlot()) != null) {
                        // Check if this item has an AntiKit associated
                        if (antiKitConfig.contains(itemPath + ".AntiKit")) {
                            String antiKitName = antiKitConfig.fetchString(itemPath + ".AntiKit");
                            
                            // Toggle the anti-kit
                            arena.getAntiKitManager().toggleAntiKit(p, antiKitName);
                            
                            // Reopen the menu to show updated status
                            p.closeInventory();
                            new BukkitRunnable() {
                                @Override
                                public void run() {
                                    arena.getMenus().getAntiKitMenu().open(p);
                                }
                            }.runTaskLater(plugin, 1L);
                            
                        } else {
                            // Close button or info item
                            String materialName = antiKitConfig.fetchString(itemPath + ".Material");
                            if (materialName.equalsIgnoreCase("BARRIER")) {
                                p.closeInventory();
                            }
                        }
                    }
                }
            }
        }
    }

}

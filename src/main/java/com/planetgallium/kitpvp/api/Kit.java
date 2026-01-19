package com.planetgallium.kitpvp.api;

import com.planetgallium.kitpvp.item.AttributeWriter;
import com.planetgallium.kitpvp.util.Cooldown;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Kit {

    private final String name;
    private String permission;
    private Cooldown cooldown;
    private int level;
    private int maxHealth;

    private final Map<String, Object> options;
    private final Map<Integer, ItemStack> inventory;
    private final List<PotionEffect> effects;

    private ItemStack kitHelmet;
    private ItemStack kitChestplate;
    private ItemStack kitLeggings;
    private ItemStack kitBoots;
    private ItemStack offhand;
    private ItemStack fill;

    public Kit(String name) {
        this.name = name;
        this.options = new HashMap<>();
        this.inventory = new HashMap<>();
        this.effects = new ArrayList<>();
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public void setCooldown(Cooldown cooldown) {
        this.cooldown = cooldown;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public void setMaxHealth(int health) {
        this.maxHealth = health;
    }

    public void setOption(String key, Object value) {
        // NOTE: using this strategy to pass data rather than using Resources class so
        // kit class can be used externally without needing access to Resources
        this.options.put(key, value);
    }

    public void setInventoryItem(int slot, ItemStack item) {
        inventory.put(slot, item);
    }

    public void addEffect(PotionEffectType type, int amplifierNonZeroBased, int durationSeconds) {
        PotionEffect effect = new PotionEffect(type, Toolkit.parsePotionEffectDuration(durationSeconds),
                amplifierNonZeroBased - 1);
        effects.add(effect);
    }

    public void setHelmet(ItemStack helmet) {
        this.kitHelmet = helmet;
    }

    public void setChestplate(ItemStack chestplate) {
        this.kitChestplate = chestplate;
    }

    public void setLeggings(ItemStack leggings) {
        this.kitLeggings = leggings;
    }

    public void setBoots(ItemStack boots) {
        this.kitBoots = boots;
    }

    public void setOffhand(ItemStack offhand) {
        this.offhand = offhand;
    }

    public void setFill(ItemStack fill) {
        this.fill = fill;
    }

    public void apply(Player player) {
        List<ItemStack> overflowItems = new ArrayList<>();
        boolean addOverflowItems = (Boolean) options.get("AddOverflowItemsOnKit");

        // Equip armor automatically - always equip, replacing any existing armor
        if (kitHelmet != null) {
            player.getInventory().setHelmet(kitHelmet);
        }

        if (kitChestplate != null) {
            player.getInventory().setChestplate(kitChestplate);
        }

        if (kitLeggings != null) {
            player.getInventory().setLeggings(kitLeggings);
        }

        if (kitBoots != null) {
            player.getInventory().setBoots(kitBoots);
        }

        Toolkit.setMaxHealth(player, maxHealth);

        // Apply kit inventory items
        for (int i = 0; i < 36; i++) {
            if (addOverflowItems) {
                // if kit wants to put an item in slot i, but slot i in player inventory is already taken
                if (inventory.containsKey(i) && player.getInventory().getItem(i) != null) {
                    overflowItems.add(inventory.get(i)); // add kit item to overflow items
                    continue; // ignore this kit item, will be accounted for with giveOverflowItems
                }
            }

            if (inventory.get(i) != null) {
                player.getInventory().setItem(i, inventory.get(i));
            }
        }

        if (offhand != null && Toolkit.versionToNumber() >= 19) {
            player.getInventory().setItemInOffHand(offhand);
        }

        if (addOverflowItems) {
            giveOverflowItems(player, overflowItems);
        }

        // Add recraft items in slots 13, 14, 15 (if not already occupied)
        boolean recraftEnabled = options.containsKey("RecraftEnabled") ? (Boolean) options.get("RecraftEnabled") : true;
        if (recraftEnabled) {
            addRecraftItems(player);
        }

        // Get recraft slots for skip check
        int bowlSlot = options.containsKey("RecraftBowlSlot") ? (Integer) options.get("RecraftBowlSlot") : 13;
        int brownSlot = options.containsKey("RecraftBrownSlot") ? (Integer) options.get("RecraftBrownSlot") : 14;
        int redSlot = options.containsKey("RecraftRedSlot") ? (Integer) options.get("RecraftRedSlot") : 15;

        // Fill empty slots with soups (uses the kit's fill item if defined, otherwise creates soup)
        boolean autoFillSoups = options.containsKey("AutoFillSoups") ? (Boolean) options.get("AutoFillSoups") : true;
        
        if (fill != null) {
            for (int i = 0; i < 36; i++) {
                // Skip recraft slots
                if (recraftEnabled && (i == bowlSlot || i == brownSlot || i == redSlot)) {
                    continue;
                }
                if (player.getInventory().getItem(i) == null) {
                    player.getInventory().setItem(i, fill);
                }
            }
        } else if (autoFillSoups) {
            // If no fill defined, fill with default soup
            fillWithSoups(player, bowlSlot, brownSlot, redSlot, recraftEnabled);
        }

        effects.stream().forEach(effect -> player.addPotionEffect(effect));
    }

    /**
     * Add recraft items (bowl, brown mushroom, red mushroom) in configurable slots
     */
    private void addRecraftItems(Player player) {
        int bowlSlot = options.containsKey("RecraftBowlSlot") ? (Integer) options.get("RecraftBowlSlot") : 13;
        int brownSlot = options.containsKey("RecraftBrownSlot") ? (Integer) options.get("RecraftBrownSlot") : 14;
        int redSlot = options.containsKey("RecraftRedSlot") ? (Integer) options.get("RecraftRedSlot") : 15;
        int amount = options.containsKey("RecraftAmount") ? (Integer) options.get("RecraftAmount") : 64;

        // Bowl
        if (player.getInventory().getItem(bowlSlot) == null) {
            ItemStack bowl = new ItemStack(Toolkit.safeMaterial("BOWL"), amount);
            player.getInventory().setItem(bowlSlot, bowl);
        }

        // Brown Mushroom
        if (player.getInventory().getItem(brownSlot) == null) {
            ItemStack brownMushroom = new ItemStack(Toolkit.safeMaterial("BROWN_MUSHROOM"), amount);
            player.getInventory().setItem(brownSlot, brownMushroom);
        }

        // Red Mushroom
        if (player.getInventory().getItem(redSlot) == null) {
            ItemStack redMushroom = new ItemStack(Toolkit.safeMaterial("RED_MUSHROOM"), amount);
            player.getInventory().setItem(redSlot, redMushroom);
        }
    }

    /**
     * Fill empty inventory slots with mushroom soup
     */
    @SuppressWarnings("unchecked")
    private void fillWithSoups(Player player, int bowlSlot, int brownSlot, int redSlot, boolean skipRecraft) {
        ItemStack soup = new ItemStack(Toolkit.safeMaterial("MUSHROOM_STEW"), 1);
        
        // Apply custom name and lore if available
        if (options.containsKey("SoupName")) {
            org.bukkit.inventory.meta.ItemMeta meta = soup.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(Toolkit.translate((String) options.get("SoupName")));
                if (options.containsKey("SoupLore")) {
                    meta.setLore(Toolkit.colorizeList((List<String>) options.get("SoupLore")));
                }
                soup.setItemMeta(meta);
            }
        }
        
        for (int i = 0; i < 36; i++) {
            // Skip recraft slots if enabled
            if (skipRecraft && (i == bowlSlot || i == brownSlot || i == redSlot)) {
                continue;
            }
            if (player.getInventory().getItem(i) == null) {
                player.getInventory().setItem(i, soup.clone());
            }
        }
    }

    private void giveOverflowItems(Player p, List<ItemStack> overflowItems) {
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getItem(i) == null) { // if empty slot found
                if (overflowItems.size() >= 1) {
                    p.getInventory().setItem(i, overflowItems.get(0));
                    overflowItems.remove(0);
                } else {
                    return; // if no overflow items left, return out of function
                }
            }
        }

        boolean dropRemainingOverflowItems = (Boolean) options.get("DropRemainingOverflowItemsOnKit");

        if (dropRemainingOverflowItems) {
            for (ItemStack remainingOverflowItem : overflowItems) {
                p.getWorld().dropItem(p.getLocation(), remainingOverflowItem);
            }
            String overflowItemsDropMessage = (String) options.get("Message-OverflowItemsDropped");
            p.sendMessage(overflowItemsDropMessage.replace("%number%", String.valueOf(overflowItems.size())));
        } else {
            String overflowItemsLostMessage = (String) options.get("Message-OverflowItemsLost");
            p.sendMessage(overflowItemsLostMessage.replace("%number%", String.valueOf(overflowItems.size())));
        }
    }

    public void toResource(Resource resource) {
        resource.set("Kit.Permission", permission != null ? permission : "kp.kit." + name);
        resource.set("Kit.Cooldown", cooldown != null ? cooldown.formatted(true) : 0);
        resource.set("Kit.Level", level);
        resource.set("Kit.Health", maxHealth);
        resource.save();

        AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Helmet", kitHelmet);
        AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Chestplate", kitChestplate);
        AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Leggings", kitLeggings);
        AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Boots", kitBoots);

        for (Integer slot : inventory.keySet()) {
            AttributeWriter.itemStackToResource(resource, "Inventory.Items." + slot, inventory.get(slot));
        }

        AttributeWriter.itemStackToResource(resource, "Inventory.Items.Offhand", offhand);
        AttributeWriter.itemStackToResource(resource, "Inventory.Items.Fill", fill);

        for (PotionEffect effect : effects) {
            AttributeWriter.potionEffectToResource(resource, "Effects", effect);
        }

        resource.save();
    }

    public String getName() { return name; }

    public String getPermission() { return permission; }

    public Cooldown getCooldown() { return cooldown; }

    public int getLevel() { return level; }

    public int getMaxHealth() { return maxHealth; }

    public Map<Integer, ItemStack> getInventory() { return inventory; }

    public List<PotionEffect> getEffects() { return effects; }

    public ItemStack getHelmet() { return kitHelmet; }

    public ItemStack getChestplate() { return kitChestplate; }

    public ItemStack getLeggings() { return kitLeggings; }

    public ItemStack getBoots() { return kitBoots; }

    public ItemStack getFill() { return fill; }

}

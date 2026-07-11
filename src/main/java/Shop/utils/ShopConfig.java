package Shop.utils;

import Shop.Main;
import org.powernukkitx.utils.Config;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class ShopConfig {
    private final Main plugin;
    private final Config config;
    private final File file;

    private final Map<String, Double> buyPrices = new ConcurrentHashMap<>();
    private final Map<String, Double> sellPrices = new ConcurrentHashMap<>();
    private final Map<String, String> itemIds = new ConcurrentHashMap<>();
    private final Map<String, String> displayNames = new ConcurrentHashMap<>();
    private final Map<String, String> itemCategories = new ConcurrentHashMap<>();
    private final Set<String> buyableItems = ConcurrentHashMap.newKeySet();
    private final Set<String> sellableItems = ConcurrentHashMap.newKeySet();
    private final Map<String, AuctionItem> auctionItems = new ConcurrentHashMap<>();

    private final AtomicBoolean auctionDirty = new AtomicBoolean(false);

    public static class AuctionItem {
        public String seller;
        public String itemName;
        public String itemId;
        public int amount;
        public double startingPrice;
        public double currentBid;
        public String highestBidder;
        public long endTime;
        public boolean active;

        public AuctionItem(String seller, String itemName, String itemId, int amount, double startingPrice, long duration) {
            this.seller = seller;
            this.itemName = itemName;
            this.itemId = itemId;
            this.amount = amount;
            this.startingPrice = startingPrice;
            this.currentBid = startingPrice;
            this.highestBidder = null;
            this.endTime = System.currentTimeMillis() + duration;
            this.active = true;
        }
    }

    public ShopConfig(Main plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "config.yml");
        this.config = new Config(this.file, 2);
        loadPrices();
        loadAuctionData();
    }

    public void createDefault() {
        addDefault("shop.prefix", "§6Shop §f» ");
        addDefault("shop.message.usageMessage", "§4Please use /shop <buy|sell>!");
        addDefault("shop.message.hasNotPermission", "§4You can't use this command!");
        addDefault("shop.message.isNotaPlayer", "§4You are not a player!");
        addDefault("shop.message.description", "Shop system - Buy and sell items!");
        addDefault("shop.message.notEnoughMoney", "§4You don't have enough money!");
        addDefault("shop.message.inventoryFull", "§4Your inventory is full!");
        addDefault("shop.message.soldItems", "§aYou sold items for $%s!");
        addDefault("shop.message.boughtItems", "§aYou bought items for $%s!");
        addDefault("shop.message.cancelled", "§cShop transaction cancelled!");
        addDefault("shop.message.auctionDescription", "Auction House - Buy and sell items at auction!");
        addDefault("shop.message.auctionUsage", "§4Please use /auction <list|sell|collect>!");
        addDefault("shop.message.auctionNotExist", "§cThat auction doesn't exist!");
        addDefault("shop.message.auctionExpired", "§cYour auction for %s has expired! Use /auction collect to get it back.");
        addDefault("shop.message.auctionNoItems", "§cNo items currently listed!");

        // BLOCKS
        addPrice("buy", "stone", "minecraft:stone", "Stone", "blocks", 2.0);
        addPrice("buy", "cobblestone", "minecraft:cobblestone", "Cobblestone", "blocks", 1.0);
        addPrice("buy", "dirt", "minecraft:dirt", "Dirt", "blocks", 1.0);
        addPrice("buy", "grass_block", "minecraft:grass_block", "Grass Block", "blocks", 2.0);
        addPrice("buy", "sand", "minecraft:sand", "Sand", "blocks", 2.0);
        addPrice("buy", "gravel", "minecraft:gravel", "Gravel", "blocks", 2.0);
        addPrice("buy", "netherrack", "minecraft:netherrack", "Netherrack", "blocks", 3.0);
        addPrice("buy", "end_stone", "minecraft:end_stone", "End Stone", "blocks", 5.0);
        addPrice("buy", "obsidian", "minecraft:obsidian", "Obsidian", "blocks", 20.0);
        addPrice("buy", "brick", "minecraft:brick", "Brick", "blocks", 5.0);
        addPrice("buy", "clay", "minecraft:clay", "Clay", "blocks", 4.0);
        addPrice("buy", "snow_block", "minecraft:snow_block", "Snow Block", "blocks", 3.0);
        addPrice("buy", "ice", "minecraft:ice", "Ice", "blocks", 5.0);
        addPrice("buy", "packed_ice", "minecraft:packed_ice", "Packed Ice", "blocks", 10.0);

        // ORES
        addPrice("buy", "coal_ore", "minecraft:coal_ore", "Coal Ore", "ores", 15.0);
        addPrice("buy", "iron_ore", "minecraft:iron_ore", "Iron Ore", "ores", 20.0);
        addPrice("buy", "gold_ore", "minecraft:gold_ore", "Gold Ore", "ores", 30.0);
        addPrice("buy", "lapis_ore", "minecraft:lapis_ore", "Lapis Lazuli Ore", "ores", 25.0);
        addPrice("buy", "redstone_ore", "minecraft:redstone_ore", "Redstone Ore", "ores", 20.0);
        addPrice("buy", "emerald_ore", "minecraft:emerald_ore", "Emerald Ore", "ores", 80.0);
        addPrice("buy", "diamond_ore", "minecraft:diamond_ore", "Diamond Ore", "ores", 120.0);
        addPrice("buy", "nether_quartz_ore", "minecraft:nether_quartz_ore", "Nether Quartz Ore", "ores", 25.0);
        addPrice("buy", "ancient_debris", "minecraft:ancient_debris", "Ancient Debris", "ores", 200.0);

        // INGOTS AND GEMS
        addPrice("buy", "coal", "minecraft:coal", "Coal", "ingots", 10.0);
        addPrice("buy", "iron_ingot", "minecraft:iron_ingot", "Iron Ingot", "ingots", 25.0);
        addPrice("buy", "gold_ingot", "minecraft:gold_ingot", "Gold Ingot", "ingots", 35.0);
        addPrice("buy", "lapis_lazuli", "minecraft:lapis_lazuli", "Lapis Lazuli", "ingots", 20.0);
        addPrice("buy", "redstone", "minecraft:redstone", "Redstone", "ingots", 15.0);
        addPrice("buy", "emerald", "minecraft:emerald", "Emerald", "ingots", 100.0);
        addPrice("buy", "diamond", "minecraft:diamond", "Diamond", "ingots", 150.0);
        addPrice("buy", "netherite_ingot", "minecraft:netherite_ingot", "Netherite Ingot", "ingots", 500.0);
        addPrice("buy", "quartz", "minecraft:quartz", "Quartz", "ingots", 20.0);

        // WOOD
        addPrice("buy", "oak_log", "minecraft:oak_log", "Oak Log", "wood", 5.0);
        addPrice("buy", "spruce_log", "minecraft:spruce_log", "Spruce Log", "wood", 5.0);
        addPrice("buy", "birch_log", "minecraft:birch_log", "Birch Log", "wood", 5.0);
        addPrice("buy", "jungle_log", "minecraft:jungle_log", "Jungle Log", "wood", 5.0);
        addPrice("buy", "acacia_log", "minecraft:acacia_log", "Acacia Log", "wood", 5.0);
        addPrice("buy", "dark_oak_log", "minecraft:dark_oak_log", "Dark Oak Log", "wood", 5.0);
        addPrice("buy", "oak_planks", "minecraft:oak_planks", "Oak Planks", "wood", 2.0);
        addPrice("buy", "spruce_planks", "minecraft:spruce_planks", "Spruce Planks", "wood", 2.0);
        addPrice("buy", "birch_planks", "minecraft:birch_planks", "Birch Planks", "wood", 2.0);
        addPrice("buy", "jungle_planks", "minecraft:jungle_planks", "Jungle Planks", "wood", 2.0);
        addPrice("buy", "acacia_planks", "minecraft:acacia_planks", "Acacia Planks", "wood", 2.0);
        addPrice("buy", "dark_oak_planks", "minecraft:dark_oak_planks", "Dark Oak Planks", "wood", 2.0);

        // REDSTONE MATERIALS
        addPrice("buy", "redstone_torch", "minecraft:redstone_torch", "Redstone Torch", "redstone", 10.0);
        addPrice("buy", "redstone_block", "minecraft:redstone_block", "Redstone Block", "redstone", 50.0);
        addPrice("buy", "repeater", "minecraft:repeater", "Redstone Repeater", "redstone", 30.0);
        addPrice("buy", "comparator", "minecraft:comparator", "Redstone Comparator", "redstone", 35.0);
        addPrice("buy", "piston", "minecraft:piston", "Piston", "redstone", 40.0);
        addPrice("buy", "sticky_piston", "minecraft:sticky_piston", "Sticky Piston", "redstone", 45.0);
        addPrice("buy", "slime_block", "minecraft:slime_block", "Slime Block", "redstone", 60.0);
        addPrice("buy", "observer", "minecraft:observer", "Observer", "redstone", 50.0);
        addPrice("buy", "dispenser", "minecraft:dispenser", "Dispenser", "redstone", 40.0);
        addPrice("buy", "dropper", "minecraft:dropper", "Dropper", "redstone", 35.0);
        addPrice("buy", "hopper", "minecraft:hopper", "Hopper", "redstone", 45.0);

        // CONTAINERS
        addPrice("buy", "chest", "minecraft:chest", "Chest", "containers", 20.0);
        addPrice("buy", "trapped_chest", "minecraft:trapped_chest", "Trapped Chest", "containers", 25.0);
        addPrice("buy", "ender_chest", "minecraft:ender_chest", "Ender Chest", "containers", 100.0);
        addPrice("buy", "barrel", "minecraft:barrel", "Barrel", "containers", 20.0);
        addPrice("buy", "shulker_box", "minecraft:shulker_box", "Shulker Box", "containers", 150.0);

        // FOOD
        addPrice("buy", "apple", "minecraft:apple", "Apple", "food", 15.0);
        addPrice("buy", "golden_apple", "minecraft:golden_apple", "Golden Apple", "food", 100.0);
        addPrice("buy", "enchanted_golden_apple", "minecraft:enchanted_golden_apple", "Enchanted Golden Apple", "food", 500.0);
        addPrice("buy", "wheat", "minecraft:wheat", "Wheat", "food", 10.0);
        addPrice("buy", "bread", "minecraft:bread", "Bread", "food", 20.0);
        addPrice("buy", "carrot", "minecraft:carrot", "Carrot", "food", 8.0);
        addPrice("buy", "potato", "minecraft:potato", "Potato", "food", 7.0);
        addPrice("buy", "baked_potato", "minecraft:baked_potato", "Baked Potato", "food", 15.0);
        addPrice("buy", "beetroot", "minecraft:beetroot", "Beetroot", "food", 10.0);
        addPrice("buy", "beetroot_soup", "minecraft:beetroot_soup", "Beetroot Soup", "food", 25.0);
        addPrice("buy", "mushroom_stew", "minecraft:mushroom_stew", "Mushroom Stew", "food", 30.0);
        addPrice("buy", "pumpkin_pie", "minecraft:pumpkin_pie", "Pumpkin Pie", "food", 35.0);
        addPrice("buy", "cake", "minecraft:cake", "Cake", "food", 50.0);
        addPrice("buy", "cookie", "minecraft:cookie", "Cookie", "food", 5.0);

        // MEAT
        addPrice("buy", "beef", "minecraft:beef", "Raw Beef", "meat", 15.0);
        addPrice("buy", "cooked_beef", "minecraft:cooked_beef", "Cooked Beef", "meat", 30.0);
        addPrice("buy", "porkchop", "minecraft:porkchop", "Raw Porkchop", "meat", 14.0);
        addPrice("buy", "cooked_porkchop", "minecraft:cooked_porkchop", "Cooked Porkchop", "meat", 28.0);
        addPrice("buy", "chicken", "minecraft:chicken", "Raw Chicken", "meat", 12.0);
        addPrice("buy", "cooked_chicken", "minecraft:cooked_chicken", "Cooked Chicken", "meat", 25.0);
        addPrice("buy", "mutton", "minecraft:mutton", "Raw Mutton", "meat", 13.0);
        addPrice("buy", "cooked_mutton", "minecraft:cooked_mutton", "Cooked Mutton", "meat", 26.0);
        addPrice("buy", "rabbit", "minecraft:rabbit", "Raw Rabbit", "meat", 12.0);
        addPrice("buy", "cooked_rabbit", "minecraft:cooked_rabbit", "Cooked Rabbit", "meat", 24.0);
        addPrice("buy", "fish", "minecraft:fish", "Raw Fish", "meat", 10.0);
        addPrice("buy", "cooked_fish", "minecraft:cooked_fish", "Cooked Fish", "meat", 20.0);
        addPrice("buy", "salmon", "minecraft:salmon", "Raw Salmon", "meat", 12.0);
        addPrice("buy", "cooked_salmon", "minecraft:cooked_salmon", "Cooked Salmon", "meat", 24.0);
        addPrice("buy", "tropical_fish", "minecraft:tropical_fish", "Tropical Fish", "meat", 15.0);
        addPrice("buy", "pufferfish", "minecraft:pufferfish", "Pufferfish", "meat", 20.0);

        // TOOLS
        addPrice("buy", "wooden_pickaxe", "minecraft:wooden_pickaxe", "Wooden Pickaxe", "tools", 10.0);
        addPrice("buy", "stone_pickaxe", "minecraft:stone_pickaxe", "Stone Pickaxe", "tools", 20.0);
        addPrice("buy", "iron_pickaxe", "minecraft:iron_pickaxe", "Iron Pickaxe", "tools", 50.0);
        addPrice("buy", "golden_pickaxe", "minecraft:golden_pickaxe", "Golden Pickaxe", "tools", 70.0);
        addPrice("buy", "diamond_pickaxe", "minecraft:diamond_pickaxe", "Diamond Pickaxe", "tools", 300.0);
        addPrice("buy", "netherite_pickaxe", "minecraft:netherite_pickaxe", "Netherite Pickaxe", "tools", 800.0);
        addPrice("buy", "wooden_axe", "minecraft:wooden_axe", "Wooden Axe", "tools", 10.0);
        addPrice("buy", "stone_axe", "minecraft:stone_axe", "Stone Axe", "tools", 20.0);
        addPrice("buy", "iron_axe", "minecraft:iron_axe", "Iron Axe", "tools", 50.0);
        addPrice("buy", "golden_axe", "minecraft:golden_axe", "Golden Axe", "tools", 70.0);
        addPrice("buy", "diamond_axe", "minecraft:diamond_axe", "Diamond Axe", "tools", 300.0);
        addPrice("buy", "netherite_axe", "minecraft:netherite_axe", "Netherite Axe", "tools", 800.0);
        addPrice("buy", "wooden_shovel", "minecraft:wooden_shovel", "Wooden Shovel", "tools", 8.0);
        addPrice("buy", "stone_shovel", "minecraft:stone_shovel", "Stone Shovel", "tools", 15.0);
        addPrice("buy", "iron_shovel", "minecraft:iron_shovel", "Iron Shovel", "tools", 40.0);
        addPrice("buy", "golden_shovel", "minecraft:golden_shovel", "Golden Shovel", "tools", 60.0);
        addPrice("buy", "diamond_shovel", "minecraft:diamond_shovel", "Diamond Shovel", "tools", 250.0);
        addPrice("buy", "netherite_shovel", "minecraft:netherite_shovel", "Netherite Shovel", "tools", 700.0);
        addPrice("buy", "wooden_hoe", "minecraft:wooden_hoe", "Wooden Hoe", "tools", 8.0);
        addPrice("buy", "stone_hoe", "minecraft:stone_hoe", "Stone Hoe", "tools", 15.0);
        addPrice("buy", "iron_hoe", "minecraft:iron_hoe", "Iron Hoe", "tools", 40.0);
        addPrice("buy", "golden_hoe", "minecraft:golden_hoe", "Golden Hoe", "tools", 60.0);
        addPrice("buy", "diamond_hoe", "minecraft:diamond_hoe", "Diamond Hoe", "tools", 250.0);
        addPrice("buy", "netherite_hoe", "minecraft:netherite_hoe", "Netherite Hoe", "tools", 700.0);

        // PVP ESSENTIALS
        addPrice("buy", "wooden_sword", "minecraft:wooden_sword", "Wooden Sword", "pvp", 15.0);
        addPrice("buy", "stone_sword", "minecraft:stone_sword", "Stone Sword", "pvp", 30.0);
        addPrice("buy", "iron_sword", "minecraft:iron_sword", "Iron Sword", "pvp", 75.0);
        addPrice("buy", "golden_sword", "minecraft:golden_sword", "Golden Sword", "pvp", 100.0);
        addPrice("buy", "diamond_sword", "minecraft:diamond_sword", "Diamond Sword", "pvp", 400.0);
        addPrice("buy", "netherite_sword", "minecraft:netherite_sword", "Netherite Sword", "pvp", 1000.0);
        addPrice("buy", "bow", "minecraft:bow", "Bow", "pvp", 200.0);
        addPrice("buy", "arrow", "minecraft:arrow", "Arrow", "pvp", 5.0);
        addPrice("buy", "shield", "minecraft:shield", "Shield", "pvp", 150.0);
        addPrice("buy", "trident", "minecraft:trident", "Trident", "pvp", 500.0);
        addPrice("buy", "crossbow", "minecraft:crossbow", "Crossbow", "pvp", 250.0);
        addPrice("buy", "totem_of_undying", "minecraft:totem_of_undying", "Totem of Undying", "pvp", 1000.0);

        // ARMOR
        addPrice("buy", "leather_helmet", "minecraft:leather_helmet", "Leather Helmet", "armor", 30.0);
        addPrice("buy", "leather_chestplate", "minecraft:leather_chestplate", "Leather Chestplate", "armor", 50.0);
        addPrice("buy", "leather_leggings", "minecraft:leather_leggings", "Leather Leggings", "armor", 40.0);
        addPrice("buy", "leather_boots", "minecraft:leather_boots", "Leather Boots", "armor", 25.0);
        addPrice("buy", "chainmail_helmet", "minecraft:chainmail_helmet", "Chainmail Helmet", "armor", 50.0);
        addPrice("buy", "chainmail_chestplate", "minecraft:chainmail_chestplate", "Chainmail Chestplate", "armor", 80.0);
        addPrice("buy", "chainmail_leggings", "minecraft:chainmail_leggings", "Chainmail Leggings", "armor", 65.0);
        addPrice("buy", "chainmail_boots", "minecraft:chainmail_boots", "Chainmail Boots", "armor", 40.0);
        addPrice("buy", "iron_helmet", "minecraft:iron_helmet", "Iron Helmet", "armor", 60.0);
        addPrice("buy", "iron_chestplate", "minecraft:iron_chestplate", "Iron Chestplate", "armor", 100.0);
        addPrice("buy", "iron_leggings", "minecraft:iron_leggings", "Iron Leggings", "armor", 80.0);
        addPrice("buy", "iron_boots", "minecraft:iron_boots", "Iron Boots", "armor", 50.0);
        addPrice("buy", "golden_helmet", "minecraft:golden_helmet", "Golden Helmet", "armor", 80.0);
        addPrice("buy", "golden_chestplate", "minecraft:golden_chestplate", "Golden Chestplate", "armor", 130.0);
        addPrice("buy", "golden_leggings", "minecraft:golden_leggings", "Golden Leggings", "armor", 100.0);
        addPrice("buy", "golden_boots", "minecraft:golden_boots", "Golden Boots", "armor", 70.0);
        addPrice("buy", "diamond_helmet", "minecraft:diamond_helmet", "Diamond Helmet", "armor", 350.0);
        addPrice("buy", "diamond_chestplate", "minecraft:diamond_chestplate", "Diamond Chestplate", "armor", 600.0);
        addPrice("buy", "diamond_leggings", "minecraft:diamond_leggings", "Diamond Leggings", "armor", 450.0);
        addPrice("buy", "diamond_boots", "minecraft:diamond_boots", "Diamond Boots", "armor", 300.0);
        addPrice("buy", "netherite_helmet", "minecraft:netherite_helmet", "Netherite Helmet", "armor", 800.0);
        addPrice("buy", "netherite_chestplate", "minecraft:netherite_chestplate", "Netherite Chestplate", "armor", 1200.0);
        addPrice("buy", "netherite_leggings", "minecraft:netherite_leggings", "Netherite Leggings", "armor", 1000.0);
        addPrice("buy", "netherite_boots", "minecraft:netherite_boots", "Netherite Boots", "armor", 700.0);

        // SELL PRICES
        addPrice("sell", "stone", "minecraft:stone", "Stone", "blocks", 1.0);
        addPrice("sell", "cobblestone", "minecraft:cobblestone", "Cobblestone", "blocks", 0.5);
        addPrice("sell", "dirt", "minecraft:dirt", "Dirt", "blocks", 0.5);
        addPrice("sell", "sand", "minecraft:sand", "Sand", "blocks", 1.0);
        addPrice("sell", "coal", "minecraft:coal", "Coal", "ingots", 6.0);
        addPrice("sell", "iron_ingot", "minecraft:iron_ingot", "Iron Ingot", "ingots", 15.0);
        addPrice("sell", "gold_ingot", "minecraft:gold_ingot", "Gold Ingot", "ingots", 22.0);
        addPrice("sell", "lapis_lazuli", "minecraft:lapis_lazuli", "Lapis Lazuli", "ingots", 12.0);
        addPrice("sell", "redstone", "minecraft:redstone", "Redstone", "ingots", 8.0);
        addPrice("sell", "emerald", "minecraft:emerald", "Emerald", "ingots", 65.0);
        addPrice("sell", "diamond", "minecraft:diamond", "Diamond", "ingots", 100.0);
        addPrice("sell", "netherite_ingot", "minecraft:netherite_ingot", "Netherite Ingot", "ingots", 350.0);
        addPrice("sell", "oak_log", "minecraft:oak_log", "Oak Log", "wood", 3.0);
        addPrice("sell", "apple", "minecraft:apple", "Apple", "food", 10.0);
        addPrice("sell", "wheat", "minecraft:wheat", "Wheat", "food", 6.0);
        addPrice("sell", "bread", "minecraft:bread", "Bread", "food", 12.0);
        addPrice("sell", "carrot", "minecraft:carrot", "Carrot", "food", 5.0);
        addPrice("sell", "potato", "minecraft:potato", "Potato", "food", 4.0);
        addPrice("sell", "cooked_beef", "minecraft:cooked_beef", "Cooked Beef", "meat", 18.0);
        addPrice("sell", "cooked_porkchop", "minecraft:cooked_porkchop", "Cooked Porkchop", "meat", 16.0);
        addPrice("sell", "cooked_chicken", "minecraft:cooked_chicken", "Cooked Chicken", "meat", 14.0);
        addPrice("sell", "cake", "minecraft:cake", "Cake", "food", 30.0);
        addPrice("sell", "pumpkin_pie", "minecraft:pumpkin_pie", "Pumpkin Pie", "food", 20.0);

        this.config.save(this.file);
    }

    private void addPrice(String type, String key, String itemId, String displayName, String category, double price) {
        String path = "shop.prices." + type + "." + key;
        double effectivePrice = price;
        if (!this.config.exists(path)) {
            this.config.set(path, price);
        } else {
            Object existing = this.config.get(path);
            if (existing instanceof Number) {
                effectivePrice = ((Number) existing).doubleValue();
            }
        }

        if (type.equals("buy")) {
            buyPrices.put(key, effectivePrice);
            buyableItems.add(key);
            itemCategories.put(key, category);
        } else {
            sellPrices.put(key, effectivePrice);
            sellableItems.add(key);
        }

        itemIds.put(key, itemId);
        displayNames.put(key, displayName);
    }

    private void loadPrices() {
        buyPrices.clear();
        sellPrices.clear();
        buyableItems.clear();
        sellableItems.clear();
        itemCategories.clear();
        itemIds.clear();
        displayNames.clear();

        String buyPath = "shop.prices.buy.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(buyPath)) {
                String itemName = key.substring(buyPath.length());
                if (!itemName.isEmpty() && !itemName.contains(".")) {
                    try {
                        double price = this.config.getDouble(key);
                        buyPrices.put(itemName, price);
                        buyableItems.add(itemName);
                        itemCategories.put(itemName, "other");
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        String sellPath = "shop.prices.sell.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(sellPath)) {
                String itemName = key.substring(sellPath.length());
                if (!itemName.isEmpty() && !itemName.contains(".")) {
                    try {
                        double price = this.config.getDouble(key);
                        sellPrices.put(itemName, price);
                        sellableItems.add(itemName);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    private void loadAuctionData() {
        String auctionPath = "auction.items.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(auctionPath)) {
                String itemKey = key.substring(auctionPath.length());
                if (!itemKey.isEmpty() && !itemKey.contains(".")) {
                    try {
                        String path = auctionPath + itemKey;
                        String seller = this.config.getString(path + ".seller");
                        String itemName = this.config.getString(path + ".itemName");
                        String itemId = this.config.getString(path + ".itemId");
                        int amount = this.config.getInt(path + ".amount");
                        double startingPrice = this.config.getDouble(path + ".startingPrice");
                        long endTime = this.config.getLong(path + ".endTime");
                        boolean active = this.config.getBoolean(path + ".active");

                        if (seller != null && itemName != null && itemId != null && amount > 0) {
                            AuctionItem item = new AuctionItem(seller, itemName, itemId, amount, startingPrice, 0);
                            item.endTime = endTime;
                            item.active = active;
                            auctionItems.put(itemKey, item);
                        }
                    } catch (Exception e) {
                        Main.getPlugin().getLogger().warning("Skipped corrupt auction entry '" + itemKey + "': " + e.getMessage());
                    }
                }
            }
        }
    }

    public void saveAuctionData() {
        String auctionPath = "auction.items.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(auctionPath)) {
                this.config.remove(key);
            }
        }

        for (Map.Entry<String, AuctionItem> entry : auctionItems.entrySet()) {
            String key = entry.getKey();
            AuctionItem item = entry.getValue();
            String path = auctionPath + key;
            this.config.set(path + ".seller", item.seller);
            this.config.set(path + ".itemName", item.itemName);
            this.config.set(path + ".itemId", item.itemId);
            this.config.set(path + ".amount", item.amount);
            this.config.set(path + ".startingPrice", item.startingPrice);
            this.config.set(path + ".endTime", item.endTime);
            this.config.set(path + ".active", item.active);
        }
        this.config.save(this.file);
        auctionDirty.set(false);
    }

    public void markAuctionDirty() {
        auctionDirty.set(true);
    }

    public void saveAuctionDataIfDirty() {
        if (auctionDirty.get()) {
            saveAuctionData();
        }
    }

    public String prefix() {
        return this.config.getString("shop.prefix");
    }

    public String usageMessage() {
        return this.config.getString("shop.message.usageMessage");
    }

    public String hasNotPermission() {
        return this.config.getString("shop.message.hasNotPermission");
    }

    public String isNotaPlayer() {
        return this.config.getString("shop.message.isNotaPlayer");
    }

    public String notEnoughMoney() {
        return this.config.getString("shop.message.notEnoughMoney");
    }

    public String inventoryFull() {
        return this.config.getString("shop.message.inventoryFull");
    }

    public String cancelled() {
        return this.config.getString("shop.message.cancelled");
    }

    public String shopDescription() {
        return this.config.getString("shop.message.description");
    }

    public String auctionDescription() {
        return this.config.getString("shop.message.auctionDescription");
    }

    public String auctionUsage() {
        return this.config.getString("shop.message.auctionUsage");
    }

    public String auctionNotExist() {
        return this.config.getString("shop.message.auctionNotExist");
    }

    public String auctionExpiredMessage() {
        return this.config.getString("shop.message.auctionExpired");
    }

    public double getBuyPrice(String itemName) {
        return buyPrices.getOrDefault(itemName, 0.0);
    }

    public double getSellPrice(String itemName) {
        return sellPrices.getOrDefault(itemName, 0.0);
    }

    public boolean isSellable(String itemName) {
        return sellPrices.containsKey(itemName);
    }

    public boolean isBuyable(String itemName) {
        return buyPrices.containsKey(itemName);
    }

    public String getItemId(String itemName) {
        return itemIds.getOrDefault(itemName, "minecraft:" + itemName);
    }

    public String getItemDisplayName(String itemName) {
        return displayNames.getOrDefault(itemName, ItemUtils.capitalize(itemName));
    }

    public String getItemCategory(String itemName) {
        return itemCategories.getOrDefault(itemName, "other");
    }

    public Map<String, AuctionItem> getAuctionItems() {
        return auctionItems;
    }

    public AuctionItem getAuctionItem(String id) {
        return auctionItems.get(id);
    }

    public void addAuctionItem(String id, AuctionItem item) {
        auctionItems.put(id, item);
        saveAuctionData();
    }

    public void removeAuctionItem(String id) {
        auctionItems.remove(id);
        saveAuctionData();
    }

    public List<String> getItemsInCategory(String category) {
        List<String> items = new ArrayList<>();
        for (String item : buyableItems) {
            if (getItemCategory(item).equalsIgnoreCase(category)) {
                items.add(item);
            }
        }
        items.sort(String.CASE_INSENSITIVE_ORDER);
        return items;
    }

    public Set<String> getBuyableItems() {
        return buyableItems;
    }

    public Set<String> getSellableItems() {
        return sellableItems;
    }

    public void addDefault(String path, Object object) {
        if (!this.config.exists(path)) {
            this.config.set(path, object);
        }
    }
}
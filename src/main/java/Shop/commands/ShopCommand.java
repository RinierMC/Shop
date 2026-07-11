package Shop.commands;

import Shop.Main;
import Shop.utils.ItemUtils;
import Shop.utils.ShopConfig;
import org.powernukkitx.Player;
import org.powernukkitx.command.Command;
import org.powernukkitx.command.CommandSender;
import org.powernukkitx.command.data.CommandParameter;
import org.powernukkitx.command.tree.ParamList;
import org.powernukkitx.command.utils.CommandLogger;
import org.powernukkitx.inventory.fake.FakeInventory;
import org.powernukkitx.inventory.fake.FakeInventoryType;
import org.powernukkitx.item.Item;
import org.cloudburstmc.protocol.bedrock.data.command.CommandParamType;

import java.util.*;

public class ShopCommand extends Command {
    private static final String PREFIX = Main.getPlugin().getShopConfig().prefix();
    private static final ShopConfig CONFIG = Main.getPlugin().getShopConfig();
    private static final int PAGE_SIZE = 18;
    private static final int DELAY_TICKS = 10;
    private static final int STACK_SIZE = 64;

    private static final String[] CATEGORIES = {"blocks", "ores", "ingots", "wood", "redstone", "containers", "food", "meat", "tools", "pvp", "armor"};
    private static final String[] CATEGORY_ICONS = {"stone", "diamond_ore", "iron_ingot", "oak_log", "redstone", "chest", "apple", "cooked_beef", "iron_pickaxe", "diamond_sword", "diamond_chestplate"};

    public ShopCommand(String name, String description, String usageMessage, String[] aliases) {
        super(name, description, usageMessage, aliases);
        this.setPermission("shop.cmd");
        this.setPermissionMessage(PREFIX + CONFIG.hasNotPermission());
        this.commandParameters.clear();

        registerParameters();
        this.enableParamTree();
    }

    private void registerParameters() {
        this.commandParameters.put("default", new CommandParameter[]{});
        this.commandParameters.put("buy", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"buy"})
        });
        this.commandParameters.put("sell", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"sell"})
        });
        this.commandParameters.put("help", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"help"})
        });
        this.commandParameters.put("category", new CommandParameter[]{
                CommandParameter.newType("category", CommandParamType.RAW_TEXT)
        });
    }

    @Override
    public int execute(CommandSender sender, String commandLabel, Map.Entry<String, ParamList> result, CommandLogger log) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + CONFIG.isNotaPlayer());
            return 0;
        }

        String action = null;
        try {
            Object actionObj = result.getValue().getResult(0);
            if (actionObj != null) {
                action = actionObj.toString().toLowerCase(Locale.ROOT);
            }
        } catch (Exception e) {

        }

        if (action == null || action.equals("help")) {
            sendHelp(player);
            return 1;
        }

        switch (action) {
            case "buy":
                showCategories(player);
                break;
            case "sell":
                openSellShop(player);
                break;
            default:
                if (isValidCategory(action)) {
                    openBuyShop(player, 0, action);
                } else {
                    player.sendMessage(PREFIX + "§cInvalid command! Use: buy, sell, or a category");
                    sendHelp(player);
                }
                break;
        }

        return 1;
    }

    private boolean isValidCategory(String category) {
        for (String valid : CATEGORIES) {
            if (valid.equalsIgnoreCase(category)) {
                return true;
            }
        }
        return false;
    }

    private void sendHelp(Player player) {
        player.sendMessage(PREFIX + "§6§l=== SHOP HELP ===");
        player.sendMessage(PREFIX + "§e/shop §7- Show this help");
        player.sendMessage(PREFIX + "§e/shop buy §7- Open category selection");
        player.sendMessage(PREFIX + "§e/shop <category> §7- Open specific category");
        player.sendMessage(PREFIX + "§e/shop sell §7- Open sell shop");
        player.sendMessage(PREFIX + "§eAvailable categories:");
        player.sendMessage(PREFIX + "§7- " + String.join(", ", CATEGORIES));
    }

    private void showCategories(Player player) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§lShop Categories");

        int slotIndex = 0;
        for (int i = 0; i < CATEGORIES.length; i++) {
            List<String> items = CONFIG.getItemsInCategory(CATEGORIES[i]);
            Item catItem = Item.get("minecraft:" + CATEGORY_ICONS[i]);
            catItem.setCustomName("§6§l" + ItemUtils.capitalize(CATEGORIES[i]));
            catItem.setLore(
                    "§7Items: §e" + items.size(),
                    "§7Click to browse!"
            );
            inv.setItem(slotIndex++, catItem);
        }

        Item close = Item.get("minecraft:barrier");
        close.setCustomName("§c§lCLOSE");
        close.setLore("§7Click to close the shop");
        inv.setItem(26, close);

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 26) {
                viewer.removeWindow(inventory);
                return;
            }

            String itemName = ItemUtils.getItemName(srcItem);
            if (itemName == null) return;

            String category = null;
            for (int i = 0; i < CATEGORY_ICONS.length; i++) {
                if (CATEGORY_ICONS[i].equals(itemName)) {
                    category = CATEGORIES[i];
                    break;
                }
            }

            if (category != null) {
                viewer.removeWindow(inventory);
                String finalCategory = category;
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openBuyShop(viewer, 0, finalCategory), DELAY_TICKS);
            }
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void openBuyShop(Player player, int page, String category) {
        List<String> allItems = CONFIG.getItemsInCategory(category);

        if (allItems.isEmpty()) {
            player.sendMessage(PREFIX + "§cNo items found in this category!");
            return;
        }

        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§l" + ItemUtils.capitalize(category) + " - Page " + (page + 1));

        int totalPages = (int) Math.ceil(allItems.size() / (double) PAGE_SIZE);
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, allItems.size());
        List<String> pageItems = allItems.subList(start, end);

        int slotIndex = 0;
        for (String itemName : pageItems) {
            if (CONFIG.isBuyable(itemName)) {
                Item item = Item.get(CONFIG.getItemId(itemName));
                double price = CONFIG.getBuyPrice(itemName);
                String displayName = CONFIG.getItemDisplayName(itemName);
                item.setCustomName("§6§l" + displayName);
                item.setLore(
                        "§ePrice: $" + (int) price + " each",
                        "§7Click to purchase!"
                );
                inv.setItem(slotIndex++, item);
            }
        }

        addShopNavigation(inv, page, totalPages);

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot >= 18 && clickSlot <= 26) {
                handleNavigation(inv, clickSlot, page, totalPages, category, viewer);
                return;
            }

            String itemName = ItemUtils.getItemName(srcItem);
            if (itemName == null) return;

            double price = CONFIG.getBuyPrice(itemName);
            if (price <= 0) return;

            Item purchaseItem = Item.get(CONFIG.getItemId(itemName));

            viewer.removeWindow(inventory);
            viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> showBuyConfirmation(viewer, itemName, purchaseItem, price, category, page), DELAY_TICKS);
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void showBuyConfirmation(Player player, String itemName, Item item, double price, String category, int page) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§lSelect Quantity");

        int maxStack = item.getMaxStackSize();
        boolean isStackable = maxStack > 1;

        Item displayItem = item.clone();
        displayItem.setCustomName("§6§l" + CONFIG.getItemDisplayName(itemName));
        displayItem.setLore(
                "§7Price per item: §e$" + (int) price,
                "§7Your balance: §e" + Main.getPlugin().getCoinManager().formatBalance(player),
                "",
                "§eSelect quantity below:"
        );
        inv.setItem(22, displayItem);

        if (isStackable) {
            addQuantityButton(inv, 20, "§a§l1 PIECE", 1, price);
            addQuantityButton(inv, 21, "§6§l1 STACK", STACK_SIZE, price);
            addQuantityButton(inv, 22, "§6§l2 STACKS", STACK_SIZE * 2, price);
            addQuantityButton(inv, 23, "§6§l3 STACKS", STACK_SIZE * 3, price);
            addQuantityButton(inv, 24, "§6§l4 STACKS", STACK_SIZE * 4, price);
        } else {
            addQuantityButton(inv, 22, "§a§l1 PIECE", 1, price);
        }

        Item cancel = Item.get("minecraft:red_wool");
        cancel.setCustomName("§c§lCANCEL");
        cancel.setLore("§7Cancel purchase");
        inv.setItem(26, cancel);

        Item back = Item.get("minecraft:arrow");
        back.setCustomName("§6§lBACK");
        back.setLore("§7Go back to shop");
        inv.setItem(18, back);

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 18) { // Back
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openBuyShop(viewer, page, category), DELAY_TICKS);
                return;
            }

            if (clickSlot == 26) { // Cancel
                viewer.sendMessage(PREFIX + CONFIG.cancelled());
                viewer.removeWindow(inventory);
                return;
            }

            int quantity = 0;
            if (isStackable) {
                switch (clickSlot) {
                    case 20: quantity = 1; break;
                    case 21: quantity = STACK_SIZE; break;
                    case 22: quantity = STACK_SIZE * 2; break;
                    case 23: quantity = STACK_SIZE * 3; break;
                    case 24: quantity = STACK_SIZE * 4; break;
                    default: return;
                }
            } else if (clickSlot == 22) {
                quantity = 1;
            } else {
                return;
            }

            double totalCost = price * quantity;

            if (!Main.getPlugin().getCoinManager().hasEnough(viewer, totalCost)) {
                viewer.sendMessage(PREFIX + CONFIG.notEnoughMoney() + " You need: " + Main.getPlugin().getCoinManager().formatBalance(totalCost) + ", You have: " + Main.getPlugin().getCoinManager().formatBalance(viewer));
                return;
            }

            Item purchaseItem = item.clone();
            purchaseItem.setCount(quantity);
            if (!viewer.getInventory().canAddItem(purchaseItem)) {
                viewer.sendMessage(PREFIX + CONFIG.inventoryFull());
                return;
            }

            Main.getPlugin().getCoinManager().removeBalance(viewer, totalCost);
            viewer.getInventory().addItem(purchaseItem);
            viewer.sendMessage(PREFIX + "§aYou bought §e" + quantity + "x " + CONFIG.getItemDisplayName(itemName) + " §afor §e$" + (int) totalCost + "§a!");

            viewer.removeWindow(inventory);
            viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openBuyShop(viewer, page, category), DELAY_TICKS);
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void addQuantityButton(FakeInventory inv, int slot, String label, int quantity, double unitPrice) {
        Item button = Item.get("minecraft:stone_button");
        button.setCustomName(label);
        button.setLore(
                "§7Cost: §e$" + (int) (unitPrice * quantity),
                "§7Click to buy " + quantity
        );
        inv.setItem(slot, button);
    }

    private void openSellShop(Player player) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.DOUBLE_CHEST);
        inv.setTitle("§6§lSELL SHOP - Click items to sell");
        inv.setContents(player.getInventory().getContents());

        Item info = Item.get("minecraft:book");
        info.setCustomName("§e§lSELL INFO");
        info.setLore(
                "§7Click any item in your inventory",
                "§7to sell it for coins!",
                "§7Only sellable items can be sold"
        );
        inv.setItem(45, info);

        Item categories = Item.get("minecraft:chest");
        categories.setCustomName("§6§lCATEGORIES");
        categories.setLore("§7Click to view categories");
        inv.setItem(49, categories);

        Item close = Item.get("minecraft:barrier");
        close.setCustomName("§c§lCLOSE SHOP");
        inv.setItem(53, close);

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 49) {
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> showCategories(viewer), DELAY_TICKS);
                return;
            }

            if (clickSlot == 53) {
                viewer.removeWindow(inventory);
                return;
            }

            if (clickSlot == 45) {
                return;
            }

            if (ItemUtils.isEmpty(srcItem)) return;

            String itemName = ItemUtils.getItemName(srcItem);
            if (itemName == null) return;

            if (!CONFIG.isSellable(itemName)) {
                viewer.sendMessage(PREFIX + "§cThis item cannot be sold!");
                return;
            }

            double price = CONFIG.getSellPrice(itemName);
            if (price <= 0) return;

            viewer.removeWindow(inventory);
            viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> showSellConfirmation(viewer, srcItem, price), DELAY_TICKS);
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void showSellConfirmation(Player player, Item item, double price) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§lConfirm Sale");

        Item displayItem = item.clone();
        String itemName = ItemUtils.getItemName(item);
        displayItem.setCustomName("§6§l" + CONFIG.getItemDisplayName(itemName));
        displayItem.setLore(
                "§7Price per item: §e$" + (int) price,
                "§7Amount: §e" + item.getCount(),
                "§7Total: §e$" + (int) (price * item.getCount()),
                "§7Your balance: §e" + Main.getPlugin().getCoinManager().formatBalance(player),
                "",
                "§aClick CONFIRM to sell",
                "§cClick CANCEL to cancel"
        );
        inv.setItem(22, displayItem);

        Item confirm = Item.get("minecraft:lime_wool");
        confirm.setCustomName("§a§lCONFIRM");
        confirm.setLore("§7Click to confirm sale");
        inv.setItem(20, confirm);

        Item cancel = Item.get("minecraft:red_wool");
        cancel.setCustomName("§c§lCANCEL");
        cancel.setLore("§7Click to cancel");
        inv.setItem(24, cancel);

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 20) { // Confirm
                int amount = item.getCount();
                double totalPrice = price * amount;
                Main.getPlugin().getCoinManager().addBalance(viewer, totalPrice);
                viewer.getInventory().removeItem(item);
                viewer.sendMessage(PREFIX + "§aYou sold §e" + amount + "x " + CONFIG.getItemDisplayName(itemName) + " §afor §e$" + (int) totalPrice + "§a!");
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openSellShop(viewer), DELAY_TICKS);
            } else if (clickSlot == 24) { // Cancel
                viewer.sendMessage(PREFIX + CONFIG.cancelled());
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openSellShop(viewer), DELAY_TICKS);
            }
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void handleNavigation(FakeInventory inv, int clickSlot, int currentPage, int totalPages, String category, Player player) {
        switch (clickSlot) {
            case 18:
                if (currentPage > 0) {
                    player.removeWindow(inv);
                    player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openBuyShop(player, currentPage - 1, category), DELAY_TICKS);
                }
                break;
            case 22:
                player.removeWindow(inv);
                player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> showCategories(player), DELAY_TICKS);
                break;
            case 24:
                if (currentPage < totalPages - 1) {
                    player.removeWindow(inv);
                    player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openBuyShop(player, currentPage + 1, category), DELAY_TICKS);
                }
                break;
            case 26:
                player.removeWindow(inv);
                break;
        }
    }

    private void addShopNavigation(FakeInventory inv, int currentPage, int totalPages) {
        Item prev = Item.get("minecraft:arrow");
        prev.setCustomName("§6§lPREVIOUS PAGE");
        prev.setLore("§7Click to go to previous page");
        inv.setItem(18, prev);

        Item pageInfo = Item.get("minecraft:book");
        pageInfo.setCustomName("§e§lPAGE " + (currentPage + 1) + "/" + Math.max(1, totalPages));
        pageInfo.setLore("§7Current page");
        inv.setItem(22, pageInfo);

        Item next = Item.get("minecraft:arrow");
        next.setCustomName("§6§lNEXT PAGE");
        next.setLore("§7Click to go to next page");
        inv.setItem(24, next);

        Item close = Item.get("minecraft:barrier");
        close.setCustomName("§c§lCLOSE SHOP");
        close.setLore("§7Click to close the shop");
        inv.setItem(26, close);
    }
}
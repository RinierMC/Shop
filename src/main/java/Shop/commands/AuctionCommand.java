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

public class AuctionCommand extends Command {
    private static final String PREFIX = Main.getPlugin().getShopConfig().prefix();
    private static final ShopConfig CONFIG = Main.getPlugin().getShopConfig();
    private static final long AUCTION_DURATION = 300_000L; // 5 minutes
    private static final int DELAY_TICKS = 10;
    private static final int MAX_LISTING_PRICE = 1_000_000_000;

    public AuctionCommand(String name, String description, String usageMessage, String[] aliases) {
        super(name, description, usageMessage, aliases);
        this.setPermission("auction.cmd");
        this.setPermissionMessage(PREFIX + CONFIG.hasNotPermission());
        this.commandParameters.clear();

        registerParameters();
        this.enableParamTree();
    }

    private void registerParameters() {
        this.commandParameters.put("default", new CommandParameter[]{});
        this.commandParameters.put("list", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"list"})
        });
        this.commandParameters.put("collect", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"collect"})
        });
        this.commandParameters.put("help", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"help"})
        });
        this.commandParameters.put("sell", new CommandParameter[]{
                CommandParameter.newEnum("action", new String[]{"sell"}),
                CommandParameter.newType("price", CommandParamType.RAW_TEXT)
        });
    }

    @Override
    public int execute(CommandSender sender, String commandLabel, Map.Entry<String, ParamList> result, CommandLogger log) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + CONFIG.isNotaPlayer());
            return 0;
        }

        if (result == null || result.getValue() == null) {
            sendHelp(player);
            return 1;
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
            case "list":
                openAuctionList(player, 0);
                break;
            case "sell":
                handleSell(player, result.getValue());
                break;
            case "collect":
                collectItems(player);
                break;
            default:
                player.sendMessage(PREFIX + "§cInvalid action! Use: list, sell, collect");
                sendHelp(player);
                break;
        }

        return 1;
    }

    private void handleSell(Player player, ParamList params) {
        try {
            String rawPrice = ItemUtils.firstNonEmptyParam(params, 1, 2);

            Double price = ItemUtils.parsePositiveDouble(rawPrice);
            if (price == null) {
                player.sendMessage(PREFIX + "§cUsage: /auction sell <price>");
                return;
            }
            if (price > MAX_LISTING_PRICE) {
                player.sendMessage(PREFIX + "§cPrice cannot exceed $" + MAX_LISTING_PRICE + "!");
                return;
            }

            Item item = player.getInventory().getItemInMainHand();
            if (ItemUtils.isEmpty(item)) {
                player.sendMessage(PREFIX + "§cYou need to hold an item to sell!");
                return;
            }

            String itemName = ItemUtils.getItemName(item);
            if (itemName == null) {
                player.sendMessage(PREFIX + "§cInvalid item!");
                return;
            }

            Item listedItem = item.clone();
            player.getInventory().setItemInHand(Item.get("minecraft:air"));

            String auctionId = generateAuctionId();
            ShopConfig.AuctionItem auctionItem = new ShopConfig.AuctionItem(
                    player.getName(),
                    CONFIG.getItemDisplayName(itemName),
                    listedItem.getId(),
                    listedItem.getCount(),
                    price,
                    AUCTION_DURATION
            );

            CONFIG.addAuctionItem(auctionId, auctionItem);
            player.sendMessage(PREFIX + "§aYour item has been listed for §e$" + price + "§a!");

            String broadcast = PREFIX + "§e" + player.getName() + " §6listed §e" + CONFIG.getItemDisplayName(itemName) +
                    " §6for §e$" + price + " §6! Use §e/auction list §6to view!";
            player.getServer().broadcastMessage(broadcast);

        } catch (Exception e) {
            Main.getPlugin().getLogger().warning("Error in /auction sell: " + e.getMessage());
            player.sendMessage(PREFIX + "§cUsage: /auction sell <price>");
        }
    }

    private String generateAuctionId() {
        String id;
        do {
            id = UUID.randomUUID().toString().substring(0, 8);
        } while (CONFIG.getAuctionItems().containsKey(id));
        return id;
    }

    private void sendHelp(Player player) {
        player.sendMessage(PREFIX + "§6§l=== AUCTION HOUSE HELP ===");
        player.sendMessage(PREFIX + "§e/auction §7- Show this help");
        player.sendMessage(PREFIX + "§e/auction list §7- View all active auctions");
        player.sendMessage(PREFIX + "§e/auction sell <price> §7- List item in hand for auction");
        player.sendMessage(PREFIX + "§e/auction collect §7- Collect expired auction items");
    }

    private void openAuctionList(Player player, int page) {
        try {
            Map<String, ShopConfig.AuctionItem> activeAuctions = getActiveAuctions();

            if (activeAuctions.isEmpty()) {
                player.sendMessage(PREFIX + "§cNo items currently listed in auction!");
                return;
            }

            FakeInventory inv = new FakeInventory(FakeInventoryType.DOUBLE_CHEST);
            inv.setTitle("§6§lAUCTION HOUSE - Page " + (page + 1));

            List<Map.Entry<String, ShopConfig.AuctionItem>> auctionList = new ArrayList<>(activeAuctions.entrySet());
            int totalPages = (int) Math.ceil(auctionList.size() / 45.0);

            int start = page * 45;
            int end = Math.min(start + 45, auctionList.size());
            List<Map.Entry<String, ShopConfig.AuctionItem>> pageItems = auctionList.subList(start, end);
            Map<Integer, String> slotToAuctionId = new HashMap<>();

            int slotIndex = 0;
            for (Map.Entry<String, ShopConfig.AuctionItem> entry : pageItems) {
                String id = entry.getKey();
                ShopConfig.AuctionItem item = entry.getValue();

                Item displayItem = Item.get(item.itemId);
                displayItem.setCount(Math.max(1, Math.min(item.amount, displayItem.getMaxStackSize())));

                long timeLeft = item.endTime - System.currentTimeMillis();
                String timeStr = formatTime(timeLeft);
                String status = item.seller.equals(player.getName()) ? "§6YOUR ITEM" : "§aCLICK TO BUY";

                displayItem.setCustomName("§6§l" + item.itemName);
                displayItem.setLore(
                        "§7Seller: §e" + item.seller,
                        "§7Amount: §e" + item.amount,
                        "§7Price: §e$" + (int) item.startingPrice,
                        "§7Time Left: §e" + timeStr,
                        "",
                        status
                );

                slotToAuctionId.put(slotIndex, id);
                inv.setItem(slotIndex++, displayItem);
            }

            addAuctionNavigation(inv, page, totalPages);

            inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
                Player viewer = inventory.getViewers().iterator().next();
                if (viewer == null) return;

                event.setCancelled(true);

                if (clickSlot >= 45 && clickSlot <= 53) {
                    handleAuctionNavigation(inv, clickSlot, page, totalPages, viewer);
                    return;
                }

                String itemId = slotToAuctionId.get(clickSlot);
                if (itemId == null) return;

                ShopConfig.AuctionItem auctionItem = CONFIG.getAuctionItems().get(itemId);
                if (auctionItem == null || !auctionItem.active) {
                    viewer.sendMessage(PREFIX + CONFIG.auctionNotExist());
                    return;
                }

                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> {
                    if (auctionItem.seller.equals(viewer.getName())) {
                        showRemoveConfirmation(viewer, itemId, auctionItem);
                    } else {
                        showBuyConfirmation(viewer, itemId, auctionItem);
                    }
                }, DELAY_TICKS);
            });

            player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
        } catch (Exception e) {
            player.sendMessage(PREFIX + "§cError loading auction list: " + e.getMessage());
            Main.getPlugin().getLogger().warning("Error opening auction list: " + e.getMessage());
        }
    }

    private void showBuyConfirmation(Player player, String auctionId, ShopConfig.AuctionItem item) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§lConfirm Purchase");

        Item displayItem = Item.get(item.itemId);
        displayItem.setCount(Math.max(1, Math.min(item.amount, displayItem.getMaxStackSize())));
        displayItem.setCustomName("§6§l" + item.itemName);
        displayItem.setLore(
                "§7Seller: §e" + item.seller,
                "§7Amount: §e" + item.amount,
                "§7Price: §e$" + (int) item.startingPrice,
                "§7Your balance: §e" + Main.getPlugin().getCoinManager().formatBalance(player),
                "",
                "§aClick CONFIRM to buy",
                "§cClick CANCEL to cancel"
        );
        inv.setItem(22, displayItem);
        placeConfirmCancelButtons(inv, "CONFIRM", "Click to confirm purchase");

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 20) { // Confirm
                ShopConfig.AuctionItem currentItem = CONFIG.getAuctionItems().get(auctionId);
                if (currentItem == null || !currentItem.active) {
                    viewer.sendMessage(PREFIX + CONFIG.auctionNotExist());
                    viewer.removeWindow(inventory);
                    return;
                }
                if (currentItem.seller.equals(viewer.getName())) {
                    viewer.sendMessage(PREFIX + "§cYou cannot buy your own listing!");
                    viewer.removeWindow(inventory);
                    return;
                }
                if (!Main.getPlugin().getCoinManager().hasEnough(viewer, currentItem.startingPrice)) {
                    viewer.sendMessage(PREFIX + CONFIG.notEnoughMoney());
                    viewer.removeWindow(inventory);
                    return;
                }

                Item purchaseItem = Item.get(currentItem.itemId);
                purchaseItem.setCount(currentItem.amount);
                if (!viewer.getInventory().canAddItem(purchaseItem)) {
                    viewer.sendMessage(PREFIX + CONFIG.inventoryFull());
                    viewer.removeWindow(inventory);
                    return;
                }

                CONFIG.removeAuctionItem(auctionId);

                Main.getPlugin().getCoinManager().removeBalance(viewer, currentItem.startingPrice);
                Main.getPlugin().getCoinManager().addBalance(currentItem.seller, currentItem.startingPrice);
                viewer.getInventory().addItem(purchaseItem);

                viewer.sendMessage(PREFIX + "§aYou purchased §e" + currentItem.itemName + " §afor §e$" + (int) currentItem.startingPrice + "§a!");

                Player seller = viewer.getServer().getPlayer(currentItem.seller);
                if (seller != null) {
                    seller.sendMessage(PREFIX + "§e" + viewer.getName() + " §apurchased your §e" + currentItem.itemName + " §afor §e$" + (int) currentItem.startingPrice + "§a!");
                }

                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(viewer, 0), DELAY_TICKS);
            } else if (clickSlot == 24) { // Cancel
                viewer.sendMessage(PREFIX + CONFIG.cancelled());
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(viewer, 0), DELAY_TICKS);
            }
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void showRemoveConfirmation(Player player, String auctionId, ShopConfig.AuctionItem item) {
        FakeInventory inv = new FakeInventory(FakeInventoryType.CHEST);
        inv.setTitle("§6§lRemove Listing");

        Item displayItem = Item.get(item.itemId);
        displayItem.setCount(Math.max(1, Math.min(item.amount, displayItem.getMaxStackSize())));
        displayItem.setCustomName("§6§l" + item.itemName);
        displayItem.setLore(
                "§7Price: §e$" + (int) item.startingPrice,
                "§7Time Left: §e" + formatTime(item.endTime - System.currentTimeMillis()),
                "",
                "§aClick CONFIRM to remove",
                "§cClick CANCEL to cancel"
        );
        inv.setItem(22, displayItem);
        placeConfirmCancelButtons(inv, "REMOVE", "Click to remove listing");

        inv.setDefaultItemHandler((inventory, clickSlot, srcItem, dstItem, event) -> {
            Player viewer = inventory.getViewers().iterator().next();
            if (viewer == null) return;

            event.setCancelled(true);

            if (clickSlot == 20) { // Confirm remove
                ShopConfig.AuctionItem currentItem = CONFIG.getAuctionItems().get(auctionId);
                if (currentItem == null) {
                    viewer.sendMessage(PREFIX + CONFIG.auctionNotExist());
                    viewer.removeWindow(inventory);
                    return;
                }

                Item returnItem = Item.get(currentItem.itemId);
                returnItem.setCount(currentItem.amount);

                if (viewer.getInventory().canAddItem(returnItem)) {
                    viewer.getInventory().addItem(returnItem);
                } else {
                    viewer.getLevel().dropItem(viewer.getPosition(), returnItem);
                    viewer.sendMessage(PREFIX + "§eYour inventory was full! Item was dropped on the ground.");
                }

                CONFIG.removeAuctionItem(auctionId);
                viewer.sendMessage(PREFIX + "§aYour item has been removed from auction!");
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(viewer, 0), DELAY_TICKS);
            } else if (clickSlot == 24) { // Cancel
                viewer.sendMessage(PREFIX + CONFIG.cancelled());
                viewer.removeWindow(inventory);
                viewer.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(viewer, 0), DELAY_TICKS);
            }
        });

        player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> player.addWindow(inv), 5);
    }

    private void placeConfirmCancelButtons(FakeInventory inv, String confirmLabel, String confirmTooltip) {
        Item confirm = Item.get("minecraft:lime_wool");
        confirm.setCustomName("§a§l" + confirmLabel);
        confirm.setLore("§7" + confirmTooltip);
        inv.setItem(20, confirm);

        Item cancel = Item.get("minecraft:red_wool");
        cancel.setCustomName("§c§lCANCEL");
        cancel.setLore("§7Click to cancel");
        inv.setItem(24, cancel);
    }

    private void collectItems(Player player) {
        List<String> collected = new ArrayList<>();
        boolean hasItems = false;

        for (Map.Entry<String, ShopConfig.AuctionItem> entry : new ArrayList<>(CONFIG.getAuctionItems().entrySet())) {
            ShopConfig.AuctionItem item = entry.getValue();
            if (!item.active && item.seller.equals(player.getName())) {
                Item returnItem = Item.get(item.itemId);
                returnItem.setCount(item.amount);

                if (player.getInventory().canAddItem(returnItem)) {
                    player.getInventory().addItem(returnItem);
                    collected.add(item.itemName + " x" + item.amount);
                } else {
                    player.getLevel().dropItem(player.getPosition(), returnItem);
                    collected.add(item.itemName + " x" + item.amount + " (dropped)");
                }
                CONFIG.removeAuctionItem(entry.getKey());
                hasItems = true;
            }
        }

        if (!hasItems) {
            player.sendMessage(PREFIX + "§cYou have no expired items to collect!");
            return;
        }

        player.sendMessage(PREFIX + "§aCollected: §e" + String.join("§a, §e", collected));
    }

    private Map<String, ShopConfig.AuctionItem> getActiveAuctions() {
        Map<String, ShopConfig.AuctionItem> active = new HashMap<>();
        long currentTime = System.currentTimeMillis();
        boolean anyExpired = false;

        for (Map.Entry<String, ShopConfig.AuctionItem> entry : CONFIG.getAuctionItems().entrySet()) {
            ShopConfig.AuctionItem item = entry.getValue();
            if (item.active) {
                if (item.endTime <= currentTime) {
                    item.active = false;
                    anyExpired = true;
                } else {
                    active.put(entry.getKey(), item);
                }
            }
        }

        if (anyExpired) {
            CONFIG.markAuctionDirty();
        }
        return active;
    }

    public static void expireOldAuctions(ShopConfig config) {
        long now = System.currentTimeMillis();
        boolean anyExpired = false;

        for (Map.Entry<String, ShopConfig.AuctionItem> entry : config.getAuctionItems().entrySet()) {
            ShopConfig.AuctionItem item = entry.getValue();
            if (item.active && item.endTime <= now) {
                item.active = false;
                anyExpired = true;

                Player seller = Main.getPlugin().getServer().getPlayer(item.seller);
                if (seller != null) {
                    String prefix = config.prefix();
                    String message = config.auctionExpiredMessage();
                    if (message != null) {
                        seller.sendMessage(prefix + String.format(message, item.itemName));
                    }
                }
            }
        }

        if (anyExpired) {
            config.markAuctionDirty();
        }
        config.saveAuctionDataIfDirty();
    }

    private void addAuctionNavigation(FakeInventory inv, int currentPage, int totalPages) {
        Item prev = Item.get("minecraft:arrow");
        prev.setCustomName("§6§lPREVIOUS PAGE");
        prev.setLore("§7Click to go to previous page");
        inv.setItem(45, prev);

        Item pageInfo = Item.get("minecraft:book");
        pageInfo.setCustomName("§e§lPAGE " + (currentPage + 1) + "/" + Math.max(1, totalPages));
        pageInfo.setLore("§7Current page");
        inv.setItem(49, pageInfo);

        Item next = Item.get("minecraft:arrow");
        next.setCustomName("§6§lNEXT PAGE");
        next.setLore("§7Click to go to next page");
        inv.setItem(51, next);

        Item close = Item.get("minecraft:barrier");
        close.setCustomName("§c§lCLOSE AUCTION HOUSE");
        close.setLore("§7Click to close");
        inv.setItem(53, close);
    }

    private void handleAuctionNavigation(FakeInventory inv, int clickSlot, int currentPage, int totalPages, Player player) {
        switch (clickSlot) {
            case 45:
                if (currentPage > 0) {
                    player.removeWindow(inv);
                    player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(player, currentPage - 1), DELAY_TICKS);
                }
                break;
            case 51:
                if (currentPage < totalPages - 1) {
                    player.removeWindow(inv);
                    player.getServer().getScheduler().scheduleDelayedTask(Main.getPlugin(), () -> openAuctionList(player, currentPage + 1), DELAY_TICKS);
                }
                break;
            case 49:
                player.sendMessage(PREFIX + "§ePage " + (currentPage + 1) + " of " + totalPages);
                break;
            case 53:
                player.removeWindow(inv);
                break;
        }
    }

    private String formatTime(long millis) {
        if (millis <= 0) return "§cExpired";
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }
}
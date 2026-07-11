package Shop.commands;

import Shop.Main;
import Shop.utils.CoinManager;
import Shop.utils.ItemUtils;
import org.powernukkitx.Player;
import org.powernukkitx.command.Command;
import org.powernukkitx.command.CommandSender;
import org.powernukkitx.command.data.CommandParameter;
import org.powernukkitx.command.tree.ParamList;
import org.powernukkitx.command.utils.CommandLogger;
import org.cloudburstmc.protocol.bedrock.data.command.CommandParamType;

import java.util.Locale;
import java.util.Map;

public class CoinCommand extends Command {
    private static final String PREFIX = Main.getPlugin().getShopConfig().prefix();
    private static final CoinManager COIN_MANAGER = Main.getPlugin().getCoinManager();
    private static final double MAX_TRANSACTION = 1_000_000_000.0;

    public CoinCommand(String name, String description, String usageMessage, String[] aliases) {
        super(name, description, usageMessage, aliases);

        if (name.equalsIgnoreCase("addcoin") || name.equalsIgnoreCase("removecoin")) {
            this.setPermission("shop.admin");
        } else {
            this.setPermission("shop.user");
        }
        this.setPermissionMessage(PREFIX + "§cYou don't have permission to use this command!");

        this.commandParameters.clear();
        registerParameters(name);
        this.enableParamTree();
    }

    private void registerParameters(String name) {
        if (name.equalsIgnoreCase("balance")) {
            this.commandParameters.put("default", new CommandParameter[]{});
            this.commandParameters.put("player", new CommandParameter[]{
                    CommandParameter.newType("player", CommandParamType.RAW_TEXT)
            });
        } else if (name.equalsIgnoreCase("pay")) {
            this.commandParameters.put("default", new CommandParameter[]{
                    CommandParameter.newType("player", CommandParamType.RAW_TEXT),
                    CommandParameter.newType("amount", CommandParamType.RAW_TEXT)
            });
        } else if (name.equalsIgnoreCase("topcoin")) {
            this.commandParameters.put("default", new CommandParameter[]{});
        } else if (name.equalsIgnoreCase("addcoin") || name.equalsIgnoreCase("removecoin")) {
            this.commandParameters.put("default", new CommandParameter[]{
                    CommandParameter.newType("player", CommandParamType.RAW_TEXT),
                    CommandParameter.newType("amount", CommandParamType.RAW_TEXT)
            });
        }
    }

    @Override
    public int execute(CommandSender sender, String commandLabel, Map.Entry<String, ParamList> result, CommandLogger log) {
        String commandName = this.getName().toLowerCase(Locale.ROOT);

        if (commandName.equals("topcoin")) {
            showTopBalances(sender);
            return 1;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "§cYou must be a player to use this command!");
            return 0;
        }

        String overload = result.getKey();

        switch (commandName) {
            case "balance":
                handleBalance(player, result, overload);
                break;
            case "pay":
                handlePay(player, result);
                break;
            case "addcoin":
                handleAddCoin(player, result);
                break;
            case "removecoin":
                handleRemoveCoin(player, result);
                break;
            default:
                player.sendMessage(PREFIX + "§cUnknown command!");
                break;
        }

        return 1;
    }

    private void handleBalance(Player player, Map.Entry<String, ParamList> result, String overload) {
        if ("player".equals(overload)) {
            Object targetObj = result.getValue().getResult(0);
            String targetName = targetObj != null ? targetObj.toString().trim() : "";

            if (!targetName.isEmpty()) {
                boolean isSelf = targetName.equalsIgnoreCase(player.getName());
                if (!isSelf && !player.hasPermission("shop.admin") && !player.isOp()) {
                    player.sendMessage(PREFIX + "§cYou don't have permission to check other players' balances!");
                    return;
                }
                double balance = COIN_MANAGER.getBalance(targetName);
                player.sendMessage(PREFIX + "§e" + targetName + "§6's balance: §e" + COIN_MANAGER.formatBalance(balance));
                return;
            }
        }

        double balance = COIN_MANAGER.getBalance(player);
        player.sendMessage(PREFIX + "§6Your balance: §e" + COIN_MANAGER.formatBalance(balance));
    }

    private void handlePay(Player player, Map.Entry<String, ParamList> result) {
        if (result == null || result.getValue() == null) {
            player.sendMessage(PREFIX + "§cUsage: /pay <player> <amount>");
            return;
        }

        Object targetObj = result.getValue().getResult(0);
        Object amountObj = result.getValue().getResult(1);

        String targetName = targetObj != null ? targetObj.toString().trim() : "";
        String amountStr = amountObj != null ? amountObj.toString().trim() : "";

        if (targetName.isEmpty() || amountStr.isEmpty()) {
            player.sendMessage(PREFIX + "§cUsage: /pay <player> <amount>");
            return;
        }

        Double amount = ItemUtils.parsePositiveDouble(amountStr);
        if (amount == null) {
            player.sendMessage(PREFIX + "§cPlease enter a valid positive number!");
            return;
        }
        if (amount > MAX_TRANSACTION) {
            player.sendMessage(PREFIX + "§cAmount cannot exceed " + COIN_MANAGER.formatBalance(MAX_TRANSACTION) + "!");
            return;
        }

        if (targetName.equalsIgnoreCase(player.getName())) {
            player.sendMessage(PREFIX + "§cYou can't pay yourself!");
            return;
        }

        if (!COIN_MANAGER.hasEnough(player, amount)) {
            player.sendMessage(PREFIX + "§cYou don't have enough coins! You have " + COIN_MANAGER.formatBalance(player));
            return;
        }

        if (COIN_MANAGER.transfer(player.getName(), targetName, amount)) {
            player.sendMessage(PREFIX + "§aYou sent " + COIN_MANAGER.formatBalance(amount) + " §ato §e" + targetName + "§a!");

            Player targetPlayer = player.getServer().getPlayer(targetName);
            if (targetPlayer != null) {
                targetPlayer.sendMessage(PREFIX + "§e" + player.getName() + " §asent you " + COIN_MANAGER.formatBalance(amount) + "§a!");
            }
        } else {
            player.sendMessage(PREFIX + "§cFailed to send coins!");
        }
    }

    private void handleAddCoin(Player player, Map.Entry<String, ParamList> result) {
        if (!player.hasPermission("shop.admin") && !player.isOp()) {
            player.sendMessage(PREFIX + "§cYou don't have permission to use this command!");
            return;
        }

        Object[] parsed = parseTargetAndAmount(player, result, "/addcoin <player> <amount>");
        if (parsed == null) return;
        String targetName = (String) parsed[0];
        double amount = (double) parsed[1];

        COIN_MANAGER.addBalance(targetName, amount);
        double newBalance = COIN_MANAGER.getBalance(targetName);

        player.sendMessage(PREFIX + "§aAdded " + COIN_MANAGER.formatBalance(amount) + " §ato §e" + targetName + "§a! New balance: " + COIN_MANAGER.formatBalance(newBalance));

        Player targetPlayer = player.getServer().getPlayer(targetName);
        if (targetPlayer != null) {
            targetPlayer.sendMessage(PREFIX + "§e" + player.getName() + " §aadded " + COIN_MANAGER.formatBalance(amount) + " §ato your account! New balance: " + COIN_MANAGER.formatBalance(newBalance));
        }
    }

    private void handleRemoveCoin(Player player, Map.Entry<String, ParamList> result) {
        if (!player.hasPermission("shop.admin") && !player.isOp()) {
            player.sendMessage(PREFIX + "§cYou don't have permission to use this command!");
            return;
        }

        Object[] parsed = parseTargetAndAmount(player, result, "/removecoin <player> <amount>");
        if (parsed == null) return;
        String targetName = (String) parsed[0];
        double amount = (double) parsed[1];

        double currentBalance = COIN_MANAGER.getBalance(targetName);
        if (currentBalance < amount) {
            player.sendMessage(PREFIX + "§c" + targetName + " §conly has " + COIN_MANAGER.formatBalance(currentBalance) + "!");
            return;
        }

        COIN_MANAGER.removeBalance(targetName, amount);
        double newBalance = COIN_MANAGER.getBalance(targetName);

        player.sendMessage(PREFIX + "§cRemoved " + COIN_MANAGER.formatBalance(amount) + " §afrom §e" + targetName + "§a! New balance: " + COIN_MANAGER.formatBalance(newBalance));

        Player targetPlayer = player.getServer().getPlayer(targetName);
        if (targetPlayer != null) {
            targetPlayer.sendMessage(PREFIX + "§c" + player.getName() + " §cremoved " + COIN_MANAGER.formatBalance(amount) + " §afrom your account! New balance: " + COIN_MANAGER.formatBalance(newBalance));
        }
    }

    private Object[] parseTargetAndAmount(Player player, Map.Entry<String, ParamList> result, String usage) {
        if (result == null || result.getValue() == null) {
            player.sendMessage(PREFIX + "§cUsage: " + usage);
            return null;
        }

        Object targetObj = result.getValue().getResult(0);
        Object amountObj = result.getValue().getResult(1);

        String targetName = targetObj != null ? targetObj.toString().trim() : "";
        String amountStr = amountObj != null ? amountObj.toString().trim() : "";

        if (targetName.isEmpty() || amountStr.isEmpty()) {
            player.sendMessage(PREFIX + "§cUsage: " + usage);
            return null;
        }

        Double amount = ItemUtils.parsePositiveDouble(amountStr);
        if (amount == null) {
            player.sendMessage(PREFIX + "§cPlease enter a valid positive number!");
            return null;
        }
        if (amount > MAX_TRANSACTION) {
            player.sendMessage(PREFIX + "§cAmount cannot exceed " + COIN_MANAGER.formatBalance(MAX_TRANSACTION) + "!");
            return null;
        }

        return new Object[]{targetName, amount};
    }

    private void showTopBalances(CommandSender sender) {
        Map<String, Double> topBalances = COIN_MANAGER.getTopBalances();

        if (topBalances.isEmpty()) {
            sender.sendMessage(PREFIX + "§cNo players have coins yet!");
            return;
        }

        sender.sendMessage(PREFIX + "§6§l=== TOP 10 COIN BALANCES ===");
        int rank = 1;
        for (Map.Entry<String, Double> entry : topBalances.entrySet()) {
            String playerName = entry.getKey();
            double balance = entry.getValue();
            String color = rank == 1 ? "§6" : rank == 2 ? "§7" : rank == 3 ? "§e" : "§f";
            sender.sendMessage(PREFIX + color + "#" + rank + " §e" + playerName + " §f- " + COIN_MANAGER.formatBalance(balance));
            rank++;
        }
    }
}
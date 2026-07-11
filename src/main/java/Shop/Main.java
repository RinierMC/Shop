package Shop;

import Shop.commands.ShopCommand;
import Shop.commands.AuctionCommand;
import Shop.commands.CoinCommand;
import Shop.utils.ShopConfig;
import Shop.utils.CoinManager;
import org.powernukkitx.plugin.PluginBase;

public class Main extends PluginBase {

    private static final int COIN_AUTOSAVE_INTERVAL_TICKS = 20 * 60 * 10;

    private static final int AUCTION_CHECK_INTERVAL_TICKS = 20;

    private ShopConfig shopConfig;
    private CoinManager coinManager;
    public static Main plugin;

    public Main() {
    }

    @Override
    public void onEnable() {
        plugin = this;

        this.shopConfig = new ShopConfig(this);
        this.shopConfig.createDefault();
        this.coinManager = new CoinManager(this);
        this.coinManager.loadData();

        String prefix = this.shopConfig.prefix();
        this.getServer().getLogger().info(prefix + "§eThe Shop plugin has been activated!");

        registerCommands(prefix);

        this.getServer().getScheduler().scheduleDelayedRepeatingTask(this, () -> {
            if (coinManager != null) {
                coinManager.saveData();
            }
        }, COIN_AUTOSAVE_INTERVAL_TICKS, COIN_AUTOSAVE_INTERVAL_TICKS);

        this.getServer().getScheduler().scheduleDelayedRepeatingTask(this, () -> {
            if (shopConfig != null) {
                AuctionCommand.expireOldAuctions(shopConfig);
            }
        }, AUCTION_CHECK_INTERVAL_TICKS, AUCTION_CHECK_INTERVAL_TICKS);
    }

    private void registerCommands(String prefix) {
        try {
            this.getServer().getCommandMap().register("shop",
                    new ShopCommand("shop", this.shopConfig.shopDescription(), this.shopConfig.usageMessage(), new String[]{"sh"}));
            this.getServer().getCommandMap().register("auction",
                    new AuctionCommand("auction", this.shopConfig.auctionDescription(), this.shopConfig.auctionUsage(), new String[]{"ah", "auc"}));
            this.getServer().getCommandMap().register("balance",
                    new CoinCommand("balance", "Check your balance", "/balance [player]", new String[]{"bal", "money"}));
            this.getServer().getCommandMap().register("pay",
                    new CoinCommand("pay", "Pay another player", "/pay <player> <amount>", new String[]{"send"}));
            this.getServer().getCommandMap().register("topcoin",
                    new CoinCommand("topcoin", "View top coin balances", "/topcoin", new String[]{"topmoney", "topbal"}));
            this.getServer().getCommandMap().register("addcoin",
                    new CoinCommand("addcoin", "Add coins to a player (Admin)", "/addcoin <player> <amount>", new String[]{"givecoin"}));
            this.getServer().getCommandMap().register("removecoin",
                    new CoinCommand("removecoin", "Remove coins from a player (Admin)", "/removecoin <player> <amount>", new String[]{"takecoin"}));
        } catch (Exception e) {
            this.getServer().getLogger().error(prefix + "§cFailed to register one or more commands!", e);
        }
    }

    @Override
    public void onDisable() {
        this.getServer().getScheduler().cancelTask(this);

        if (coinManager != null) {
            coinManager.forceSave();
        }
        if (shopConfig != null) {
            shopConfig.saveAuctionDataIfDirty();
        }

        String prefix = this.shopConfig != null ? this.shopConfig.prefix() : "§6Shop §f» ";
        this.getServer().getLogger().info(prefix + "§eThe Shop plugin has been deactivated!");
    }

    public ShopConfig getShopConfig() {
        return this.shopConfig;
    }

    public CoinManager getCoinManager() {
        return this.coinManager;
    }

    public static Main getPlugin() {
        return plugin;
    }
}
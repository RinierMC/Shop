package Shop.utils;

import Shop.Main;
import org.powernukkitx.Player;
import org.powernukkitx.utils.Config;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class CoinManager {
    private final Config config;
    private final File file;
    private final Map<String, Double> balances = new ConcurrentHashMap<>();
    private final Map<String, Double> topBalances = new LinkedHashMap<>();
    private volatile long lastTopUpdate;
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    private static final double MAX_BALANCE = 1_000_000_000_000.0;

    public CoinManager(Main plugin) {
        this.file = new File(plugin.getDataFolder(), "coins.yml");
        this.config = new Config(this.file, 2);
        this.lastTopUpdate = System.currentTimeMillis();
    }

    public void loadData() {
        if (!file.exists()) {
            createDefaultData();
            return;
        }

        String path = "balances.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(path)) {
                String playerName = key.substring(path.length());
                if (!playerName.isEmpty()) {
                    try {
                        double balance = this.config.getDouble(key);
                        if (Double.isFinite(balance) && balance >= 0) {
                            balances.put(playerName.toLowerCase(Locale.ROOT), balance);
                        }
                    } catch (Exception e) {
                        Main.getPlugin().getLogger().warning("Skipped corrupt balance entry '" + playerName + "': " + e.getMessage());
                    }
                }
            }
        }
        updateTopBalances();
    }

    public void saveData() {
        if (!dirty.get()) return;

        String path = "balances.";
        for (String key : this.config.getKeys(true)) {
            if (key.startsWith(path)) {
                this.config.remove(key);
            }
        }

        for (Map.Entry<String, Double> entry : balances.entrySet()) {
            this.config.set("balances." + entry.getKey(), entry.getValue());
        }
        this.config.save(this.file);
        dirty.set(false);
    }

    public void forceSave() {
        dirty.set(true);
        saveData();
    }

    private void createDefaultData() {
        this.config.set("balances.default", 0.0);
        this.config.save(this.file);
    }

    public double getBalance(String playerName) {
        if (playerName == null) return 0.0;
        return balances.getOrDefault(playerName.toLowerCase(Locale.ROOT), 0.0);
    }

    public double getBalance(Player player) {
        return getBalance(player.getName());
    }

    public void setBalance(String playerName, double amount) {
        if (playerName == null || !Double.isFinite(amount)) return;
        amount = Math.max(0, Math.min(amount, MAX_BALANCE));
        balances.put(playerName.toLowerCase(Locale.ROOT), amount);
        dirty.set(true);
        updateTopBalances();
    }

    public void setBalance(Player player, double amount) {
        setBalance(player.getName(), amount);
    }

    public void addBalance(String playerName, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return;
        setBalance(playerName, getBalance(playerName) + amount);
    }

    public void addBalance(Player player, double amount) {
        addBalance(player.getName(), amount);
    }

    public void removeBalance(String playerName, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return;
        double newBalance = Math.max(0, getBalance(playerName) - amount);
        setBalance(playerName, newBalance);
    }

    public void removeBalance(Player player, double amount) {
        removeBalance(player.getName(), amount);
    }

    public boolean hasEnough(String playerName, double amount) {
        return Double.isFinite(amount) && getBalance(playerName) >= amount;
    }

    public boolean hasEnough(Player player, double amount) {
        return hasEnough(player.getName(), amount);
    }

    public synchronized boolean transfer(String fromPlayer, String toPlayer, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return false;
        if (fromPlayer == null || toPlayer == null) return false;
        if (fromPlayer.equalsIgnoreCase(toPlayer)) return false;
        if (!hasEnough(fromPlayer, amount)) return false;

        removeBalance(fromPlayer, amount);
        addBalance(toPlayer, amount);
        return true;
    }

    public boolean transfer(Player fromPlayer, Player toPlayer, double amount) {
        return transfer(fromPlayer.getName(), toPlayer.getName(), amount);
    }

    private void updateTopBalances() {
        Map<String, Double> sorted = new LinkedHashMap<>();
        balances.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));

        synchronized (topBalances) {
            topBalances.clear();
            topBalances.putAll(sorted);
        }
        lastTopUpdate = System.currentTimeMillis();
    }

    public Map<String, Double> getTopBalances() {
        if (System.currentTimeMillis() - lastTopUpdate > 60_000) {
            updateTopBalances();
        }
        synchronized (topBalances) {
            return new LinkedHashMap<>(topBalances);
        }
    }

    public List<String> getTopPlayers() {
        return new ArrayList<>(getTopBalances().keySet());
    }

    public String formatBalance(double amount) {
        return String.format(Locale.ROOT, "$%.0f", amount);
    }

    public String formatBalance(Player player) {
        return formatBalance(getBalance(player));
    }

    public String formatBalance(String playerName) {
        return formatBalance(getBalance(playerName));
    }
}
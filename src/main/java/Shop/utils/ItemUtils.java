package Shop.utils;

import org.powernukkitx.command.tree.ParamList;
import org.powernukkitx.item.Item;

public final class ItemUtils {

    private ItemUtils() {
    }

    public static String getItemName(Item item) {
        if (item == null) return null;
        String id = item.getId();
        if (id == null) return null;
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    public static boolean isEmpty(Item item) {
        return item == null || item.getId() == null
                || item.getId().equals("minecraft:air")
                || item.getCount() <= 0;
    }

    public static String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        String[] words = str.split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1).toLowerCase())
                        .append(" ");
            }
        }
        return result.toString().trim();
    }

    public static String firstNonEmptyParam(ParamList params, int... indices) {
        if (params == null) return null;
        for (int index : indices) {
            try {
                Object value = params.getResult(index);
                if (value != null) {
                    String str = value.toString().trim();
                    if (!str.isEmpty()) {
                        return str;
                    }
                }
            } catch (Exception ignored) {

            }
        }
        return null;
    }

    public static Double parsePositiveDouble(String raw) {
        if (raw == null) return null;
        try {
            double value = Double.parseDouble(raw.trim());
            if (!Double.isFinite(value) || value <= 0) return null;
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
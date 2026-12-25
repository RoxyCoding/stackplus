package chihalu.stackplus;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** 保存と同期で同じキーを使い、ゲーム側には変更途中のマップを渡さない。 */
record StackRules(int stackLimit, Map<String, Integer> itemStackLimits, Map<String, Integer> stackVariantLimits,
                  Set<String> forcedStackableItems, Set<String> forbiddenStackableItems) {
    private static final String LIMIT = "stackLimit";
    private static final String ITEM = "item.";
    private static final String VARIANT = "stack.";
    private static final String FORCE = "force.";
    private static final String FORBID = "forbid.item.";

    StackRules {
        stackLimit = clamp(stackLimit);
        itemStackLimits = Map.copyOf(itemStackLimits);
        stackVariantLimits = Map.copyOf(stackVariantLimits);
        forcedStackableItems = Set.copyOf(forcedStackableItems);
        forbiddenStackableItems = Set.copyOf(forbiddenStackableItems);
    }

    static int clamp(int value) {
        return Math.max(StackLimitConfig.MIN_STACK_LIMIT, Math.min(StackLimitConfig.MAX_STACK_LIMIT, value));
    }

    static StackRules load(Properties properties) {
        int limit = Integer.parseInt(properties.getProperty(LIMIT, String.valueOf(StackLimitConfig.DEFAULT_STACK_LIMIT)));
        return new StackRules(limit, loadLimits(properties, ITEM), loadLimits(properties, VARIANT),
                StackRuleConfigSupport.loadEnabledRuleIds(properties, FORCE),
                StackRuleConfigSupport.loadEnabledRuleIds(properties, FORBID));
    }

    // コマンドでの読み込みでは、不正な値を黙って飛ばして既存ルールを消さない。
    static StackRules checked(Properties properties) {
        if (!properties.containsKey(LIMIT)) {
            throw new IllegalArgumentException("Missing stackLimit");
        }
        for (String key : properties.stringPropertyNames()) {
            String value = properties.getProperty(key);
            if (key.equals(LIMIT) || key.startsWith(ITEM) || key.startsWith(VARIANT)) {
                int limit = Integer.parseInt(value);
                if (limit != clamp(limit) || key.equals(ITEM) || key.equals(VARIANT)) {
                    throw new IllegalArgumentException("Invalid limit for " + key);
                }
            } else if (key.startsWith(FORCE) || key.startsWith(FORBID)) {
                if (key.equals(FORCE) || key.equals(FORBID)
                        || (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))) {
                    throw new IllegalArgumentException("Invalid flag for " + key);
                }
            }
        }
        return load(properties);
    }

    static boolean isItemRule(String key) {
        return key.startsWith(ITEM) || key.startsWith(VARIANT) || key.startsWith(FORCE) || key.startsWith(FORBID);
    }

    Properties itemProperties() {
        Properties items = properties();
        items.remove(LIMIT);
        return items;
    }

    private static Map<String, Integer> loadLimits(Properties properties, String prefix) {
        Map<String, Integer> limits = new LinkedHashMap<>();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith(prefix) || key.substring(prefix.length()).isBlank()) {
                continue;
            }
            try {
                limits.put(key.substring(prefix.length()), clamp(Integer.parseInt(properties.getProperty(key))));
            } catch (NumberFormatException exception) {
                StackPlus.LOGGER.warn("StackPlus 設定の上限をスキップしました: {}={}", key, properties.getProperty(key));
            }
        }
        return limits;
    }

    Properties properties() {
        Properties properties = new Properties();
        properties.setProperty(LIMIT, String.valueOf(stackLimit));
        itemStackLimits.forEach((id, value) -> properties.setProperty(ITEM + id, String.valueOf(value)));
        stackVariantLimits.forEach((key, value) -> properties.setProperty(VARIANT + key, String.valueOf(value)));
        forcedStackableItems.forEach(id -> properties.setProperty(FORCE + id, "true"));
        forbiddenStackableItems.forEach(id -> properties.setProperty(FORBID + id, "true"));
        return properties;
    }

    String encode() {
        StringWriter writer = new StringWriter();
        try {
            properties().store(writer, null);
        } catch (IOException exception) {
            throw new IllegalStateException("StackPlus rules could not be serialized", exception);
        }
        return writer.toString();
    }

    static StackRules decode(String data) {
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(data));
            return load(properties);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid StackPlus server rules", exception);
        }
    }
}

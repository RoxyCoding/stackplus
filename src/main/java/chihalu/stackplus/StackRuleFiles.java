package chihalu.stackplus;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.TreeSet;

/** コマンドがアクセスするファイルはサーバーの設定ディレクトリ内に固定する。 */
final class StackRuleFiles {
    private static final String FORMAT = "stackplusItemRulesVersion";
    private final Path config;
    private final Path exchange;
    private final Path previous;
    private Stamp observed;
    private boolean pending;

    private record Stamp(FileTime modified, long size) {}

    StackRuleFiles(Path config) {
        this.config = config;
        Path folder = config.resolveSibling("stackplus");
        exchange = folder.resolve("item-rules.properties");
        previous = folder.resolve("item-rules.previous.properties");
    }

    // エディタが書き込み中のファイルを読まないよう、連続する2回の確認で更新時刻とサイズが同じになるまで待つ。
    boolean readyForReload() throws IOException {
        var attrs = Files.readAttributes(config, BasicFileAttributes.class);
        var stamp = new Stamp(attrs.lastModifiedTime(), attrs.size());
        if (!stamp.equals(observed)) {
            observed = stamp;
            pending = true;
            return false;
        }
        if (!pending) return false;
        pending = false;
        return true;
    }

    StackRules reload() throws IOException {
        return reloadSettings().rules();
    }

    StackRuleEdit.Result reloadSettings() throws IOException {
        return checkedSettings(read(config));
    }

    private static StackRuleEdit.Result checkedSettings(Properties properties) {
        StackRules rules = StackRules.checked(properties);
        List<Integer> presets = new ArrayList<>();
        for (String part : properties.getProperty("customStackLimitPresets", "").split(",")) {
            if (part.isBlank()) continue;
            int value = Integer.parseInt(part.trim());
            if (StackRules.clamp(value) != value || presets.size() == StackLimitConfig.MAX_CUSTOM_STACK_LIMIT_PRESETS
                    || presets.contains(value)) {
                throw new IllegalArgumentException("Invalid customStackLimitPresets");
            }
            presets.add(value);
        }
        return new StackRuleEdit.Result(rules, List.copyOf(presets));
    }

    void saveEdited(StackRuleEdit.Result current, StackRuleEdit.Result result) throws IOException {
        Properties saved = read(config);
        if (!checkedSettings(saved).equals(current)) {
            throw new IOException("Reload pending changes to stackplus.properties first");
        }
        saved.keySet().removeIf(key -> StackRules.isItemRule((String) key));
        saved.putAll(result.rules().properties());
        saved.setProperty("customStackLimitPresets", serializePresets(result.presets()));
        write(config, saved);
    }

    static String serializePresets(List<Integer> presets) {
        return presets.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
    }

    void exportItems(StackRules current) throws IOException {
        write(exchange, portable(current));
    }

    Preview previewItems(StackRules current) throws IOException {
        Properties incoming = read(exchange);
        if (!"1".equals(incoming.remove(FORMAT))
                || !incoming.stringPropertyNames().stream().allMatch(StackRules::isItemRule)) {
            throw new IllegalArgumentException("Invalid StackPlus item rules file");
        }
        incoming.setProperty("stackLimit", String.valueOf(current.stackLimit()));
        return new Preview(current, StackRules.checked(incoming));
    }

    boolean importItems(StackRules current, Preview preview) throws IOException {
        // 確認した内容と異なるルールを適用したり、未反映のファイル編集を上書きしたりしない。
        if (preview.before().equals(preview.after()) || !preview.equals(previewItems(current))) {
            return false;
        }
        Properties saved = read(config);
        if (!StackRules.checked(saved).equals(current)) {
            return false;
        }
        saved.keySet().removeIf(key -> StackRules.isItemRule((String) key));
        saved.putAll(preview.after().itemProperties());
        write(previous, portable(current));
        write(config, saved);
        return true;
    }

    record Change(String key, String before, String after) {
    }

    record Preview(StackRules before, StackRules after) {
        List<Change> changes() {
            Properties oldItems = before.itemProperties();
            Properties newItems = after.itemProperties();
            var keys = new TreeSet<>(oldItems.stringPropertyNames());
            keys.addAll(newItems.stringPropertyNames());
            List<Change> changes = new ArrayList<>();
            for (String key : keys) {
                String oldValue = oldItems.getProperty(key);
                String newValue = newItems.getProperty(key);
                if (!Objects.equals(oldValue, newValue)) {
                    changes.add(new Change(key, oldValue, newValue));
                }
            }
            return changes;
        }
    }

    private static Properties portable(StackRules rules) {
        Properties items = rules.itemProperties();
        items.setProperty(FORMAT, "1");
        return items;
    }

    private static Properties read(Path file) throws IOException {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(file)) {
            properties.load(input);
        }
        return properties;
    }

    private static void write(Path file, Properties properties) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "stackplus-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temp)) {
                properties.store(output, "StackPlus");
            }
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}

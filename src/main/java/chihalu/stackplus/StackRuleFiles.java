package chihalu.stackplus;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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

    StackRuleFiles(Path config) {
        this.config = config;
        Path folder = config.resolveSibling("stackplus");
        exchange = folder.resolve("item-rules.properties");
        previous = folder.resolve("item-rules.previous.properties");
    }

    StackRules reload() throws IOException {
        return StackRules.checked(read(config));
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

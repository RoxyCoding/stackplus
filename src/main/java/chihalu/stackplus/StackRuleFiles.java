package chihalu.stackplus;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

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

    StackRules importItems(StackRules current) throws IOException {
        Properties incoming = read(exchange);
        if (!"1".equals(incoming.remove(FORMAT))
                || !incoming.stringPropertyNames().stream().allMatch(StackRules::isItemRule)) {
            throw new IllegalArgumentException("Invalid StackPlus item rules file");
        }
        incoming.setProperty("stackLimit", String.valueOf(current.stackLimit()));
        StackRules next = StackRules.checked(incoming);
        Properties saved = read(config);
        saved.keySet().removeIf(key -> StackRules.isItemRule((String) key));
        saved.putAll(next.itemProperties());
        write(previous, portable(current));
        write(config, saved);
        return next;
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

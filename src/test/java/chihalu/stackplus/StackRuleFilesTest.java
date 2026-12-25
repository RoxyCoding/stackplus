package chihalu.stackplus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

final class StackRuleFilesTest {
    static void run() throws IOException {
        Path folder = Files.createTempDirectory("stackplus-test-");
        Path config = folder.resolve("stackplus.properties");
        Path items = folder.resolve("stackplus/item-rules.properties");
        Path previous = folder.resolve("stackplus/item-rules.previous.properties");
        try {
            StackRuleFiles files = new StackRuleFiles(config);
            Files.writeString(config, "stackLimit=256\nitem.old=90\ndisplayMode=99plus\notherKey=kept\n");
            StackRules original = files.reload();
            StackRules source = new StackRules(1_000, Map.of("minecraft:stone", 50),
                    Map.of("minecraft:potion#AQ", 16), Set.of("minecraft:stone"), Set.of("minecraft:stick"));
            files.exportItems(source);
            if (Files.readString(items).contains("stackLimit")) {
                throw new AssertionError("Export includes the global limit");
            }
            StackRules imported = files.importItems(original);
            if (imported.stackLimit() != 256 || !imported.itemProperties().equals(source.itemProperties())
                    || !files.reload().equals(imported)) {
                throw new AssertionError("Imported rules or persisted limit differ");
            }
            String saved = Files.readString(config);
            if (!saved.contains("displayMode=99plus") || !saved.contains("otherKey=kept")) {
                throw new AssertionError("Lost unrelated preferences");
            }
            Properties backup = new Properties();
            try (var stream = Files.newInputStream(previous)) {
                backup.load(stream);
            }
            if (!"90".equals(backup.getProperty("item.old"))) {
                throw new AssertionError("Missing previous item rules");
            }
            for (String invalid : new String[]{"", "stackplusItemRulesVersion=1\nitem.stone=0",
                    "stackplusItemRulesVersion=1\nforce.stone=maybe", "stackplusItemRulesVersion=1\nstackLimit=42"}) {
                Files.writeString(items, invalid);
                try {
                    files.importItems(imported);
                    throw new AssertionError("Bad import accepted");
                } catch (IllegalArgumentException expected) {
                    if (!Files.readString(config).equals(saved)) {
                        throw new AssertionError("Invalid import changed the file");
                    }
                }
            }
            Files.writeString(config, "stackLimit=not-a-number");
            try {
                files.reload();
                throw new AssertionError("Bad reload accepted");
            } catch (IllegalArgumentException expected) {
                // 呼び出し側は検証成功後にだけルールを切り替える。
            }
        } finally {
            Files.deleteIfExists(items);
            Files.deleteIfExists(previous);
            Files.deleteIfExists(items.getParent());
            Files.deleteIfExists(config);
            Files.deleteIfExists(folder);
        }
    }
}

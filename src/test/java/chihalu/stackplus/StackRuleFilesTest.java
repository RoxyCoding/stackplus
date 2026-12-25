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
            String initial = Files.readString(config);
            var preview = files.previewItems(original);
            var changes = preview.changes();
            if (changes.size() != 5 || !changes.contains(new StackRuleFiles.Change("item.old", "90", null))
                    || !changes.contains(new StackRuleFiles.Change("stack.minecraft:potion#AQ", null, "16"))
                    || !changes.contains(new StackRuleFiles.Change("force.minecraft:stone", null, "true"))
                    || !changes.contains(new StackRuleFiles.Change("forbid.item.minecraft:stick", null, "true"))
                    || !Files.readString(config).equals(initial) || Files.exists(previous)) {
                throw new AssertionError("Incorrect preview or premature writes");
            }
            var other = new StackRules(256, Map.of("old", 55), Map.of(), Set.of(), Set.of());
            files.exportItems(other);
            if (!files.previewItems(original).changes().equals(java.util.List.of(new StackRuleFiles.Change("item.old", "90", "55")))
                    || files.importItems(original, preview) || Files.exists(previous)) {
                throw new AssertionError("Changed import file accepted");
            }
            files.exportItems(source);
            if (files.importItems(other, preview) || !Files.readString(config).equals(initial)) {
                throw new AssertionError("Changed active rules accepted");
            }
            Files.writeString(config, initial.replace("item.old=90", "item.old=80"));
            if (files.importItems(original, preview) || Files.exists(previous) || !Files.readString(config).contains("item.old=80")) {
                throw new AssertionError("Overwrote uncommitted configuration changes");
            }
            Files.writeString(config, initial);
            if (!files.importItems(original, preview)) {
                throw new AssertionError("Valid preview rejected");
            }
            StackRules imported = preview.after();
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
            var unchanged = files.previewItems(imported);
            if (!unchanged.changes().isEmpty() || files.importItems(imported, unchanged)
                    || !Files.readString(previous).contains("item.old=90")) {
                throw new AssertionError("No-op import replaced the backup");
            }
            for (String invalid : new String[]{"", "stackplusItemRulesVersion=1\nitem.stone=0",
                    "stackplusItemRulesVersion=1\nforce.stone=maybe", "stackplusItemRulesVersion=1\nstackLimit=42"}) {
                Files.writeString(items, invalid);
                try {
                    files.previewItems(imported);
                    throw new AssertionError("Bad import accepted");
                } catch (IllegalArgumentException expected) {
                    if (!Files.readString(config).equals(saved)) {
                        throw new AssertionError("Invalid import changed the file");
                    }
                }
            }
            var edited = new StackRuleEdit.Result(other, java.util.List.of(64, 512));
            files.saveEdited(files.reloadSettings(), edited);
            if (!files.reloadSettings().equals(edited) || !Files.readString(config).contains("otherKey=kept")) {
                throw new AssertionError("Rule or preset save did not survive reload");
            }
            if (files.readyForReload() || !files.readyForReload() || files.readyForReload()) {
                throw new AssertionError("A stable save must trigger exactly one automatic reload");
            }
            Files.writeString(config, "stackLimit=30");
            if (files.readyForReload()) throw new AssertionError("Read before write settled");
            Files.writeString(config, "stackLimit=3000\ncustomStackLimitPresets=50,75");
            if (files.readyForReload() || !files.readyForReload() || files.reload().stackLimit() != 3000
                    || !files.reloadSettings().presets().equals(java.util.List.of(50, 75))) {
                throw new AssertionError("Failed to reload the final save");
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

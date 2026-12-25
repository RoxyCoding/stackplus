package chihalu.stackplus;

import java.io.IOException;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

final class StackRuleImportCommand {
    private static final int PAGE_SIZE = 6;
    private static final long TIMEOUT = TimeUnit.MINUTES.toNanos(2);

    // コマンド登録ごとに分離し、プレイヤーの再接続やワールド切り替えで確認を引き継がない。
    private final Map<Object, Pending> pending = new WeakHashMap<>();

    private record Pending(StackRuleFiles.Preview rules, long started) {
        boolean expired() {
            return System.nanoTime() - started >= TIMEOUT;
        }
    }

    private static Object sender(CommandSourceStack source) {
        return source.getPlayer() != null ? source.getPlayer() : source.getServer();
    }

    int preview(CommandSourceStack source, int page) {
        Object sender = sender(source);
        Pending entry = pending.remove(sender);
        try {
            if (page == 1) {
                entry = new Pending(StackLimitConfig.previewItemRules(), System.nanoTime());
            } else if (entry == null || entry.expired()) {
                return requirePreview(source);
            }
            var changes = entry.rules().changes();
            if (changes.isEmpty()) {
                source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.import.same",
                        "No item rules would change."), false);
                return 1;
            }
            int pages = (changes.size() - 1) / PAGE_SIZE + 1;
            if (page > pages) {
                pending.put(sender, entry);
                source.sendFailure(Component.translatableWithFallback("command.stackplus.import.page",
                        "Choose a page from 1 to %s.", pages));
                return 0;
            }
            long added = changes.stream().filter(change -> change.before() == null).count();
            long removed = changes.stream().filter(change -> change.after() == null).count();
            source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.import.preview",
                    "Preview (%s/%s) | Add %s, change %s, remove %s", page, pages, added,
                    changes.size() - added - removed, removed), false);
            int start = (page - 1) * PAGE_SIZE;
            for (var change : changes.subList(start, Math.min(start + PAGE_SIZE, changes.size()))) {
                source.sendSuccess(() -> Component.literal(describe(change)), false);
            }
            if (page < pages) {
                source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.import.next",
                        "Next page → /stackplus import %s", page + 1), false);
            }
            source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.import.confirm",
                    "To apply all changes, run /stackplus import confirm within 2 minutes of the preview."), false);
            pending.put(sender, entry);
            return 1;
        } catch (IOException | IllegalArgumentException exception) {
            return StackPlusCommands.failed(source, "import", exception);
        }
    }

    private static String describe(StackRuleFiles.Change change) {
        // コンポーネントを含む長いキーや改行をそのままチャットに流さない。
        String key = change.key().replaceAll("[\\p{Cc}§]", "?");
        if (key.length() > 64) {
            key = key.substring(0, 48) + "…" + key.substring(key.length() - 12);
        }
        if (change.before() == null) {
            return "+ " + key + " = " + change.after();
        }
        if (change.after() == null) {
            return "- " + key + " = " + change.before();
        }
        return "~ " + key + " = " + change.before() + " → " + change.after();
    }

    int confirm(CommandSourceStack source) {
        Pending entry = pending.remove(sender(source));
        if (entry == null || entry.expired()) {
            return requirePreview(source);
        }
        try {
            if (!StackLimitConfig.importItemRules(entry.rules())) {
                source.sendFailure(Component.translatableWithFallback("command.stackplus.import.changed",
                        "Rules changed. Check the files, reload if needed and run /stackplus import again."));
                return 0;
            }
            source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.import",
                    "Imported item rules. Previous rules are in config/stackplus/item-rules.previous.properties."), false);
            return 1;
        } catch (IOException | IllegalArgumentException exception) {
            return StackPlusCommands.failed(source, "import confirm", exception);
        }
    }

    private static int requirePreview(CommandSourceStack source) {
        source.sendFailure(Component.translatableWithFallback("command.stackplus.import.required",
                "Run /stackplus import first to preview the changes."));
        return 0;
    }
}

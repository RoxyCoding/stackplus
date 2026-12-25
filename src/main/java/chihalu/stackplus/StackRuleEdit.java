package chihalu.stackplus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 送信者が変更した項目だけを現在のサーバールールに適用する。 */
public record StackRuleEdit(Action action, String key, int value) {
    public enum Action { LIMIT, ADD_PRESET, REMOVE_PRESET, SET, FORBID, RESET }

    record Result(StackRules rules, List<Integer> presets) {}

    static Result apply(StackRules current, List<Integer> presets, List<StackRuleEdit> edits,
                        Predicate<String> knownItem) {
        if (edits == null || edits.isEmpty() || edits.size() > 512) {
            throw new IllegalArgumentException("Invalid edit count");
        }
        var next = current.properties();
        var buttons = new ArrayList<>(presets);
        for (var edit : edits) {
            if (edit == null || edit.action == null || edit.key == null || edit.value != StackRules.clamp(edit.value)) {
                throw new IllegalArgumentException("Invalid edit");
            }
            switch (edit.action) {
                case LIMIT -> next.setProperty("stackLimit", Integer.toString(edit.value));
                case ADD_PRESET -> {
                    if (buttons.size() >= StackLimitConfig.MAX_CUSTOM_STACK_LIMIT_PRESETS || buttons.contains(edit.value)) {
                        throw new IllegalArgumentException("Invalid preset");
                    }
                    buttons.add(edit.value);
                }
                case REMOVE_PRESET -> buttons.remove(Integer.valueOf(edit.value));
                case SET, FORBID, RESET -> {
                    int separator = edit.key.indexOf('#');
                    String id = separator < 0 ? edit.key : edit.key.substring(0, separator);
                    if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !knownItem.test(id)
                            || separator >= 0 && (edit.action != Action.SET
                            || !edit.key.substring(separator + 1).matches("[a-zA-Z0-9_-]+"))) {
                        throw new IllegalArgumentException("Invalid item");
                    }
                    if (edit.action == Action.FORBID) {
                        next.setProperty("forbid.item." + id, "true");
                        continue;
                    }
                    next.remove("forbid.item." + id);
                    if (edit.action == Action.RESET) {
                        next.remove("item." + id);
                        next.remove("force." + id);
                        next.keySet().removeIf(k -> k.toString().startsWith("stack." + id + "#"));
                    } else if (separator >= 0) {
                        next.setProperty("stack." + edit.key, Integer.toString(edit.value));
                    } else {
                        next.setProperty("item." + id, Integer.toString(edit.value));
                        next.setProperty("force." + id, Boolean.toString(edit.value > 1));
                    }
                }
            }
        }
        return new Result(StackRules.checked(next), List.copyOf(buttons));
    }
}

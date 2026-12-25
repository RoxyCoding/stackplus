package chihalu.stackplus;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.NumberFormat;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * スタック数設定を管理し、通常アイテムへ設定されたスタック制限を適用します。
 */
public class StackLimitConfig {
    public static final int DEFAULT_STACK_LIMIT = 1000;
    public static final int MIN_STACK_LIMIT = 1;
    public static final int MAX_STACK_LIMIT = 1_000_000_000;
    public static final int MAX_CUSTOM_STACK_LIMIT_PRESETS = 4;
    private static final String CONFIG_FILE_NAME = "stackplus.properties";
    private static final String DISPLAY_MODE_KEY = "displayMode";
    private static final String SLOT_COUNT_FONT_KEY = "slotCountFont";
    private static final String SELECTED_ITEM_COUNT_FONT_KEY = "selectedItemCountFont";
    private static final String TOOLTIP_COUNT_FONT_KEY = "tooltipCountFont";
    private static final String FONT_PRIORITY_KEY = "fontPriority";
    private static final String UNIFORM_SLOT_COUNT_HEIGHT_KEY = "uniformSlotCountHeight";
    private static final String SELECTED_ITEM_COUNT_MODE_KEY = "selectedItemCountMode";
    private static final String SELECTED_ITEM_COUNT_POSITION_KEY = "selectedItemCountPosition";
    private static final String SELECTED_ITEM_COUNT_ALWAYS_VISIBLE_KEY = "selectedItemCountAlwaysVisible";
    private static final String UPDATE_NOTIFICATIONS_ENABLED_KEY = "updateNotificationsEnabled";
    private static final String STACK_LIMIT_PRESETS_VISIBLE_KEY = "stackLimitPresetsVisible";
    private static final String CUSTOM_STACK_LIMIT_PRESETS_KEY = "customStackLimitPresets";
    private static final String LAST_NOTIFIED_RELEASE_KEY_PREFIX = "lastNotifiedReleaseVersion.";
    private static final String SELECTED_ITEM_COUNT_COLOR_KEY = "selectedItemCountColor";
    private static final String DURABILITY_WARNING_SUPPRESSED_KEY = "durabilityWarningSuppressed";
    private static final NumberFormat NUMBER_FORMAT = NumberFormat.getIntegerInstance(Locale.US);
    private static final ConfigValues LOADED_CONFIG = loadConfig();
    private static final StackRuleFiles RULE_FILES = new StackRuleFiles(getConfigPath());
    private static volatile long localRulesRevision;
    private static boolean reloadFailed;
    private static final StackRuleSession SESSION = new StackRuleSession(LOADED_CONFIG.rules());
    private static int stackLimit = LOADED_CONFIG.rules().stackLimit();
    private static DisplayMode displayMode = LOADED_CONFIG.displayMode();
    private static CountFont slotCountFont = LOADED_CONFIG.slotCountFont();
    private static CountFont selectedItemCountFont = LOADED_CONFIG.selectedItemCountFont();
    private static CountFont tooltipCountFont = LOADED_CONFIG.tooltipCountFont();
    private static FontPriority fontPriority = LOADED_CONFIG.fontPriority();
    private static boolean uniformSlotCountHeight = LOADED_CONFIG.uniformSlotCountHeight();
    private static SelectedItemCountMode selectedItemCountMode = LOADED_CONFIG.selectedItemCountMode();
    private static SelectedItemCountPosition selectedItemCountPosition = LOADED_CONFIG.selectedItemCountPosition();
    private static int selectedItemCountColorRgb = LOADED_CONFIG.selectedItemCountColorRgb();
    private static boolean durabilityWarningSuppressed = LOADED_CONFIG.durabilityWarningSuppressed();
    private static boolean updateNotificationsEnabled = LOADED_CONFIG.updateNotificationsEnabled();
    private static boolean stackLimitPresetsVisible = LOADED_CONFIG.stackLimitPresetsVisible();
    private static final List<Integer> customStackLimitPresets = new ArrayList<>(LOADED_CONFIG.customStackLimitPresets());
    private static final Map<String, Integer> itemStackLimits = new LinkedHashMap<>(LOADED_CONFIG.rules().itemStackLimits());
    private static final Map<String, Integer> stackVariantLimits = new LinkedHashMap<>(LOADED_CONFIG.rules().stackVariantLimits());
    private static final Set<String> forcedStackableItems = new LinkedHashSet<>(LOADED_CONFIG.rules().forcedStackableItems());
    private static final Set<String> forbiddenStackableItems = new LinkedHashSet<>(LOADED_CONFIG.rules().forbiddenStackableItems());
    private static final Map<String, String> lastNotifiedReleaseVersions = new LinkedHashMap<>(LOADED_CONFIG.lastNotifiedReleaseVersions());

    public enum DisplayMode {
        COMPACT("compact"),
        PLUS_99("99plus");

        private final String serializedName;

        DisplayMode(String serializedName) {
            this.serializedName = serializedName;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public DisplayMode next() {
            return this == COMPACT ? PLUS_99 : COMPACT;
        }

        public static DisplayMode fromSerializedName(String value) {
            for (DisplayMode mode : values()) {
                if (mode.serializedName.equals(value)) {
                    return mode;
                }
            }
            return COMPACT;
        }
    }

    public enum CountFont {
        DEFAULT("default"),
        JETBRAINS_MONO_EXTRA_BOLD("jetbrainsMonoExtraBold"),
        ROBOTO_CONDENSED_BLACK("robotoCondensedBlack"),
        BUNGEE("bungee"),
        BLACK_OPS_ONE("blackOpsOne"),
        LILITA_ONE("lilitaOne"),
        PRESS_START_2P("pressStart2p"),
        CUSTOM("custom");

        private final String serializedName;

        CountFont(String serializedName) {
            this.serializedName = serializedName;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public CountFont next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static CountFont fromSerializedName(String value) {
            for (CountFont font : values()) {
                if (font.serializedName.equals(value)) {
                    return font;
                }
            }
            return DEFAULT;
        }
    }

    public enum FontPriority {
        LOW("low"),
        HIGH("high");

        private final String serializedName;

        FontPriority(String serializedName) {
            this.serializedName = serializedName;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public FontPriority next() {
            return this == LOW ? HIGH : LOW;
        }

        public static FontPriority fromSerializedName(String value) {
            for (FontPriority priority : values()) {
                if (priority.serializedName.equals(value)) {
                    return priority;
                }
            }
            return LOW;
        }
    }

    public enum SelectedItemCountMode {
        OFF("off"),
        ON_SWITCH("onSwitch"),
        ALWAYS("always");

        private final String serializedName;

        SelectedItemCountMode(String serializedName) {
            this.serializedName = serializedName;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public SelectedItemCountMode next() {
            return switch (this) {
                case OFF -> ON_SWITCH;
                case ON_SWITCH -> ALWAYS;
                case ALWAYS -> OFF;
            };
        }

        public boolean appendsCountToItemName() {
            return this != OFF;
        }

        public boolean keepsVisible() {
            return this == ALWAYS;
        }

        public static SelectedItemCountMode fromSerializedName(String value) {
            for (SelectedItemCountMode mode : values()) {
                if (mode.serializedName.equals(value)) {
                    return mode;
                }
            }
            return ON_SWITCH;
        }
    }

    public enum SelectedItemCountPosition {
        BESIDE("beside"),
        BELOW("below");

        private final String serializedName;

        SelectedItemCountPosition(String serializedName) {
            this.serializedName = serializedName;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public SelectedItemCountPosition next() {
            return this == BESIDE ? BELOW : BESIDE;
        }

        public boolean isBelow() {
            return this == BELOW;
        }

        public static SelectedItemCountPosition fromSerializedName(String value) {
            for (SelectedItemCountPosition position : values()) {
                if (position.serializedName.equals(value)) {
                    return position;
                }
            }
            return BESIDE;
        }
    }

    public static int getStackLimit() {
        StackRules rules = SESSION.active();
        return rules == null ? SESSION.local().stackLimit() : rules.stackLimit();
    }

    public static String exportStackRules() {
        return SESSION.local().encode();
    }

    public static String pollStackRulesUpdate() {
        StackRules update = SESSION.pollBroadcast();
        return update == null ? null : update.encode();
    }

    public static void applyServerStackRules(String serializedRules) {
        SESSION.acceptServerRules(StackRules.decode(serializedRules));
    }

    public static boolean areServerRulesActive() {
        return SESSION.isRemote() && areStackRulesEnabled();
    }

    public static boolean isRemoteSession() {
        return SESSION.isRemote();
    }

    public static void beginRemoteSession() {
        SESSION.beginRemoteSession();
    }

    public static void endRemoteSession() {
        SESSION.endRemoteSession();
    }

    public static boolean areStackRulesEnabled() {
        return SESSION.active() != null;
    }

    public static synchronized void setStackLimit(int value) {
        if (!SESSION.isRemote() && stackLimit != clampStackLimit(value)) {
            stackLimit = clampStackLimit(value);
            publishLocalRules();
        }
    }

    public static DisplayMode getDisplayMode() {
        return displayMode;
    }

    public static CountFont getSlotCountFont() {
        return slotCountFont;
    }

    public static CountFont getSelectedItemCountFont() {
        return selectedItemCountFont;
    }

    public static CountFont getTooltipCountFont() {
        return tooltipCountFont;
    }

    public static FontPriority getFontPriority() {
        return fontPriority;
    }

    public static boolean isUniformSlotCountHeight() {
        return uniformSlotCountHeight;
    }

    public static void setSlotCountFont(CountFont font) {
        slotCountFont = font;
    }

    public static void saveCountFonts(CountFont slotFont, CountFont selectedItemFont, CountFont tooltipFont,
                                      FontPriority priority, boolean uniformHeight) {
        slotCountFont = slotFont;
        selectedItemCountFont = selectedItemFont;
        tooltipCountFont = tooltipFont;
        fontPriority = priority;
        uniformSlotCountHeight = uniformHeight;
        saveConfig();
    }

    public static void setDisplayMode(DisplayMode mode) {
        displayMode = mode;
    }

    public static SelectedItemCountMode getSelectedItemCountMode() {
        return selectedItemCountMode;
    }

    public static void setSelectedItemCountMode(SelectedItemCountMode mode) {
        selectedItemCountMode = mode;
    }

    public static SelectedItemCountPosition getSelectedItemCountPosition() {
        return SelectedItemCountPosition.BELOW;
    }

    public static void setSelectedItemCountPosition(SelectedItemCountPosition position) {
        selectedItemCountPosition = position;
    }

    public static int getSelectedItemCountColorRgb() {
        return selectedItemCountColorRgb;
    }

    public static void setSelectedItemCountColorRgb(int colorRgb) {
        selectedItemCountColorRgb = colorRgb & 0xFFFFFF;
    }

    public static boolean isDurabilityWarningSuppressed() {
        return durabilityWarningSuppressed;
    }

    public static void setDurabilityWarningSuppressed(boolean suppressed) {
        durabilityWarningSuppressed = suppressed;
        saveConfig();
    }


    public static boolean isUpdateNotificationsEnabled() {
        return updateNotificationsEnabled;
    }

    public static void setUpdateNotificationsEnabled(boolean enabled) {
        updateNotificationsEnabled = enabled;
    }

    public static boolean areStackLimitPresetsVisible() {
        return stackLimitPresetsVisible;
    }

    public static void setStackLimitPresetsVisible(boolean visible) {
        stackLimitPresetsVisible = visible;
    }

    public static synchronized List<Integer> getCustomStackLimitPresets() {
        return List.copyOf(customStackLimitPresets);
    }

    public static synchronized boolean addCustomStackLimitPreset(int value) {
        int clampedValue = clampStackLimit(value);
        if (customStackLimitPresets.contains(clampedValue)) {
            return false;
        }
        if (customStackLimitPresets.size() >= MAX_CUSTOM_STACK_LIMIT_PRESETS) {
            return false;
        }

        customStackLimitPresets.add(clampedValue);
        SESSION.requestBroadcast();
        saveConfig();
        return true;
    }

    public static synchronized boolean removeCustomStackLimitPreset(int value) {
        int clampedValue = clampStackLimit(value);
        if (!customStackLimitPresets.remove(Integer.valueOf(clampedValue))) {
            return false;
        }
        SESSION.requestBroadcast();

        saveConfig();
        return true;
    }

    public static String getLastNotifiedReleaseVersion(String gameVersion) {
        return lastNotifiedReleaseVersions.getOrDefault(gameVersion, "");
    }

    public static void setLastNotifiedReleaseVersion(String gameVersion, String releaseVersion) {
        if (gameVersion == null || gameVersion.isBlank()) {
            return;
        }

        if (releaseVersion == null || releaseVersion.isBlank()) {
            lastNotifiedReleaseVersions.remove(gameVersion);
        } else {
            lastNotifiedReleaseVersions.put(gameVersion, releaseVersion);
        }
        saveConfig();
    }

    public static synchronized void saveSettings(int stackLimitValue, DisplayMode displayModeValue, SelectedItemCountMode selectedItemCountModeValue,
                                    SelectedItemCountPosition selectedItemCountPositionValue,
                                    int selectedItemCountColorRgbValue,
                                    boolean updateNotificationsEnabledValue) {
        setStackLimit(stackLimitValue);
        setDisplayMode(displayModeValue);
        setSelectedItemCountMode(selectedItemCountModeValue);
        setSelectedItemCountPosition(selectedItemCountPositionValue);
        setSelectedItemCountColorRgb(selectedItemCountColorRgbValue);
        setUpdateNotificationsEnabled(updateNotificationsEnabledValue);
        saveConfig();
    }

    public static void saveStackLimitPresetsVisible(boolean visible) {
        setStackLimitPresetsVisible(visible);
        saveConfig();
    }

    public static synchronized void saveItemStackLimit(Item item, int value) {
        if (SESSION.isRemote()) {
            return;
        }
        applyItemStackLimit(item, clampStackLimit(value));
        saveStackRules();
    }

    public static synchronized void saveItemStackLimit(ItemStack stack, int value) {
        if (SESSION.isRemote()) {
            return;
        }
        applyItemStackLimit(stack, clampStackLimit(value));
        saveStackRules();
    }

    public static synchronized void saveItemStackLimits(Collection<Item> items, int value) {
        if (SESSION.isRemote()) {
            return;
        }
        int clampedValue = clampStackLimit(value);
        for (Item item : items) {
            applyItemStackLimit(item, clampedValue);
        }
        saveStackRules();
    }

    public static synchronized void saveStackVariantLimits(Collection<ItemStack> stacks, int value) {
        if (SESSION.isRemote()) {
            return;
        }
        int clampedValue = clampStackLimit(value);
        for (ItemStack stack : stacks) {
            if (clampedValue == getDefaultStackLimit(stack, stackLimit)) {
                removeItemStackLimit(stack);
                continue;
            }
            applyItemStackLimit(stack, clampedValue);
        }
        saveStackRules();
    }

    /** 設定を持たない状態での、このアイテムの既定スタック数を返します。 */
    public static int getDefaultStackLimit(ItemStack stack, int defaultStackLimit) {
        return stack.isDamageableItem() ? 1 : clampStackLimit(defaultStackLimit);
    }

    /** アイテム単位の明示的なスタック禁止を保存します。 */
    public static synchronized void setItemStackingForbidden(Item item, boolean forbidden) {
        if (SESSION.isRemote()) {
            return;
        }
        String itemId = getItemId(item);
        if (forbidden) {
            forbiddenStackableItems.add(itemId);
        } else {
            forbiddenStackableItems.remove(itemId);
        }
        saveStackRules();
    }

    public static synchronized void removeItemStackLimit(Item item) {
        if (SESSION.isRemote()) {
            return;
        }
        String itemId = getItemId(item);
        itemStackLimits.remove(itemId);
        removeStackVariantLimits(itemId);
        forcedStackableItems.remove(itemId);
        forbiddenStackableItems.remove(itemId);
        saveStackRules();
    }

    public static synchronized void removeItemStackLimit(ItemStack stack) {
        if (SESSION.isRemote()) {
            return;
        }
        String stackVariantKey = getStackVariantKey(stack);
        if (stackVariantKey == null) {
            removeItemStackLimit(stack.getItem());
            return;
        }

        stackVariantLimits.remove(stackVariantKey);
        forbiddenStackableItems.remove(getItemId(stack.getItem()));
        saveStackRules();
    }

    public static synchronized void removeItemStackLimits(Collection<Item> items) {
        if (SESSION.isRemote()) {
            return;
        }
        for (Item item : items) {
            String itemId = getItemId(item);
            itemStackLimits.remove(itemId);
            removeStackVariantLimits(itemId);
            forcedStackableItems.remove(itemId);
            forbiddenStackableItems.remove(itemId);
        }
        saveStackRules();
    }

    public static synchronized void removeStackVariantLimits(Collection<ItemStack> stacks) {
        if (SESSION.isRemote()) {
            return;
        }
        for (ItemStack stack : stacks) {
            String stackVariantKey = getStackVariantKey(stack);
            if (stackVariantKey == null) {
                String itemId = getItemId(stack.getItem());
                itemStackLimits.remove(itemId);
                removeStackVariantLimits(itemId);
                forcedStackableItems.remove(itemId);
                forbiddenStackableItems.remove(itemId);
            } else {
                stackVariantLimits.remove(stackVariantKey);
            }
        }
        saveStackRules();
    }

    /** 個別設定（アイテム・バリアント・禁止）の有無を一覧絞り込み用に返します。 */
    public static boolean hasConfiguredStackLimit(ItemStack stack) {
        StackRules rules = SESSION.active();
        if (rules == null || stack.isEmpty()) {
            return false;
        }
        String itemId = getItemId(stack.getItem());
        String stackVariantKey = getStackVariantKey(stack);
        return rules.forbiddenStackableItems().contains(itemId)
                || (stackVariantKey != null && rules.stackVariantLimits().containsKey(stackVariantKey))
                || rules.itemStackLimits().containsKey(itemId);
    }

    public static boolean isItemStackingForbidden(Item item) {
        StackRules rules = SESSION.active();
        return rules != null && rules.forbiddenStackableItems().contains(getItemId(item));
    }

    private static void applyItemStackLimit(Item item, int clampedValue) {
        String itemId = getItemId(item);
        if (clampedValue > 1) {
            forcedStackableItems.add(itemId);
        } else {
            forcedStackableItems.remove(itemId);
        }

        itemStackLimits.put(itemId, clampedValue);
    }

    private static void applyItemStackLimit(ItemStack stack, int clampedValue) {
        if (stack.isEmpty()) {
            return;
        }

        String stackVariantKey = getStackVariantKey(stack);
        if (stackVariantKey == null) {
            applyItemStackLimit(stack.getItem(), clampedValue);
            return;
        }

        stackVariantLimits.put(stackVariantKey, clampedValue);
    }

    public static int clampStackLimit(int value) {
        return StackRules.clamp(value);
    }

    public static String formatStackLimit(int value) {
        return NUMBER_FORMAT.format(value);
    }

    public static int getAdjustedStackLimit(int originalLimit) {
        StackRules rules = SESSION.active();
        return rules == null || originalLimit <= 1 ? originalLimit : rules.stackLimit();
    }

    public static int getAdjustedStackLimit(Item item, int originalLimit) {
        StackRules rules = SESSION.active();
        return rules == null ? originalLimit : itemLimit(rules, item, originalLimit);
    }

    private static int itemLimit(StackRules rules, Item item, int originalLimit) {
        String id = getItemId(item);
        if (rules.forbiddenStackableItems().contains(id)) {
            return 1;
        }
        Integer limit = rules.itemStackLimits().get(id);
        if (limit != null) {
            return limit;
        }
        if (originalLimit <= 1 && !rules.forcedStackableItems().contains(id) && new ItemStack(item).isDamageableItem()) {
            return originalLimit;
        }
        return rules.stackLimit();
    }

    public static int getAdjustedStackLimit(ItemStack stack, int originalLimit) {
        StackRules rules = SESSION.active();
        int adjusted = rules == null ? originalLimit : safeLimit(rules, stack, originalLimit);
        return StackLimitMath.effectiveStackLimit(rules != null, originalLimit, adjusted, stack.getCount());
    }

    public static int getSafeStackCountLimit(ItemStack stack) {
        return getSafeStackCountLimit(stack, stack.getMaxStackSize());
    }

    public static int getSafeStackCountLimit(ItemStack stack, int originalLimit) {
        StackRules rules = SESSION.active();
        return rules == null ? originalLimit : safeLimit(rules, stack, originalLimit);
    }

    private static int safeLimit(StackRules rules, ItemStack stack, int originalLimit) {
        if (stack.isEmpty()) {
            return originalLimit;
        }
        String variant = getStackVariantKey(stack);
        if (variant == null) {
            return clampStackLimit(itemLimit(rules, stack.getItem(), originalLimit));
        }
        String id = getItemId(stack.getItem());
        Integer variantLimit = rules.stackVariantLimits().get(variant);
        if (variantLimit != null) {
            return variantLimit;
        }
        Integer itemLimit = rules.itemStackLimits().get(id);
        if (itemLimit != null) {
            return itemLimit;
        }
        if (rules.forbiddenStackableItems().contains(id)) {
            return 1;
        }
        return stack.isDamageableItem() ? originalLimit : rules.stackLimit();
    }

    public static ItemStack clampStackCount(ItemStack stack) {
        if (stack.isEmpty() || !areStackRulesEnabled()) {
            return stack;
        }

        int safeLimit = getSafeStackCountLimit(stack);
        if (stack.getCount() <= safeLimit) {
            return stack;
        }

        ItemStack clampedStack = stack.copy();
        clampedStack.setCount(safeLimit);
        return clampedStack;
    }

    static void createConfigIfMissing() {
        if (Files.notExists(getConfigPath())) {
            saveConfig(StandardOpenOption.CREATE_NEW);
        }
    }

    public static synchronized boolean applyServerEdits(net.minecraft.server.MinecraftServer server,
            net.minecraft.server.level.ServerPlayer sender, List<StackRuleEdit> edits) throws IOException {
        if (!server.getPlayerList().isOp(sender.nameAndId())) {
            return false;
        }
        if (SESSION.isRemote()) {
            throw new IllegalStateException("Cannot edit remote rules locally");
        }
        StackRules current = SESSION.local();
        var result = StackRuleEdit.apply(current, customStackLimitPresets, edits,
                id -> BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(id)));
        if (result.rules().encode().length() > 1_000_000) {
            throw new IllegalArgumentException("Rules too large to sync");
        }
        RULE_FILES.saveEdited(new StackRuleEdit.Result(current, List.copyOf(customStackLimitPresets)), result);
        reloadStackRules();
        return true;
    }

    static synchronized void reloadStackRules() throws IOException {
        var settings = RULE_FILES.reloadSettings();
        if (settings.rules().equals(SESSION.local()) && settings.presets().equals(customStackLimitPresets)) {
            return;
        }
        if (settings.rules().encode().length() > 1_000_000) {
            throw new IllegalArgumentException("Rules too large to sync");
        }
        customStackLimitPresets.clear();
        customStackLimitPresets.addAll(settings.presets());
        replaceLocalRules(settings.rules());
        SESSION.requestBroadcast();
        localRulesRevision++;
    }

    public static long localRulesRevision() {
        return localRulesRevision;
    }

    public static synchronized void checkForRuleChanges() {
        if (SESSION.isRemote()) return;
        try {
            if (RULE_FILES.readyForReload()) {
                reloadStackRules();
                reloadFailed = false;
            }
        } catch (IOException | IllegalArgumentException e) {
            if (!reloadFailed) {
                StackPlus.LOGGER.warn("StackPlus 設定を再読み込みできないため、現在の設定を維持します。", e);
            }
            reloadFailed = true;
        }
    }

    static synchronized void exportItemRules() throws IOException {
        new StackRuleFiles(getConfigPath()).exportItems(SESSION.local());
    }

    static synchronized StackRuleFiles.Preview previewItemRules() throws IOException {
        return new StackRuleFiles(getConfigPath()).previewItems(SESSION.local());
    }

    static synchronized boolean importItemRules(StackRuleFiles.Preview preview) throws IOException {
        if (!new StackRuleFiles(getConfigPath()).importItems(SESSION.local(), preview)) {
            return false;
        }
        replaceLocalRules(preview.after());
        return true;
    }

    private static void replaceLocalRules(StackRules next) {
        stackLimit = next.stackLimit();
        itemStackLimits.clear();
        itemStackLimits.putAll(next.itemStackLimits());
        stackVariantLimits.clear();
        stackVariantLimits.putAll(next.stackVariantLimits());
        forcedStackableItems.clear();
        forcedStackableItems.addAll(next.forcedStackableItems());
        forbiddenStackableItems.clear();
        forbiddenStackableItems.addAll(next.forbiddenStackableItems());
        SESSION.updateLocal(next);
    }

    private static void publishLocalRules() {
        SESSION.updateLocal(new StackRules(stackLimit, itemStackLimits, stackVariantLimits,
                forcedStackableItems, forbiddenStackableItems));
    }

    private static void saveStackRules() {
        publishLocalRules();
        saveConfig();
    }

    private static synchronized void saveConfig(StandardOpenOption... options) {
        Properties properties = SESSION.local().properties();
        properties.setProperty(DISPLAY_MODE_KEY, displayMode.getSerializedName());
        properties.setProperty(SLOT_COUNT_FONT_KEY, slotCountFont.getSerializedName());
        properties.setProperty(SELECTED_ITEM_COUNT_FONT_KEY, selectedItemCountFont.getSerializedName());
        properties.setProperty(TOOLTIP_COUNT_FONT_KEY, tooltipCountFont.getSerializedName());
        properties.setProperty(FONT_PRIORITY_KEY, fontPriority.getSerializedName());
        properties.setProperty(UNIFORM_SLOT_COUNT_HEIGHT_KEY, String.valueOf(uniformSlotCountHeight));
        properties.setProperty(SELECTED_ITEM_COUNT_MODE_KEY, selectedItemCountMode.getSerializedName());
        properties.setProperty(SELECTED_ITEM_COUNT_POSITION_KEY, selectedItemCountPosition.getSerializedName());
        properties.setProperty(SELECTED_ITEM_COUNT_COLOR_KEY, String.format(Locale.ROOT, "%06X", selectedItemCountColorRgb));
        properties.setProperty(DURABILITY_WARNING_SUPPRESSED_KEY, String.valueOf(durabilityWarningSuppressed));
        properties.setProperty(UPDATE_NOTIFICATIONS_ENABLED_KEY, String.valueOf(updateNotificationsEnabled));
        properties.setProperty(STACK_LIMIT_PRESETS_VISIBLE_KEY, String.valueOf(stackLimitPresetsVisible));
        properties.setProperty(CUSTOM_STACK_LIMIT_PRESETS_KEY, serializeCustomStackLimitPresets());
        lastNotifiedReleaseVersions.forEach((gameVersion, releaseVersion) ->
                properties.setProperty(LAST_NOTIFIED_RELEASE_KEY_PREFIX + gameVersion, releaseVersion));

        Path configPath = getConfigPath();
        try {
            Files.createDirectories(configPath.getParent());
            try (OutputStream output = Files.newOutputStream(configPath, options)) {
                properties.store(output, "StackPlus configuration");
            }
        } catch (IOException exception) {
            StackPlus.LOGGER.warn("StackPlus 設定ファイルの保存に失敗しました: {}", configPath, exception);
        }
    }

    /** 耐久品やバニラ固有ルールで自然にスタックできないアイテムを判定します。 */
    public static boolean isNaturallyUnstackable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();

        if (getItemId(item).endsWith("_bed")
                || item instanceof BoatItem
                || item instanceof MinecartItem
                || item == Items.ENCHANTED_BOOK
                || item == Items.SADDLE
                || item == Items.TOTEM_OF_UNDYING
                || item == Items.GOAT_HORN) {
            return true;
        }

        DataComponentMap components = stack.getComponents();

        if (components.has(DataComponents.POTION_CONTENTS) && item != Items.TIPPED_ARROW) {
            return true;
        }

        if (components.has(DataComponents.BUCKET_ENTITY_DATA)
                || item == Items.BUCKET
                || item == Items.LAVA_BUCKET
                || item == Items.WATER_BUCKET
                || item == Items.MILK_BUCKET
                || item == Items.POWDER_SNOW_BUCKET) {
            return true;
        }

        if (components.has(DataComponents.JUKEBOX_PLAYABLE)
                || components.has(DataComponents.PROVIDES_BANNER_PATTERNS)) {
            return true;
        }

        var useRemainder = components.get(DataComponents.USE_REMAINDER);
        if (useRemainder != null && useRemainder.convertInto().item().value() == Items.BOWL) {
            return true;
        }

        return false;
    }

    private static String getItemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static String editKey(ItemStack stack, boolean wholeItem) {
        String variant = wholeItem ? null : getStackVariantKey(stack);
        return variant == null ? getItemId(stack.getItem()) : variant;
    }

    private static String getStackVariantKey(ItemStack stack) {
        try {
            String itemId = getItemId(stack.getItem());
            String defaultComponents = new ItemStack(stack.getItem()).getComponents().toString();
            String stackComponents = stack.getComponents().toString();
            if (defaultComponents.equals(stackComponents)) {
                return null;
            }

            String encodedComponents = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(stackComponents.getBytes(StandardCharsets.UTF_8));
            return itemId + "#" + encodedComponents;
        } catch (RuntimeException exception) {
            // タイトル画面ではアイテムコンポーネントが未初期化のため、アイテム単位として扱います。
            return null;
        }
    }

    private static void removeStackVariantLimits(String itemId) {
        stackVariantLimits.keySet().removeIf(stackVariantKey -> stackVariantKey.startsWith(itemId + "#"));
    }

    private static ConfigValues loadConfig() {
        Path configPath = getConfigPath();
        if (!Files.exists(configPath)) {
            return defaultConfigValues();
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
            StackRules loadedRules = StackRules.load(properties);
            DisplayMode loadedDisplayMode = DisplayMode.fromSerializedName(properties.getProperty(DISPLAY_MODE_KEY, DisplayMode.COMPACT.getSerializedName()));
            CountFont loadedSlotCountFont = CountFont.fromSerializedName(properties.getProperty(SLOT_COUNT_FONT_KEY, CountFont.DEFAULT.getSerializedName()));
            CountFont loadedSelectedItemCountFont = CountFont.fromSerializedName(properties.getProperty(SELECTED_ITEM_COUNT_FONT_KEY, CountFont.DEFAULT.getSerializedName()));
            CountFont loadedTooltipCountFont = CountFont.fromSerializedName(properties.getProperty(TOOLTIP_COUNT_FONT_KEY, CountFont.DEFAULT.getSerializedName()));
            FontPriority loadedFontPriority = FontPriority.fromSerializedName(properties.getProperty(FONT_PRIORITY_KEY, FontPriority.LOW.getSerializedName()));
            boolean loadedUniformSlotCountHeight = Boolean.parseBoolean(properties.getProperty(UNIFORM_SLOT_COUNT_HEIGHT_KEY, "true"));
            SelectedItemCountMode loadedSelectedItemCountMode = loadSelectedItemCountMode(properties);
            SelectedItemCountPosition loadedSelectedItemCountPosition = SelectedItemCountPosition.fromSerializedName(properties.getProperty(SELECTED_ITEM_COUNT_POSITION_KEY, SelectedItemCountPosition.BESIDE.getSerializedName()));
            int loadedSelectedItemCountColorRgb = loadSelectedItemCountColorRgb(properties);
            boolean loadedDurabilityWarningSuppressed = Boolean.parseBoolean(properties.getProperty(DURABILITY_WARNING_SUPPRESSED_KEY, "false"));
            boolean loadedUpdateNotificationsEnabled = Boolean.parseBoolean(properties.getProperty(UPDATE_NOTIFICATIONS_ENABLED_KEY, "true"));
            boolean loadedStackLimitPresetsVisible = Boolean.parseBoolean(properties.getProperty(STACK_LIMIT_PRESETS_VISIBLE_KEY, "true"));
            return new ConfigValues(loadedRules, loadedDisplayMode, loadedSlotCountFont, loadedSelectedItemCountFont, loadedTooltipCountFont, loadedFontPriority, loadedUniformSlotCountHeight,
                    loadedSelectedItemCountMode, loadedSelectedItemCountPosition, loadedSelectedItemCountColorRgb,
                    loadedDurabilityWarningSuppressed, loadedUpdateNotificationsEnabled, loadedStackLimitPresetsVisible, loadCustomStackLimitPresets(properties),
                    loadLastNotifiedReleaseVersions(properties));
        } catch (IOException | NumberFormatException exception) {
            StackPlus.LOGGER.warn("StackPlus 設定ファイルの読み込みに失敗しました。既定値を使用します: {}", configPath, exception);
            backupBrokenConfig(configPath);
            return defaultConfigValues();
        }
    }

    private static SelectedItemCountMode loadSelectedItemCountMode(Properties properties) {
        String savedMode = properties.getProperty(SELECTED_ITEM_COUNT_MODE_KEY);
        if (savedMode != null) {
            return SelectedItemCountMode.fromSerializedName(savedMode);
        }

        boolean legacyAlwaysVisible = Boolean.parseBoolean(properties.getProperty(SELECTED_ITEM_COUNT_ALWAYS_VISIBLE_KEY, "false"));
        return legacyAlwaysVisible ? SelectedItemCountMode.ALWAYS : SelectedItemCountMode.ON_SWITCH;
    }

    private static int loadSelectedItemCountColorRgb(Properties properties) {
        String storedColor = properties.getProperty(SELECTED_ITEM_COUNT_COLOR_KEY, "white").strip();
        return switch (storedColor) {
            case "white" -> 0xFFFFFF;
            case "yellow" -> 0xFFFF55;
            case "aqua" -> 0x55FFFF;
            case "green" -> 0x55FF55;
            case "light_purple" -> 0xFF55FF;
            default -> {
                try {
                    yield Integer.parseInt(storedColor.replace("#", ""), 16) & 0xFFFFFF;
                } catch (NumberFormatException exception) {
                    yield 0xFFFFFF;
                }
            }
        };
    }

    private static List<Integer> loadCustomStackLimitPresets(Properties properties) {
        String savedPresets = properties.getProperty(CUSTOM_STACK_LIMIT_PRESETS_KEY, "");
        if (savedPresets.isBlank()) {
            return List.of();
        }

        List<Integer> loadedPresets = new ArrayList<>();
        for (String savedPreset : savedPresets.split(",")) {
            String trimmedPreset = savedPreset.trim();
            if (trimmedPreset.isEmpty()) {
                continue;
            }

            try {
                int preset = clampStackLimit(Integer.parseInt(trimmedPreset));
                if (!loadedPresets.contains(preset)) {
                    loadedPresets.add(preset);
                    if (loadedPresets.size() >= MAX_CUSTOM_STACK_LIMIT_PRESETS) {
                        break;
                    }
                }
            } catch (NumberFormatException exception) {
                StackPlus.LOGGER.warn("StackPlus 設定の自作プリセットをスキップしました: {}", trimmedPreset);
            }
        }
        return loadedPresets;
    }

    private static String serializeCustomStackLimitPresets() {
        return StackRuleFiles.serializePresets(customStackLimitPresets);
    }

    private static Map<String, String> loadLastNotifiedReleaseVersions(Properties properties) {
        Map<String, String> loadedVersions = new LinkedHashMap<>();
        for (String propertyName : properties.stringPropertyNames()) {
            if (!propertyName.startsWith(LAST_NOTIFIED_RELEASE_KEY_PREFIX)) {
                continue;
            }

            String gameVersion = propertyName.substring(LAST_NOTIFIED_RELEASE_KEY_PREFIX.length());
            String releaseVersion = properties.getProperty(propertyName, "").strip();
            if (!gameVersion.isBlank() && !releaseVersion.isBlank()) {
                loadedVersions.put(gameVersion, releaseVersion);
            }
        }
        return loadedVersions;
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE_NAME);
    }

    private static ConfigValues defaultConfigValues() {
        return new ConfigValues(StackRules.load(new Properties()), DisplayMode.COMPACT, CountFont.DEFAULT, CountFont.DEFAULT, CountFont.DEFAULT, FontPriority.LOW, true, SelectedItemCountMode.ON_SWITCH,
                SelectedItemCountPosition.BESIDE, 0xFFFFFF, false, true, true, List.of(), Map.of());
    }

    private static void backupBrokenConfig(Path configPath) {
        if (!Files.exists(configPath)) {
            return;
        }

        Path backupPath = configPath.resolveSibling(CONFIG_FILE_NAME + ".broken");
        if (Files.exists(backupPath)) {
            backupPath = configPath.resolveSibling(CONFIG_FILE_NAME + "." + System.currentTimeMillis() + ".broken");
        }

        try {
            Files.move(configPath, backupPath);
            StackPlus.LOGGER.warn("StackPlus の壊れた設定ファイルを退避しました: {}", backupPath);
        } catch (IOException backupException) {
            StackPlus.LOGGER.warn("StackPlus の壊れた設定ファイル退避に失敗しました: {}", configPath, backupException);
        }
    }

    private record ConfigValues(StackRules rules, DisplayMode displayMode, CountFont slotCountFont,
                                CountFont selectedItemCountFont, CountFont tooltipCountFont, FontPriority fontPriority,
                                boolean uniformSlotCountHeight,
                                SelectedItemCountMode selectedItemCountMode,
                                SelectedItemCountPosition selectedItemCountPosition, int selectedItemCountColorRgb,
                                boolean durabilityWarningSuppressed,
                                boolean updateNotificationsEnabled, boolean stackLimitPresetsVisible,
                                List<Integer> customStackLimitPresets,
                                Map<String, String> lastNotifiedReleaseVersions) {
    }
}

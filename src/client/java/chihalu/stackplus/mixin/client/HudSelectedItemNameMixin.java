package chihalu.stackplus.mixin.client;

import chihalu.stackplus.StackCountFormatter;
import chihalu.stackplus.StackLimitConfig;
import chihalu.stackplus.client.StackPlusFontSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ホットバー選択時に表示されるアイテム名の下へ、正確なスタック数を追加します。
 */
@Mixin(Hud.class)
public class HudSelectedItemNameMixin {
    private static final int STACKPLUS_SELECTED_ITEM_NAME_TICKS = 40;
    // 体力や経験値、プレイヤー位置表示バーより上に、アイテム名と個数の2行を確保する。
    private static final int STACKPLUS_COUNT_BOTTOM = 48;
    private static final int STACKPLUS_LINE_HEIGHT = 11;

    @Shadow
    private ItemStack lastToolHighlight;

    @Shadow
    private int toolHighlightTimer;

    private ItemStack stackplus$lastSelectedStack = ItemStack.EMPTY;

    @Inject(method = "extractSelectedItemName", at = @At("HEAD"))
    private void stackplus$keepSelectedItemCountVisible(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {

        StackLimitConfig.SelectedItemCountMode selectedItemCountMode = StackLimitConfig.getSelectedItemCountMode();
        if (!selectedItemCountMode.appendsCountToItemName()) {
            stackplus$lastSelectedStack = ItemStack.EMPTY;
            return;
        }

        if (lastToolHighlight.isEmpty()) {
            stackplus$lastSelectedStack = ItemStack.EMPTY;
            return;
        }

        boolean changedSelectedStack = !ItemStack.isSameItemSameComponents(lastToolHighlight, stackplus$lastSelectedStack);
        stackplus$lastSelectedStack = lastToolHighlight;

        if (changedSelectedStack && lastToolHighlight.getCount() > 1) {
            toolHighlightTimer = Math.max(toolHighlightTimer, STACKPLUS_SELECTED_ITEM_NAME_TICKS);
            return;
        }

    }

    @ModifyArg(method = "extractSelectedItemName",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"),
            index = 3)
    private int stackplus$makeRoomForCount(int y) {
        if (stackplus$lastSelectedStack.getCount() <= 1) {
            return y;
        }
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return Math.min(y, height - STACKPLUS_COUNT_BOTTOM - STACKPLUS_LINE_HEIGHT);
    }

    @Inject(method = "extractSelectedItemName", at = @At("TAIL"))
    private void stackplus$renderPersistentItemCount(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
        StackLimitConfig.SelectedItemCountMode mode = StackLimitConfig.getSelectedItemCountMode();
        ItemStack selectedStack = stackplus$lastSelectedStack;
        if (!mode.appendsCountToItemName()
                || selectedStack.isEmpty()
                || selectedStack.getCount() <= 1
                || (toolHighlightTimer <= 0 && !mode.keepsVisible())) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        int screenWidth = graphics.guiWidth();
        int y = graphics.guiHeight() - STACKPLUS_COUNT_BOTTOM;

        int alpha = mode.keepsVisible() ? 255 : (toolHighlightTimer > 15 ? 255 : toolHighlightTimer * 17);
        if (alpha < 0) alpha = 0;
        int color = (alpha << 24) | StackLimitConfig.getSelectedItemCountColorRgb();
        Component countText = StackPlusFontSupport.apply(
                Component.literal("x" + StackCountFormatter.formatExact(selectedStack.getCount())),
                StackLimitConfig.getSelectedItemCountFont());
        graphics.centeredText(client.font, countText, screenWidth / 2, y, color);
    }
}

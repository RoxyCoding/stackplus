package chihalu.stackplus.network;

import chihalu.stackplus.StackLimitConfig;
import chihalu.stackplus.StackPlusCommands;
import chihalu.stackplus.StackRuleEdit;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class StackRulesClientNetworking {
    private static boolean operator;
    private static List<Integer> serverPresets = List.of();
    private static long revision;

    public static long revision() {
        return revision + StackLimitConfig.localRulesRevision();
    }

    public static boolean locked() {
        if (StackLimitConfig.isRemoteSession()) {
            return !operator || !StackLimitConfig.areStackRulesEnabled()
                    || !ClientPlayNetworking.canSend(StackRulesNetworking.EDIT);
        }
        var client = Minecraft.getInstance();
        var host = client.getSingleplayerServer();
        return host != null && client.player != null && !StackPlusCommands.canManage(host, client.player.nameAndId());
    }

    public static List<Integer> presets() {
        return StackLimitConfig.isRemoteSession() ? serverPresets : StackLimitConfig.getCustomStackLimitPresets();
    }

    public static void send(List<StackRuleEdit> edits) {
        if (!StackLimitConfig.isRemoteSession() || locked() || edits.isEmpty()) {
            return;
        }
        if (edits.size() > 512 || edits.stream().mapToLong(e -> e.key().length() + 24L).sum() > 30_000) {
            Minecraft.getInstance().player.sendSystemMessage(Component.translatableWithFallback(
                    "stackplus.edit.large", "Too many changes. Select fewer items."));
            return;
        }
        ClientPlayNetworking.send(new StackRulesNetworking.EditPayload(List.copyOf(edits)));
    }

    public static void register() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            if (!client.hasSingleplayerServer()) {
                operator = false;
                StackLimitConfig.beginRemoteSession();
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(StackRulesNetworking.TYPE, (payload, context) -> {
            if (StackLimitConfig.isRemoteSession() && !context.client().hasSingleplayerServer()) {
                StackLimitConfig.applyServerStackRules(payload.rules());
                operator = payload.operator();
                serverPresets = List.copyOf(payload.presets());
                revision++;
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            operator = false;
            serverPresets = List.of();
            revision++;
            StackLimitConfig.endRemoteSession();
        });
    }

    private StackRulesClientNetworking() {
    }
}

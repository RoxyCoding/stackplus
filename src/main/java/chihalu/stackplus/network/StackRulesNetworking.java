package chihalu.stackplus.network;

import chihalu.stackplus.StackLimitConfig;
import chihalu.stackplus.StackPlus;
import chihalu.stackplus.StackPlusCommands;
import chihalu.stackplus.StackRuleEdit;
import java.io.IOException;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.modprotocol.v1.ModProtocolIds;
import net.fabricmc.fabric.api.modprotocol.v1.RemoteModVersionLookup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class StackRulesNetworking {
    // 旧サーバーが旧チャンネルの対応有無で参加を判定するため、互換性のない版では使い回さない。
    public static final CustomPacketPayload.Type<StackRulesPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(StackPlus.MOD_ID, "stack_rules_v3"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StackRulesPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.stringUtf8(1_048_576), StackRulesPayload::rules,
                    ByteBufCodecs.BOOL, StackRulesPayload::operator,
                    ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(4)), StackRulesPayload::presets, StackRulesPayload::new);
    public static final CustomPacketPayload.Type<EditPayload> EDIT =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(StackPlus.MOD_ID, "edit_rules"));
    private static final StreamCodec<RegistryFriendlyByteBuf, StackRuleEdit> CHANGE = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16).map(StackRuleEdit.Action::valueOf, StackRuleEdit.Action::name), StackRuleEdit::action,
            ByteBufCodecs.stringUtf8(30_000), StackRuleEdit::key,
            ByteBufCodecs.VAR_INT, StackRuleEdit::value, StackRuleEdit::new);

    public record EditPayload(List<StackRuleEdit> changes) implements CustomPacketPayload {
        public Type<EditPayload> type() {
            return EDIT;
        }
    }

    private static void sync(ServerPlayer player, boolean op, String rules) {
        ServerPlayNetworking.send(player, new StackRulesPayload(rules, op, StackLimitConfig.getCustomStackLimitPresets()));
    }

    public static void registerServer() {
        String version = FabricLoader.getInstance().getModContainer(StackPlus.MOD_ID).orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
        Identifier protocol = ModProtocolIds.mod(StackPlus.MOD_ID);
        // Fabric のバージョン交換が完了してから、ワールドに入る前にサーバーでも照合する。
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (handler.getOwner().equals(server.getSingleplayerProfile())) {
                return;
            }
            String clientVersion = RemoteModVersionLookup.getRemoteVersion(handler, protocol);
            if (!version.equals(clientVersion)) {
                String message = "This server requires StackPlus " + version + ".";
                if (clientVersion != null) {
                    message += " Your client has StackPlus " + clientVersion + ".";
                }
                handler.disconnect(Component.literal(message));
            }
        });
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EDIT,
                CHANGE.apply(ByteBufCodecs.list(512)).map(EditPayload::new, EditPayload::changes));
        var permissions = new WeakHashMap<ServerPlayer, Boolean>();
        ServerPlayNetworking.registerGlobalReceiver(EDIT, (payload, context) -> {
            var player = context.player();
            try {
                if (!StackLimitConfig.applyServerEdits(context.server(), player, payload.changes())) {
                    player.sendSystemMessage(Component.translatableWithFallback("stackplus.edit.denied", "Operator permission required."));
                    return;
                }
                // ホストの一時停止中は END_SERVER_TICK が来ないため、保存完了の通知より先に同期する。
                String rules = StackLimitConfig.pollStackRulesUpdate();
                if (rules == null) {
                    sync(player, true, StackLimitConfig.exportStackRules());
                } else {
                    broadcast(context.server(), permissions, rules);
                }
                player.sendSystemMessage(Component.translatableWithFallback("stackplus.edit.saved", "Server settings saved."));
            } catch (IOException | IllegalArgumentException e) {
                StackPlus.LOGGER.warn("Could not save StackPlus server settings", e);
                player.sendSystemMessage(Component.translatableWithFallback("stackplus.edit.failed",
                        "Server settings were not saved. Check the server log."));
                sync(player, true, StackLimitConfig.exportStackRules());
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler.player, TYPE)) {
                handler.disconnect(Component.literal("Incompatible StackPlus build. Download the latest " + version + " JAR on both the server and client."));
                return;
            }
            boolean op = StackPlusCommands.canManage(server, handler.player.nameAndId());
            permissions.put(handler.player, op);
            sync(handler.player, op, StackLimitConfig.exportStackRules());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 == 0) {
                StackLimitConfig.checkForRuleChanges();
            }
            String rules = StackLimitConfig.pollStackRulesUpdate();
            if (rules == null && server.getTickCount() % 10 != 0) {
                return;
            }
            broadcast(server, permissions, rules);
        });
    }

    private static void broadcast(net.minecraft.server.MinecraftServer server,
                                  java.util.Map<ServerPlayer, Boolean> permissions, String rules) {
        for (var player : PlayerLookup.all(server)) {
            boolean op = StackPlusCommands.canManage(server, player.nameAndId());
            Boolean previous = permissions.put(player, op);
            if (previous != null && previous != op) {
                server.getCommands().sendCommands(player);
            }
            if ((rules != null || previous == null || previous != op) && ServerPlayNetworking.canSend(player, TYPE)) {
                sync(player, op, rules == null ? StackLimitConfig.exportStackRules() : rules);
            }
        }
    }

    public record StackRulesPayload(String rules, boolean operator, List<Integer> presets) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private StackRulesNetworking() {
    }
}

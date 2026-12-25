package chihalu.stackplus.network;

import chihalu.stackplus.StackLimitConfig;
import chihalu.stackplus.StackPlus;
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
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(StackPlus.MOD_ID, "stack_rules_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StackRulesPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.stringUtf8(1_048_576), StackRulesPayload::rules, StackRulesPayload::new);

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
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler.player, TYPE)) {
                handler.disconnect(Component.literal("This server requires StackPlus " + version + "."));
                return;
            }
            ServerPlayNetworking.send(handler.player, new StackRulesPayload(StackLimitConfig.exportStackRules()));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            String rules = StackLimitConfig.pollStackRulesUpdate();
            if (rules == null) {
                return;
            }
            StackRulesPayload payload = new StackRulesPayload(rules);
            for (var player : PlayerLookup.all(server)) {
                if (ServerPlayNetworking.canSend(player, TYPE)) {
                    ServerPlayNetworking.send(player, payload);
                }
            }
        });
    }

    public record StackRulesPayload(String rules) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private StackRulesNetworking() {
    }
}

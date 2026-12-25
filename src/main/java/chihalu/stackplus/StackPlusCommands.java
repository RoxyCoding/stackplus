package chihalu.stackplus;

import java.io.IOException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public final class StackPlusCommands {
    private StackPlusCommands() {
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) -> {
            var imports = new StackRuleImportCommand();
            dispatcher.register(Commands.literal("stackplus")
                    .then(Commands.literal("info").executes(context -> info(context.getSource())))
                    .then(Commands.literal("reload").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                            .executes(context -> run(context.getSource(), StackLimitConfig::reloadStackRules,
                                    "reload", "StackPlus reloaded the stack limit and item rules.")))
                    .then(Commands.literal("export").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                            .executes(context -> run(context.getSource(), StackLimitConfig::exportItemRules,
                                    "export", "Saved item rules to config/stackplus/item-rules.properties.")))
                    .then(Commands.literal("import").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                            .executes(context -> imports.preview(context.getSource(), 1))
                            .then(Commands.argument("page", IntegerArgument.integer(1))
                                    .executes(context -> imports.preview(context.getSource(), IntegerArgument.getInteger(context, "page"))))
                            .then(Commands.literal("confirm").executes(context -> imports.confirm(context.getSource()))))
                    .then(Commands.literal("issue").then(Commands.literal("report").executes(context -> {
                        context.getSource().sendFailure(Component.literal("Run /stackplus issue report in your game client."));
                        return 0;
                    }))));
        });
    }

    private static boolean canManage(PermissionContext context) {
        CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
        if (source == null || source.getServer() == null) {
            return false;
        }
        var server = source.getServer();
        var player = source.getPlayer();
        if (player == null) {
            return server.isDedicatedServer() && source.getEntity() == null
                    && source.permissions().hasPermission(Permissions.COMMANDS_ADMIN);
        }
        return canManage(server, player.nameAndId());
    }

    public static boolean canManage(net.minecraft.server.MinecraftServer server,
                                    net.minecraft.server.players.NameAndId player) {
        return isMultiplayer(server) ? server.getPlayerList().isOp(player) : server.isSingleplayerOwner(player);
    }

    private static boolean isMultiplayer(net.minecraft.server.MinecraftServer server) {
        // ローカル接続など、LAN 公開フラグが立たない場合でも参加者がいれば OP を必須にする。
        return server.isDedicatedServer() || server.isPublished() || server.getPlayerList().getPlayerCount() > 1;
    }

    private static int info(CommandSourceStack source) {
        var server = source.getServer();
        Component origin = server.isDedicatedServer()
                ? Component.translatableWithFallback("command.stackplus.server", "Dedicated server")
                : isMultiplayer(server) ? Component.translatableWithFallback("command.stackplus.lan", "LAN host")
                : Component.translatableWithFallback("command.stackplus.local", "Singleplayer");
        int limit = StackLimitConfig.getStackLimit();
        source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus.info",
                "StackPlus | %s | Default stack limit %s", origin, StackLimitConfig.formatStackLimit(limit)), false);
        return limit;
    }

    private static int run(CommandSourceStack source, Operation operation, String key, String fallback) {
        try {
            operation.execute();
            source.sendSuccess(() -> Component.translatableWithFallback("command.stackplus." + key, fallback), false);
            return 1;
        } catch (IOException | IllegalArgumentException exception) {
            return failed(source, key, exception);
        }
    }

    static int failed(CommandSourceStack source, String key, Exception exception) {
        StackPlus.LOGGER.warn("StackPlus /stackplus {} failed", key, exception);
        source.sendFailure(Component.translatableWithFallback("command.stackplus.failed",
                "StackPlus could not apply the command. Check the file and the server log."));
        return 0;
    }

    @FunctionalInterface
    private interface Operation {
        void execute() throws IOException;
    }
}

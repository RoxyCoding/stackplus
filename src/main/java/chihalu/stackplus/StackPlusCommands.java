package chihalu.stackplus;

import java.io.IOException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

final class StackPlusCommands {
    private StackPlusCommands() {
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(Commands.literal("stackplus")
                        .then(Commands.literal("info").executes(context -> info(context.getSource())))
                        .then(Commands.literal("reload").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                                .executes(context -> run(context.getSource(), StackLimitConfig::reloadStackRules,
                                        "reload", "StackPlus reloaded the stack limit and item rules.")))
                        .then(Commands.literal("export").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                                .executes(context -> run(context.getSource(), StackLimitConfig::exportItemRules,
                                        "export", "Saved item rules to config/stackplus/item-rules.properties.")))
                        .then(Commands.literal("import").requires(PermissionPredicates.custom(StackPlusCommands::canManage, false))
                                .executes(context -> run(context.getSource(), StackLimitConfig::importItemRules,
                                        "import", "Imported item rules. Previous rules are in config/stackplus/item-rules.previous.properties.")))
                        .then(Commands.literal("issue").then(Commands.literal("report").executes(context -> {
                            context.getSource().sendFailure(Component.literal("Run /stackplus issue report in your game client."));
                            return 0;
                        })))));
    }

    private static boolean canManage(PermissionContext context) {
        CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
        if (source == null || source.getServer() == null) {
            return false;
        }
        if (source.getServer().isDedicatedServer()) {
            return source.permissions().hasPermission(Permissions.COMMANDS_ADMIN);
        }
        var player = source.getPlayer();
        return player != null && source.getServer().isSingleplayerOwner(player.nameAndId());
    }

    private static int info(CommandSourceStack source) {
        var server = source.getServer();
        Component origin = server.isDedicatedServer()
                ? Component.translatableWithFallback("command.stackplus.server", "Dedicated server")
                : server.isPublished() ? Component.translatableWithFallback("command.stackplus.lan", "LAN host")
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
            StackPlus.LOGGER.warn("StackPlus /stackplus {} failed", key, exception);
            source.sendFailure(Component.translatableWithFallback("command.stackplus.failed",
                    "StackPlus could not apply the command. Check the file and the server log."));
            return 0;
        }
    }

    @FunctionalInterface
    private interface Operation {
        void execute() throws IOException;
    }
}

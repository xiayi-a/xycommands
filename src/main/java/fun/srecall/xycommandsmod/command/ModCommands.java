package fun.srecall.xycommandsmod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.srecall.xycommandsmod.capability.CapabilityHandler;
import fun.srecall.xycommandsmod.capability.IPlayerData;
import fun.srecall.xycommandsmod.config.ModConfig;
import fun.srecall.xycommandsmod.manager.TpaManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class ModCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("xy")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal("XYToolMod 命令列表: zs, sethome, home, back, tp, tpa, pvp"), false);
                    return 1;
                });

        registerSuicideCommand(command);
        registerHomeCommands(command);
        registerBackCommand(command);
        registerTeleportCommands(command);
        registerTpaCommands(command);
        registerPvpCommand(command);

        dispatcher.register(command);
    }

    private static void registerSuicideCommand(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("zs").executes(ModCommands::executeSuicide));
    }

    private static void registerHomeCommands(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("sethome").executes(ModCommands::executeSetHome));
        builder.then(Commands.literal("home").executes(ModCommands::executeHome));
    }

    private static void registerBackCommand(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("back").executes(ModCommands::executeBack));
    }

    private static void registerTeleportCommands(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("tp")
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ModCommands::executeTeleportToPlayer))
                .then(Commands.argument("pos", Vec3Argument.vec3())
                        .executes(ModCommands::executeTeleportToPos))
        );
    }

    private static void registerTpaCommands(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("tpa")
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ModCommands::executeTpaRequest)));
        builder.then(Commands.literal("tpaccept")
                .then(Commands.argument("requester", EntityArgument.player())
                        .executes(context -> handleTpaResponse(context, true))));
        builder.then(Commands.literal("tpdeny")
                .then(Commands.argument("requester", EntityArgument.player())
                        .executes(context -> handleTpaResponse(context, false))));
    }

    private static void registerPvpCommand(LiteralArgumentBuilder<CommandSourceStack> builder) {
        builder.then(Commands.literal("pvp").executes(ModCommands::executePvpToggle));
    }

    private static void saveBackLocation(ServerPlayer player) {
        player.getCapability(CapabilityHandler.PLAYER_DATA).ifPresent(data -> {
            data.setBack(player.blockPosition(), player.level().dimension());
        });
    }

    private static int executeSetHome(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "sethome", ModConfig.SETHOME_CONFIG, (player, data) -> {
            BlockPos playerPos = player.blockPosition();
            ResourceKey<Level> dimension = player.level().dimension();
            data.setHome(playerPos, dimension);
            context.getSource().sendSuccess(() -> Component.literal("家已设置在: " + playerPos.toShortString()), false);
            return 1;
        });
    }

    private static int executeHome(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "home", ModConfig.HOME_CONFIG, (player, data) -> {
            AtomicInteger result = new AtomicInteger(0);
            data.getHomePos().ifPresentOrElse(pos -> {
                ResourceKey<Level> dim = data.getHomeDimension().orElse(Level.OVERWORLD);
                ServerLevel targetLevel = player.server.getLevel(dim);
                if (targetLevel != null) {
                    saveBackLocation(player);
                    player.teleportTo(targetLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
                    context.getSource().sendSuccess(() -> Component.literal("已传送回家"), false);
                    result.set(1);
                } else {
                    context.getSource().sendFailure(Component.literal("无法找到家的维度"));
                }
            }, () -> context.getSource().sendFailure(Component.literal("你还没有设置家")));
            return result.get();
        });
    }

    private static int executeBack(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "back", ModConfig.BACK_CONFIG, (player, data) -> {
            AtomicInteger result = new AtomicInteger(0);
            data.getBackPos().ifPresentOrElse(pos -> {
                ResourceKey<Level> dim = data.getBackDimension().orElse(Level.OVERWORLD);
                ServerLevel targetLevel = player.server.getLevel(dim);
                if (targetLevel != null) {
                    player.teleportTo(targetLevel, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
                    data.clearBack();
                    context.getSource().sendSuccess(() -> Component.literal("已返回上一地点"), false);
                    result.set(1);
                } else {
                    context.getSource().sendFailure(Component.literal("无法找到返回的维度"));
                }
            }, () -> context.getSource().sendFailure(Component.literal("没有可以返回的地点")));
            return result.get();
        });
    }

    private static int executeSuicide(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "zs", ModConfig.ZS_CONFIG, (player, data) -> {
            player.kill();
            context.getSource().sendSuccess(() -> Component.literal("死喽！"), false);
            return 1;
        });
    }

    private static int executeTeleportToPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "tp", ModConfig.TP_CONFIG, (player, data) -> {
            ServerPlayer target = EntityArgument.getPlayer(context, "target");
            saveBackLocation(player);
            player.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
            context.getSource().sendSuccess(() -> Component.literal("已将你传送到 " + target.getName().getString()), true);
            return 1;
        });
    }

    private static int executeTeleportToPos(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "tp", ModConfig.TP_CONFIG, (player, data) -> {
            if (!ModConfig.TP_CONFIG.enableTpToPos.get()) {
                context.getSource().sendFailure(Component.literal("通过坐标传送的功能已被禁用。"));
                return 0;
            }
            Vec3 pos = Vec3Argument.getCoordinates(context, "pos").getPosition(context.getSource());
            saveBackLocation(player);
            player.teleportTo(player.serverLevel(), pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
            context.getSource().sendSuccess(() -> Component.literal(String.format("已将你传送到 %.2f, %.2f, %.2f", pos.x, pos.y, pos.z)), true);
            return 1;
        });
    }

    private static int executePvpToggle(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "pvp", ModConfig.PVP_CONFIG, (player, data) -> {
            boolean newStatus = !data.isPvpEnabled();
            data.setPvpEnabled(newStatus);
            context.getSource().sendSuccess(() -> Component.literal("PVP 已" + (newStatus ? "开启" : "关闭") + "。"), false);
            return 1;
        });
    }

    private static int executeTpaRequest(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return handleCommand(context, "tpa", ModConfig.TPA_CONFIG, (requester, data) -> {
            ServerPlayer target = EntityArgument.getPlayer(context, "target");

            if (requester.getUUID().equals(target.getUUID())) {
                context.getSource().sendFailure(Component.literal("你不能向自己发送传送请求。"));
                return 0;
            }

            if (!TpaManager.addRequest(requester, target)) {
                context.getSource().sendFailure(Component.literal("该玩家已有一个待处理的传送请求。"));
                return 0;
            }

            requester.sendSystemMessage(Component.literal("已向 ").append(target.getDisplayName()).append(" 发送传送请求，请等待 " + TpaManager.REQUEST_TIMEOUT_SECONDS + " 秒。"));

            MutableComponent message = Component.literal("玩家 ").append(requester.getDisplayName()).append(" 想传送到你的身边 ");
            Component acceptButton = Component.literal("[同意]")
                    .withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xy tpaccept " + requester.getGameProfile().getName())));
            Component denyButton = Component.literal("[拒绝]")
                    .withStyle(Style.EMPTY.withColor(ChatFormatting.RED)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xy tpdeny " + requester.getGameProfile().getName())));
            target.sendSystemMessage(message.append(acceptButton).append(" ").append(denyButton));

            return 1;
        });
    }

    private static int handleTpaResponse(CommandContext<CommandSourceStack> context, boolean accepted) throws CommandSyntaxException {
        ServerPlayer target = context.getSource().getPlayerOrException();
        ServerPlayer requester = EntityArgument.getPlayer(context, "requester");
        UUID requesterUuidInManager = TpaManager.getRequester(target.getUUID());

        if (!requester.getUUID().equals(requesterUuidInManager)) {
            target.sendSystemMessage(Component.literal("该传送请求已失效或不存在。").withStyle(ChatFormatting.RED));
            return 0;
        }

        TpaManager.removeRequest(target.getUUID());

        if (accepted) {
            saveBackLocation(requester);
            requester.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
            target.sendSystemMessage(Component.literal("你已接受 ").append(requester.getDisplayName()).append(" 的传送请求。"));
            requester.sendSystemMessage(Component.literal("").append(target.getDisplayName()).append(" 已接受你的传送请求。"));
        } else {
            target.sendSystemMessage(Component.literal("你已拒绝 ").append(requester.getDisplayName()).append(" 的传送请求。"));
            requester.sendSystemMessage(Component.literal("").append(target.getDisplayName()).append(" 已拒绝你的传送请求。").withStyle(ChatFormatting.RED));
        }
        return 1;
    }

    @FunctionalInterface
    private interface CommandLogic {
        int run(ServerPlayer player, IPlayerData data) throws CommandSyntaxException;
    }

    private static int handleCommand(CommandContext<CommandSourceStack> context, String commandName, ModConfig.CommandConfig config, CommandLogic logic) throws CommandSyntaxException {
        if (!config.enabled.get()) {
            context.getSource().sendFailure(Component.literal("该命令已被禁用。"));
            return 0;
        }

        ServerPlayer player = context.getSource().getPlayerOrException();
        return player.getCapability(CapabilityHandler.PLAYER_DATA).map(data -> {
            long lastUsed = data.getCommandCooldown(commandName);
            long currentTime = System.currentTimeMillis();
            long cooldownMillis = config.cooldown.get() * 1000L;

            if (currentTime - lastUsed < cooldownMillis) {
                long timeLeft = (lastUsed + cooldownMillis - currentTime) / 1000;
                context.getSource().sendFailure(Component.literal("命令冷却中，请等待 " + timeLeft + " 秒。"));
                return 0;
            }

            try {
                int result = logic.run(player, data);
                if (result == 1 && cooldownMillis > 0) {
                    data.setCommandCooldown(commandName, currentTime);
                }
                return result;
            } catch (CommandSyntaxException e) {
                context.getSource().sendFailure(Component.literal("命令语法错误: " + e.getMessage()));
                return 0;
            }
        }).orElseGet(() -> {
            context.getSource().sendFailure(Component.literal("无法获取玩家数据。"));
            return 0;
        });
    }
}

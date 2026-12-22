package com.mochiv2.command;

import com.mochiv2.item.MochiItems;
import com.mochiv2.skill.MochiState;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * /mochi give [người chơi]   - đưa Trái Mochi
 * /mochi clear [người chơi]  - xóa năng lực
 * /mochi reset [người chơi]  - reset hồi chiêu / thanh né để test nhanh
 */
public final class MochiCommands {
    private MochiCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("mochi")
                        .requires(MochiCommands::canUse)
                        .then(action("give", MochiCommands::give))
                        .then(action("clear", MochiCommands::clear))
                        .then(action("reset", MochiCommands::reset))));
    }

    private interface Action {
        int run(ServerCommandSource source, Collection<ServerPlayerEntity> targets);
    }

    /** Dựng nhánh "tên lệnh" + "[targets]" (bỏ trống = chính mình). */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<ServerCommandSource> action(String name, Action action) {
        return CommandManager.literal(name)
                .executes(ctx -> action.run(ctx.getSource(), List.of(ctx.getSource().getPlayerOrThrow())))
                .then(CommandManager.argument("targets", EntityArgumentType.players())
                        .executes(ctx -> action.run(ctx.getSource(), EntityArgumentType.getPlayers(ctx, "targets"))));
    }

    /**
     * Quyền dùng lệnh: console/command block, hoặc người chơi đang ở Creative (muốn vào Creative phải có quyền OP).
     * Cố ý gom vào một hàm: API kiểm tra quyền đổi nhiều ở 1.21.11, bạn có thể thay bằng kiểm tra OP riêng ở đây.
     */
    private static boolean canUse(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        return player == null || player.isCreative();
    }

    private static int give(ServerCommandSource source, Collection<ServerPlayerEntity> targets) {
        for (ServerPlayerEntity target : targets) {
            target.getInventory().offerOrDrop(new ItemStack(MochiItems.AWAKENED_DOUGH_FRUIT));
        }
        source.sendFeedback(() -> Text.translatable("commands.mochi.give.success", targets.size()), true);
        return targets.size();
    }

    private static int clear(ServerCommandSource source, Collection<ServerPlayerEntity> targets) {
        for (ServerPlayerEntity target : targets) {
            MochiState.get(target).setActive(target, false);
        }
        source.sendFeedback(() -> Text.translatable("commands.mochi.clear.success", targets.size()), true);
        return targets.size();
    }

    private static int reset(ServerCommandSource source, Collection<ServerPlayerEntity> targets) {
        for (ServerPlayerEntity target : targets) {
            MochiState.get(target).resetRuntime();
        }
        source.sendFeedback(() -> Text.translatable("commands.mochi.reset.success", targets.size()), true);
        return targets.size();
    }
}

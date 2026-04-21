package com.ove.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

public class BucketSoundCommand {
    
    // 音效状态：true表示使用COW_MILK，false表示使用BUCKET_FILL
    private static boolean useCowMilkSound = false;
    
    // 自动补全提供器
    private static final SuggestionProvider<CommandSourceStack> SUGGESTIONS = 
        (context, builder) -> SharedSuggestionProvider.suggest(new String[]{"nnup", "xxdown"}, builder);
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ove")
            .then(Commands.literal("bucketby")
                .then(Commands.argument("sound", StringArgumentType.string())
                    .suggests(SUGGESTIONS)
                    .executes(context -> {
                        String soundArg = StringArgumentType.getString(context, "sound");
                        return execute(context.getSource(), soundArg);
                    })
                )
            )
        );
    }
    
    private static int execute(CommandSourceStack source, String soundArg) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("只有玩家可以使用此命令"));
            return 0;
        }
        
        if (soundArg.equalsIgnoreCase("nnup")) {
            useCowMilkSound = true;
            player.displayClientMessage(Component.literal("§a行动修改成功"), true);
            return 1;
        } else if (soundArg.equalsIgnoreCase("xxdown")) {
            useCowMilkSound = false;
            player.displayClientMessage(Component.literal("§a行动修改成功"), true);
            return 1;
        } else {
            source.sendFailure(Component.literal("参数错误！请使用 nnup 或 xxdown"));
            return 0;
        }
    }
    
    public static boolean shouldUseCowMilkSound() {
        return useCowMilkSound;
    }
}
package com.ove;

import com.ove.enchantment.ModEnchantments;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InstantKillHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("Ove-InstantKill");

    private static int getInstantKillLevel(Player player, ItemStack stack) {
        var holder = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ModEnchantments.INSTANT_KILL);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    public static void register() {
        LOGGER.info("注册毙命附魔事件处理器...");

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) {
                return InteractionResult.PASS;
            }

            ItemStack heldItem = player.getItemInHand(hand);

            int instantKillLevel = getInstantKillLevel(player, heldItem);

            if (instantKillLevel > 0) {
                if (entity instanceof Player targetPlayer) {
                    LOGGER.info("毙命附魔触发 - 玩家: {}, 目标: {}",
                            player.getName().getString(), targetPlayer.getName().getString());

                    targetPlayer.hurt(targetPlayer.damageSources().playerAttack(player), Float.MAX_VALUE);

                    if (targetPlayer.isDeadOrDying()) {
                        String weaponName = "武器";
                        if (heldItem.getItem() == Items.STICK) {
                            weaponName = "木棍";
                        } else if (heldItem.getItem() == Items.END_ROD) {
                            weaponName = "末地烛";
                        } else if (heldItem.getItem() == Items.BLAZE_ROD) {
                            weaponName = "烈焰棒";
                        }
                        if (player instanceof ServerPlayer serverPlayer) {
                            serverPlayer.level().getServer().getPlayerList().broadcastSystemMessage(
                                    Component.literal(targetPlayer.getName().getString() + "被" +
                                            player.getName().getString() + "的" + weaponName + "戳死了~"),
                                    false
                            );
                        }
                    }

                    LOGGER.info("毙命附魔生效，目标已被一击必杀");
                    return InteractionResult.SUCCESS;
                }
            }

            return InteractionResult.PASS;
        });

        LOGGER.info("毙命附魔事件处理器注册完成");
        registerEndRodAttackHandler();
    }

    private static void registerEndRodAttackHandler() {
        LOGGER.info("注册普通末地烛攻击事件处理器...");

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) {
                return InteractionResult.PASS;
            }

            ItemStack heldItem = player.getItemInHand(hand);

            if (heldItem.getItem() == Items.END_ROD) {
                int instantKillLevel = getInstantKillLevel(player, heldItem);

                if (instantKillLevel == 0 && entity instanceof Player targetPlayer) {
                    LOGGER.info("普通末地烛攻击玩家 - 攻击者: {}, 目标: {}",
                            player.getName().getString(), targetPlayer.getName().getString());

                    targetPlayer.hurt(targetPlayer.damageSources().playerAttack(player), 2.0f);

                    if (targetPlayer.isDeadOrDying()) {
                        if (player instanceof ServerPlayer serverPlayer) {
                            serverPlayer.level().getServer().getPlayerList().broadcastSystemMessage(
                                    Component.literal(targetPlayer.getName().getString() + "被" +
                                            player.getName().getString() + "的末地烛戳死了~"),
                                    false
                            );
                        }
                        LOGGER.info("普通末地烛击杀玩家，显示自定义死亡消息");
                    }

                    return InteractionResult.SUCCESS;
                }
            }

            return InteractionResult.PASS;
        });

        LOGGER.info("普通末地烛攻击事件处理器注册完成");
    }
}
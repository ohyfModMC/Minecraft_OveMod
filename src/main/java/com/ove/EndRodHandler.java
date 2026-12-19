package com.ove;

import com.ove.command.BucketSoundCommand;
import com.ove.enchantment.ModEnchantments;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;



public class EndRodHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger("Ove-EndRod");
    private static final int COOLDOWN_TICKS = 10;

    private static int getInstantKillLevel(ServerPlayer player, ItemStack stack) {
        var holder = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ModEnchantments.INSTANT_KILL);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    private static DamageSource instantKillDamage(ServerPlayer player) {
        var holder = player.level().registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(ModEnchantments.INSTANT_KILL_DAMAGE);
        return new DamageSource(holder, player);
    }

    public static void register() {
        LOGGER.info("注册末地烛事件处理器...");

        UseItemCallback.EVENT.register((player, world, hand) -> {
            try {
                if (world.isClientSide()) {
                    return InteractionResult.PASS;
                }

                ItemStack heldItem = player.getItemInHand(hand);

                if (heldItem.getItem() == Items.BUCKET && player.isShiftKeyDown()) {
                    ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
                    boolean hasLeggings = !leggings.isEmpty();
                    if (hasLeggings) {
                        player.displayClientMessage(Component.literal("§d怎么穿着裤子呢"), true);
                        return InteractionResult.PASS;
                    }
                    LOGGER.info("铁桶Shift+右键 - 直接获得牛奶桶");

                    if (player instanceof ServerPlayer serverPlayer) {
                        int count = heldItem.getCount();

                        if (count > 1) {
                            if (!serverPlayer.isCreative()) {
                                heldItem.shrink(1);
                            }

                            ItemStack milkBucket = new ItemStack(Items.MILK_BUCKET, 1);

                            if (!player.getInventory().add(milkBucket)) {
                                player.drop(milkBucket, false);
                                LOGGER.info("牛奶桶已掉落（背包满）");
                            }
                        } else {
                            if (!serverPlayer.isCreative()) {
                                serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.MILK_BUCKET), 2);
                                player.setItemInHand(hand, new ItemStack(Items.MILK_BUCKET, 1));
                            } else {
                                if (!player.getInventory().add(new ItemStack(Items.MILK_BUCKET, 1))) {
                                    player.drop(new ItemStack(Items.MILK_BUCKET, 1), false);
                                }
                            }
                        }

                        world.playSound(
                                null,
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                BucketSoundCommand.shouldUseCowMilkSound() ? SoundEvents.COW_MILK : SoundEvents.BUCKET_FILL,
                                SoundSource.PLAYERS,
                                1.0f,
                                1.0f
                        );

                        serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));

                        LOGGER.info("铁桶转换完成");
                        return InteractionResult.SUCCESS;
                    }
                }

                if (heldItem.getItem() != Items.END_ROD) {
                    return InteractionResult.PASS;
                }

                if (player instanceof ServerPlayer serverPlayer) {
                    if (serverPlayer.getCooldowns().isOnCooldown(new ItemStack(Items.END_ROD))) {
                        return InteractionResult.PASS;
                    }

                    if (!player.isShiftKeyDown()) {
                        ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
                        boolean hasLeggings = !leggings.isEmpty();
                        if (hasLeggings) {
                            player.displayClientMessage(Component.literal("§d怎么穿着裤子呢"), true);
                            return InteractionResult.PASS;
                        }
                        LOGGER.info("右键使用末地烛 - 触发事件, 当前数量: {}", heldItem.getCount());

                        world.playSound(
                                null,
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                SoundEvents.HONEY_BLOCK_BREAK,
                                SoundSource.BLOCKS,
                                1.0f,
                                1.0f
                        );

                        executeEndRodEffect(serverPlayer, hand, heldItem);
                        serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.END_ROD), COOLDOWN_TICKS);

                        return InteractionResult.SUCCESS;
                    }
                }

                return InteractionResult.PASS;

            } catch (Exception e) {
                LOGGER.error("UseItemCallback处理出错", e);
                return InteractionResult.PASS;
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            try {
                if (world.isClientSide()) {
                    return InteractionResult.PASS;
                }

                ItemStack heldItem = player.getItemInHand(hand);
                BlockPos pos = hitResult.getBlockPos();
                BlockState state = world.getBlockState(pos);

                if (heldItem.getItem() == Items.END_ROD && !player.isShiftKeyDown()) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        if (!serverPlayer.getCooldowns().isOnCooldown(new ItemStack(Items.END_ROD))) {
                            ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
                            boolean hasLeggings = !leggings.isEmpty();
                            if (hasLeggings) {
                                player.displayClientMessage(Component.literal("§d怎么穿着裤子呢"), true);
                                return InteractionResult.PASS;
                            }
                            LOGGER.info("手持末地烛点击方块 - 触发事件, 当前数量: {}", heldItem.getCount());

                            world.playSound(
                                    null,
                                    player.getX(),
                                    player.getY(),
                                    player.getZ(),
                                    SoundEvents.HONEY_BLOCK_BREAK,
                                    SoundSource.BLOCKS,
                                    1.0f,
                                    1.0f
                            );

                            executeEndRodEffect(serverPlayer, hand, heldItem);
                            serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.END_ROD), COOLDOWN_TICKS);
                            return InteractionResult.SUCCESS;
                        }
                    }
                }

                if (state.is(Blocks.END_ROD)) {
                    if (player instanceof ServerPlayer serverPlayer && !player.isShiftKeyDown()) {
                        if (!serverPlayer.getCooldowns().isOnCooldown(new ItemStack(Items.END_ROD))) {
                            ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
                            boolean hasLeggings = !leggings.isEmpty();
                            if (hasLeggings) {
                                player.displayClientMessage(Component.literal("§d怎么穿着裤子呢"), true);
                                return InteractionResult.PASS;
                            }
                            LOGGER.info("右键点击已放置末地烛 - 触发事件");
                            world.playSound(
                                    null,
                                    player.getX(),
                                    player.getY(),
                                    player.getZ(),
                                    SoundEvents.HONEY_BLOCK_BREAK,
                                    SoundSource.BLOCKS,
                                    1.0f,
                                    1.0f
                            );
                            executeEndRodEffectWithoutConsume(serverPlayer);
                            serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.END_ROD), COOLDOWN_TICKS);
                            return InteractionResult.SUCCESS;
                        }
                    }
                    return InteractionResult.PASS;
                }

                return InteractionResult.PASS;

            } catch (Exception e) {
                LOGGER.error("UseBlockCallback处理出错", e);
                return InteractionResult.PASS;
            }
        });

        LOGGER.info("末地烛事件处理器注册完成");
        registerBucketHandler();
    }

    private static void registerBucketHandler() {
        LOGGER.info("注册铁桶事件处理器...");

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            try {
                if (world.isClientSide()) {
                    return InteractionResult.PASS;
                }
                ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
                boolean hasLeggings = !leggings.isEmpty();
                if (hasLeggings) {
                    player.displayClientMessage(Component.literal("§d对方怎么穿着裤子呢"), true);
                    return InteractionResult.PASS;
                }

                ItemStack heldItem = player.getItemInHand(hand);

                if (heldItem.getItem() == Items.BUCKET && entity instanceof Player targetPlayer) {
                    if (hand != InteractionHand.MAIN_HAND) {
                        return InteractionResult.PASS;
                    }

                    if (player instanceof ServerPlayer serverPlayer) {
                        if (serverPlayer.getCooldowns().isOnCooldown(new ItemStack(Items.BUCKET))) {
                            LOGGER.info("铁桶右键玩家 - 冷却中，跳过");
                            return InteractionResult.PASS;
                        }

                        serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.BUCKET), 5);

                        LOGGER.info("铁桶右键玩家触发 - 目标: {}, 手持物品数量: {}",
                                targetPlayer.getName().getString(), heldItem.getCount());

                        int count = heldItem.getCount();

                        if (count > 1) {
                            if (!serverPlayer.isCreative()) {
                                heldItem.shrink(1);
                            }

                            ItemStack milkBucket = new ItemStack(Items.MILK_BUCKET, 1);

                            if (!player.getInventory().add(milkBucket)) {
                                player.drop(milkBucket, false);
                                LOGGER.info("牛奶桶已掉落（背包满）");
                            }
                        } else {
                            if (!serverPlayer.isCreative()) {
                                serverPlayer.getCooldowns().addCooldown(new ItemStack(Items.MILK_BUCKET), 2);
                                player.setItemInHand(hand, new ItemStack(Items.MILK_BUCKET, 1));
                            } else {
                                if (!player.getInventory().add(new ItemStack(Items.MILK_BUCKET, 1))) {
                                    player.drop(new ItemStack(Items.MILK_BUCKET, 1), false);
                                }
                            }
                        }

                        world.playSound(
                                null,
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                BucketSoundCommand.shouldUseCowMilkSound() ? SoundEvents.COW_MILK : SoundEvents.BUCKET_FILL,
                                SoundSource.PLAYERS,
                                1.0f,
                                1.0f
                        );

                        world.playSound(
                                null,
                                targetPlayer.getX(),
                                targetPlayer.getY(),
                                targetPlayer.getZ(),
                                BucketSoundCommand.shouldUseCowMilkSound() ? SoundEvents.COW_MILK : SoundEvents.BUCKET_FILL,
                                SoundSource.PLAYERS,
                                1.0f,
                                1.0f
                        );

                        targetPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));

                        if (targetPlayer instanceof ServerPlayer targetServerPlayer) {
                            targetServerPlayer.displayClientMessage(Component.literal(""), true);
                        }

                        return InteractionResult.SUCCESS;
                    }
                }

                return InteractionResult.PASS;

            } catch (Exception e) {
                LOGGER.error("UseEntityCallback处理出错", e);
                return InteractionResult.PASS;
            }
        });

        LOGGER.info("铁桶事件处理器注册完成");
    }

    private static void executeEndRodEffect(ServerPlayer player, InteractionHand hand, ItemStack heldItem) {
        int instantKillLevel = getInstantKillLevel(player, heldItem);

        if (instantKillLevel > 0) {
            LOGGER.info("毙命附魔末地烛触发 - 玩家: {}", player.getName().getString());
            player.displayClientMessage(Component.literal("§d呜嗯♡~进去了~"), true);
            player.hurt(instantKillDamage(player), Float.MAX_VALUE);
            return;
        }

        if (player.getHealth() <= 1.0f) {
            LOGGER.info("残血使用末地烛死亡 - 玩家: {}", player.getName().getString());
            player.displayClientMessage(Component.literal("§d呜嗯♡~进去了~"), true);
            player.hurt(instantKillDamage(player), Float.MAX_VALUE);
            return;
        }

        player.hurt(player.damageSources().magic(), 2.0f);
        player.displayClientMessage(Component.literal("§d呜嗯♡~进去了~"), true);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 4));

        LOGGER.info("末地烛使用 - 数量不变: {}", heldItem.getCount());

        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();

        int slotId = (hand == InteractionHand.MAIN_HAND) ?
                player.getInventory().getSelectedSlot() : 40;
        player.connection.send(new ClientboundContainerSetSlotPacket(
                player.inventoryMenu.containerId,
                player.inventoryMenu.incrementStateId(),
                slotId,
                heldItem.copy()
        ));

        player.inventoryMenu.sendAllDataToRemote();

        LOGGER.info("效果已给予，扣血完成，物品数量保持不变: {}", heldItem.getCount());
    }

    private static void executeEndRodEffectWithoutConsume(ServerPlayer player) {
        player.hurt(player.damageSources().magic(), 2.0f);
        player.displayClientMessage(Component.literal("§d呜嗯♡~进去了~"), true);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 4));
    }
}
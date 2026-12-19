package com.ove.mixin;

import com.ove.enchantment.ModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class PlayerDeathMessageMixin {

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void onPlayerDeath(DamageSource damageSource, CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;

        if (damageSource.getEntity() instanceof Player attacker) {
            ItemStack heldItem = attacker.getMainHandItem();
            if (heldItem.getItem() == Items.END_ROD ||
                    heldItem.getItem() == Items.STICK ||
                    heldItem.getItem() == Items.BLAZE_ROD) {
                var holder = attacker.level().registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(ModEnchantments.INSTANT_KILL);
                int level = EnchantmentHelper.getItemEnchantmentLevel(holder, heldItem);
                ci.cancel();
                return;
            }
        }

        if (damageSource.getEntity() == player) {
            if (damageSource.getMsgId().equals("magic")
                    || damageSource.getMsgId().equals("instant_kill")) {
                ci.cancel();
            }
        }
    }
}
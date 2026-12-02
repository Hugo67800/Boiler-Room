package com.chaudieres.item;

import com.chaudieres.block.PipeBlock;
import com.chaudieres.block.RadiatorBlock;
import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.circuit.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Clé de plombier :
 * - chaudière : clic droit = répare la soupape ; Maj + clic droit = purge manuelle ;
 * - tuyau : ferme / rouvre le côté visé (pour poser des tuyaux côte à côte) ;
 * - radiateur : purge l'air du circuit ;
 * - brûleur : ramonage (voir BurnerBlock).
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND
                ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        ItemStack stack = context.getItemInHand();

        if (state.getBlock() instanceof PipeBlock pipe) {
            if (!level.isClientSide) {
                pipe.toggleSide(level, pos, state, context.getClickLocation(), player);
                level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.getBlock() instanceof RadiatorBlock) {
            if (!level.isClientSide) {
                Network net = Network.scan(level, pos);
                if (net.boiler != null && level.getBlockEntity(net.boiler) instanceof BoilerBlockEntity boiler) {
                    boiler.bleed();
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.8f);
                    player.displayClientMessage(Component.translatable("message.chaudieres.radiator_bled"), true);
                    stack.hurtAndBreak(1, player, slot);
                } else {
                    player.displayClientMessage(Component.translatable("message.chaudieres.not_connected"), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public static void useOnBoiler(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack stack,
                                   BoilerBlockEntity boiler) {
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;

        if (player.isShiftKeyDown()) {
            boiler.purge(level, pos);
            player.displayClientMessage(Component.translatable("message.chaudieres.valve_purged"), true);
            stack.hurtAndBreak(1, player, slot);
        } else if (boiler.repairValve()) {
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.2f);
            player.displayClientMessage(Component.translatable("message.chaudieres.valve_repaired"), true);
            stack.hurtAndBreak(1, player, slot);
        } else {
            player.displayClientMessage(Component.translatable("message.chaudieres.valve_ok"), true);
        }
    }
}

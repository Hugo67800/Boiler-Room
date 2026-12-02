package com.chaudieres.item;

import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.block.entity.RadiatorBlockEntity;
import com.chaudieres.block.entity.ThermostatBlockEntity;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Thermomètre : lit la température d'une chaudière ou d'un radiateur sans ouvrir d'interface. */
public class ThermometerItem extends Item {
    public ThermometerItem(Properties properties) {
        super(properties);
    }

    /** Radiateur : le clic droit arrive jusqu'à l'objet. La chaudière est gérée dans BoilerBlock. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockEntity blockEntity = level.getBlockEntity(pos);

        if (blockEntity instanceof RadiatorBlockEntity radiator) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(Component.translatable("message.chaudieres.thermometer.radiator",
                        Math.round(radiator.getHeat()), radiator.getSetting()), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (blockEntity instanceof ThermostatBlockEntity thermostat) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(Component.translatable("message.chaudieres.thermostat",
                        thermostat.getSetpoint(), String.format(Locale.ROOT, "%.1f", thermostat.getRoomTemp())), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public static void readBoiler(Player player, BoilerBlockEntity boiler) {
        player.displayClientMessage(Component.translatable("message.chaudieres.thermometer.boiler",
                boiler.getTier(), Math.round(boiler.getTemperature()),
                String.format(Locale.ROOT, "%.2f", boiler.getPressure()),
                boiler.getWaterAmount()), true);
    }
}

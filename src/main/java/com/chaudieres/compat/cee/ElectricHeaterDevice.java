package com.chaudieres.compat.cee;

import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.device.SimpleElectricalDevice;
import com.george_vi.electroenergetics.simulation.BridgeCollector;
import com.george_vi.electroenergetics.simulation.SimulationResults;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Côté simulation : une simple résistance entre les deux bornes ; on relève la tension à ses bornes. */
public class ElectricHeaterDevice extends SimpleElectricalDevice {
    private ElectricHeaterBlockEntity be;

    public ElectricHeaterDevice(Level level, BlockPos pos, DevicesSavedData deviceSD, SimulatedDeviceType<?> type) {
        super(level, pos, deviceSD, type);
    }

    @Override
    public void preTick(BridgeCollector bridges) {
        bridges.builder(pos).resistor(0, 1, ElectricHeaterBlockEntity.RESISTANCE);
    }

    @Override
    public void postTick(SimulationResults results) {
        double voltage = results.getVoltageAt(pos, 0, 1);

        if (be == null && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ElectricHeaterBlockEntity found) {
            be = found;
        }
        if (be != null) {
            if (be.isRemoved()) {
                be = null;
            } else {
                be.setVoltage((float) Math.abs(voltage));
            }
        }
    }
}

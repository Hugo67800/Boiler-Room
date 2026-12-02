package com.chaudieres.menu;

import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.block.entity.OutdoorSensorBlockEntity;
import com.chaudieres.registry.ModBlocks;
import com.chaudieres.registry.ModMenus;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Tableau de bord : état d'une chaudière à la fois (boutons pour changer de chaudière et régler la consigne). */
public class SupervisionMenu extends AbstractContainerMenu {
    public static final int COUNT = 30;
    public static final int BUTTON_PREV = 0;
    public static final int BUTTON_NEXT = 1;
    public static final int BUTTON_LOWER = 2;
    public static final int BUTTON_RAISE = 3;

    /** Valeurs transmises au client (chaque valeur voyage sur 16 bits). */
    private static final class SnapshotData implements ContainerData {
        final int[] values = new int[COUNT];

        @Override
        public int get(int index) {
            return values[index];
        }

        @Override
        public void set(int index, int value) {
            // lecture seule
        }

        @Override
        public int getCount() {
            return COUNT;
        }
    }

    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final Level level;   // null côté client
    private final BlockPos pos;
    private int selected = 0;
    private List<BoilerBlockEntity> boilers = List.of();

    /** Constructeur côté client. */
    public SupervisionMenu(int containerId, Inventory playerInventory) {
        this(containerId, new SimpleContainerData(COUNT), ContainerLevelAccess.NULL, null, null);
    }

    /** Constructeur côté serveur. */
    public SupervisionMenu(int containerId, Inventory playerInventory, Level level, BlockPos pos) {
        this(containerId, new SnapshotData(), ContainerLevelAccess.create(level, pos), level, pos);
    }

    private SupervisionMenu(int containerId, ContainerData data, ContainerLevelAccess access, Level level,
                            BlockPos pos) {
        super(ModMenus.SUPERVISION.get(), containerId);
        checkContainerDataCount(data, COUNT);
        this.data = data;
        this.access = access;
        this.level = level;
        this.pos = pos;
        addDataSlots(data);
        refresh();
    }

    private void refresh() {
        if (level == null || !(data instanceof SnapshotData snapshot)) {
            return;
        }
        boilers = BoilerBlockEntity.findNear(level, pos, BoilerBlockEntity.SUPERVISION_RANGE).stream()
                .filter(BoilerBlockEntity::isMaster).toList();
        int[] v = snapshot.values;
        Arrays.fill(v, 0);
        v[0] = boilers.size();
        if (boilers.isEmpty()) {
            return;
        }
        selected = Mth.clamp(selected, 0, boilers.size() - 1);
        BoilerBlockEntity b = boilers.get(selected);
        v[1] = selected + 1;
        v[2] = Math.round(b.getTemperature());
        v[3] = Math.round(b.getEffectiveSetpoint());
        v[4] = Math.round(b.getPressure() * 100f);
        v[5] = Mth.clamp(b.getWaterAmount() * 100 / Math.max(1, b.getCapacity()), 0, 100);
        v[6] = Mth.clamp(b.getWaterAmount() / 1000, 0, 32767);
        v[7] = b.getTier();
        v[8] = b.getStagesOn();
        v[9] = b.getSourceCount();
        v[10] = Math.round(b.getPowerKw() * 10f);
        int energy = (int) Math.min(Integer.MAX_VALUE / 2.0, b.getEnergyKwh() * 100.0); // centièmes de kWh
        v[11] = energy >>> 16;
        v[12] = energy & 0xFFFF;
        v[13] = (b.isPumpRunning() ? 1 : 0) | (b.isDhwPriority() ? 2 : 0) | (b.isValveOpen() ? 4 : 0)
                | (b.isBurnerFiring() ? 8 : 0) | (b.isCalling() ? 16 : 0);
        v[14] = b.getRadiatorCount();
        v[15] = b.getBalloonCount();
        OutdoorSensorBlockEntity sensor = OutdoorSensorBlockEntity.findNearest(level, b.getBlockPos());
        v[16] = sensor == null ? 0 : Math.round(Mth.clamp(sensor.getOutdoor(), -90f, 90f)) + 100;
        v[17] = b.getValveWearPercent();
        v[18] = Mth.clamp(b.getAirPercentValue(), 0, 100);
        v[19] = b.getBaseSetpoint();
        v[20] = b.getCascadeSize();
        v[21] = Math.round(b.getBalloonAvgTemp());
        v[22] = b.getBalloonStockPct();
        v[23] = Math.round(b.getRadiatorAvgSetting());
        v[24] = b.getSootMax();
        v[25] = Mth.clamp(b.getFuelItems(), 0, 32767);
        v[26] = b.getBurnersNoDraft();
        v[27] = b.getBurnersNoFuel();
        v[28] = Math.round(b.getSolarPower() * 100f);
        v[29] = b.getSolarPanels();
    }

    @Override
    public void broadcastChanges() {
        if (level != null && level.getGameTime() % 5 == 0) {
            refresh();
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (level == null) {
            return false;
        }
        refresh();
        if (boilers.isEmpty()) {
            return false;
        }
        switch (id) {
            case BUTTON_PREV -> selected = Math.floorMod(selected - 1, boilers.size());
            case BUTTON_NEXT -> selected = Math.floorMod(selected + 1, boilers.size());
            case BUTTON_LOWER -> boilers.get(selected).adjustSetpoint(-5);
            case BUTTON_RAISE -> boilers.get(selected).adjustSetpoint(5);
            default -> {
                return false;
            }
        }
        refresh();
        return true;
    }

    // ------------------------------------------------------------------ lecture côté client

    public int count() {
        return data.get(0);
    }

    public int index() {
        return data.get(1);
    }

    public int temperature() {
        return data.get(2);
    }

    public int target() {
        return data.get(3);
    }

    public float pressure() {
        return data.get(4) / 100f;
    }

    public int waterPercent() {
        return data.get(5);
    }

    public int waterLiters() {
        return data.get(6);
    }

    public int tier() {
        return data.get(7);
    }

    public int stagesOn() {
        return data.get(8);
    }

    public int sources() {
        return data.get(9);
    }

    public float powerKw() {
        return data.get(10) / 10f;
    }

    public double energyKwh() {
        long energy = ((long) (data.get(11) & 0xFFFF) << 16) | (data.get(12) & 0xFFFF);
        return energy / 100.0;
    }

    public boolean pump() {
        return (data.get(13) & 1) != 0;
    }

    public boolean dhwPriority() {
        return (data.get(13) & 2) != 0;
    }

    public boolean valveOpen() {
        return (data.get(13) & 4) != 0;
    }

    public boolean firing() {
        return (data.get(13) & 8) != 0;
    }

    public boolean calling() {
        return (data.get(13) & 16) != 0;
    }

    public int radiators() {
        return data.get(14);
    }

    public int balloons() {
        return data.get(15);
    }

    public boolean hasOutdoor() {
        return data.get(16) != 0;
    }

    public int outdoor() {
        return data.get(16) - 100;
    }

    public int valveWear() {
        return data.get(17);
    }

    public int airPercent() {
        return data.get(18);
    }

    /** Puissance solaire en dixièmes de kW. */
    public int solarTenthsKw() {
        return data.get(28);
    }

    public int solarPanels() {
        return data.get(29);
    }

    public int cascadeSize() {
        return data.get(20);
    }

    public int balloonTemp() {
        return data.get(21);
    }

    public int balloonStock() {
        return data.get(22);
    }

    public int radiatorSetting() {
        return data.get(23);
    }

    public int soot() {
        return data.get(24);
    }

    public int fuelItems() {
        return data.get(25);
    }

    public int burnersNoDraft() {
        return data.get(26);
    }

    public int burnersNoFuel() {
        return data.get(27);
    }

    public int baseSetpoint() {
        return data.get(19);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SUPERVISION_PANEL.get());
    }
}

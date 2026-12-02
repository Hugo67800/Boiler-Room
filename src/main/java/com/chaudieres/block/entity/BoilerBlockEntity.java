package com.chaudieres.block.entity;

import com.chaudieres.block.BoilerBlock;
import com.chaudieres.block.CirculatorBlock;
import com.chaudieres.block.FillValveBlock;
import com.chaudieres.compat.ElectroEnergeticsCompat;
import com.chaudieres.block.SolarPanelBlock;
import com.chaudieres.circuit.Flue;
import com.chaudieres.circuit.Hydraulics;
import com.chaudieres.circuit.Network;
import com.chaudieres.menu.BoilerMenu;
import com.chaudieres.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Chaudière = chef d'orchestre du circuit fermé.
 *
 * - Le brûleur (bloc voisin) apporte la chaleur quand l'aquastat la demande.
 * - L'eau du circuit se dilate ; la pression dépend du volume d'eau, de l'air résiduel et du vase d'expansion.
 * - Soupape de sécurité à 3 bar, explosion à 5 bar.
 * - Sécurités du brûleur : pression minimale (manque d'eau) et limite haute de température.
 * - Chaque seconde : parcours du réseau, chaleur transmise aux radiateurs et ballons, remplissage automatique.
 */
public class BoilerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DATA_COUNT = 15;
    public static final int MAX_TIER = 3;

    public static final int BASE_CAPACITY = 4000;     // mB, corps de chauffe
    public static final float AMBIENT = 20f;
    public static final float JACKET_LOSS = 0.0006f;   // pertes de la chaudière
    public static final float PIPE_LOSS = 0.00004f;    // pertes par tuyau
    public static final float RAD_COEFF = 0.0012f;     // puissance cédée par radiateur et par °C d'écart
    public static final float BALLOON_COEFF = 0.004f;  // échange avec le serpentin d'un ballon
    public static final float NO_PUMP_FLOW = 0.12f;    // thermosiphon : circulation sans pompe

    public static final float VALVE_OPEN_BAR = 3.0f;
    public static final float VALVE_CLOSE_BAR = 2.7f;
    public static final float EXPLOSION_BAR = 5.0f;
    public static final float MIN_FIRE_BAR = 0.4f;     // sécurité manque d'eau
    public static final float FILL_TARGET_BAR = 1.5f;
    public static final float MAX_FILL_BAR = 2.5f;
    public static final float HIGH_LIMIT = 95f;        // sécurité de température haute
    public static final float VALVE_WEAR_PER_TICK = 0.02f;
    public static final int VALVE_VENT_PER_TICK = 4;   // mB d'eau évacués par tick quand la soupape s'ouvre

    public static final int MIN_SETPOINT = 40;
    public static final int MAX_SETPOINT = 90;
    public static final float SUMMER_CUT = 18f;        // au-dessus, avec sonde et sans ballon : pas de chauffage
    public static final float DHW_PRIORITY_BELOW = 45f; // un ballon plus froid a la priorité sur le chauffage
    public static final float HOT_WATER_MIN = 55f;     // départ minimal quand un ballon est raccordé

    private float temperature = AMBIENT;
    private int water = 0;           // mB d'eau dans le circuit (à 20 °C)
    private float air = 0f;          // air résiduel, en mB à 1 atm
    private float valveWear = 0f;
    private int setpoint = 75;
    private float effSetpoint = 75f; // consigne réelle (loi d'eau si une sonde extérieure est présente)
    private float outdoor = Float.NaN; // température extérieure mesurée (NaN = pas de sonde)
    private boolean summerCut = false;
    private boolean calling = false; // l'aquastat demande de la chaleur
    private boolean valveOpen = false;
    private boolean burnerFiring = false;
    private double pressureAbs = 1.0;
    private int tier = 1;            // niveau d'amélioration (1 à 3)

    // Cache du réseau (recalculé chaque seconde)
    private int capacity = BASE_CAPACITY;
    private int vesselGas = 0;
    private int pipeCount = 0;
    private int radiatorCount = 0;
    private float radiatorLoad = 0f; // somme des réglages des radiateurs (0 = tous fermés)
    private int vesselCount = 0;
    private int pumpCount = 0;
    private int balloonCount = 0;
    private boolean pumpRunning = false;
    // cascade de chaudières : la chaudière « maîtresse » (position la plus basse du réseau) simule l'eau ;
    // les autres lui prêtent la chaleur de leurs brûleurs
    private boolean master = true;
    private BlockPos masterPos = null;
    private int rank = 0;
    private float pendingPower = 0f;
    private int pendingSources = 0;
    private int pendingEnabled = 0;
    private boolean canFireNow = false;
    private float solarPower = 0f;   // chaleur des panneaux solaires thermiques (par tick)
    private int solarPanels = 0;
    private float balloonAvgTemp = AMBIENT;
    private int balloonStockPct = 0;
    private int sootMax = 0;
    private int fuelItems = 0;
    private int burnersNoDraft = 0;
    private int burnersNoFuel = 0;
    private int cascadeSize = 1;
    private float pendingSoot = 0f;
    private int pendingFuel = 0;
    private int pendingNoDraft = 0;
    private int pendingNoFuel = 0;
    private float tmpSoot = 0f;
    private int tmpFuel = 0;
    private int tmpNoDraft = 0;
    private int tmpNoFuel = 0;
    private float tmpPower = 0f;
    private boolean tmpFiring = false;
    private int tmpIndex = 0;
    private int tmpEnabled = 0;
    private final boolean[] stage = new boolean[6]; // cascade : étages de chauffe supplémentaires enclenchés
    private int sourceCount = 0;
    private int stagesOn = 0;
    private float lastPower = 0f;   // kW
    private double energyKwh = 0.0; // énergie thermique fournie depuis la pose
    private boolean dhwPriority = false;
    private boolean scanned = false; // le réseau a été scanné depuis le chargement
    private int graceTicks = 100;    // après un chargement : pas d'explosion le temps que tout soit chargé

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> Math.round(temperature);
                case 1 -> Math.round(getPressure() * 100f);
                case 2 -> Math.min(water, 32767);
                case 3 -> Math.min(capacity, 32767);
                case 4 -> Math.round(valveWear);
                case 5 -> radiatorCount;
                case 6 -> setpoint;
                case 7 -> (burnerFiring ? 1 : 0) | (pumpRunning ? 2 : 0) | (calling ? 4 : 0) | (valveOpen ? 8 : 0);
                case 8 -> vesselCount;
                case 9 -> pumpCount;
                case 10 -> balloonCount;
                case 11 -> Math.round(100f * airVolume() / Math.max(1, capacity));
                case 12 -> tier;
                case 13 -> Math.round(effSetpoint);
                case 14 -> Float.isNaN(outdoor) ? 0 : Math.round(Mth.clamp(outdoor, -90f, 90f)) + 100;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // lecture seule côté menu
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public BoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOILER.get(), pos, state);
    }

    // ------------------------------------------------------------------ registre (panneau de supervision)

    private static final Map<Level, Set<BlockPos>> BOILERS = new WeakHashMap<>();
    public static final int SUPERVISION_RANGE = 32;

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            synchronized (BOILERS) {
                BOILERS.computeIfAbsent(level, l -> new HashSet<>()).add(worldPosition);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            synchronized (BOILERS) {
                Set<BlockPos> set = BOILERS.get(level);
                if (set != null) {
                    set.remove(worldPosition);
                }
            }
        }
        super.setRemoved();
    }

    /** Chaudières chargées à moins de {@code range} blocs, de la plus proche à la plus lointaine. */
    public static List<BoilerBlockEntity> findNear(Level level, BlockPos from, int range) {
        List<BlockPos> candidates = new ArrayList<>();
        synchronized (BOILERS) {
            Set<BlockPos> set = BOILERS.get(level);
            if (set != null) {
                for (BlockPos candidate : set) {
                    if (candidate.distSqr(from) <= (double) range * range) {
                        candidates.add(candidate);
                    }
                }
            }
        }
        candidates.sort((a, b) -> Double.compare(a.distSqr(from), b.distSqr(from)));
        List<BoilerBlockEntity> result = new ArrayList<>();
        for (BlockPos candidate : candidates) {
            if (level.getBlockEntity(candidate) instanceof BoilerBlockEntity boiler) {
                result.add(boiler);
            }
        }
        return result;
    }

    public boolean isValveOpen() {
        return valveOpen;
    }

    public int getValveWearPercent() {
        return Math.round(valveWear);
    }

    public boolean isCalling() {
        return calling;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAirPercentValue() {
        return Math.round(100f * airVolume() / Math.max(1, capacity));
    }

    public int getBaseSetpoint() {
        return setpoint;
    }

    public float getPowerKw() {
        return lastPower;
    }

    public double getEnergyKwh() {
        return energyKwh;
    }

    public int getSourceCount() {
        return sourceCount;
    }

    public int getStagesOn() {
        return stagesOn;
    }

    public int getRadiatorCount() {
        return radiatorCount;
    }

    public int getBalloonCount() {
        return balloonCount;
    }

    public boolean isPumpRunning() {
        return pumpRunning;
    }

    public boolean isDhwPriority() {
        return dhwPriority;
    }

    public boolean isBurnerFiring() {
        return burnerFiring;
    }

    // ------------------------------------------------------------------ lecture

    public float getTemperature() {
        return temperature;
    }

    /** Pression relative (manomètre), en bar. */
    public float getPressure() {
        return (float) Math.max(0.0, pressureAbs - 1.0);
    }

    public int getTier() {
        return tier;
    }

    /** Applique un kit d'amélioration. Retourne false si la chaudière est déjà au niveau maximal. */
    public boolean upgrade() {
        if (tier >= MAX_TIER) {
            return false;
        }
        tier++;
        setChanged();
        return true;
    }

    /** Isolation : pertes de la chaudière réduites aux niveaux supérieurs. */
    private float jacketLoss() {
        return JACKET_LOSS * (tier == 1 ? 1f : (tier == 2 ? 0.6f : 0.35f));
    }

    /** Soupape renforcée : s'use moins vite aux niveaux supérieurs. */
    private float wearFactor() {
        return tier == 1 ? 1f : (tier == 2 ? 0.5f : 0.25f);
    }

    /** Corps de chauffe plus volumineux aux niveaux supérieurs. */
    private float capacityFactor() {
        return tier == 1 ? 1f : (tier == 2 ? 1.25f : 1.5f);
    }

    public int getWaterAmount() {
        return water;
    }

    private float airVolume() {
        return (float) (air / Math.max(0.2, pressureAbs));
    }

    private float flow() {
        return pumpRunning ? 1f : NO_PUMP_FLOW;
    }

    /** L'air dans le circuit réduit l'efficacité des radiateurs. */
    private float airPenalty() {
        float fraction = airVolume() / Math.max(1, capacity);
        return Mth.clamp(1f - 3f * fraction, 0.3f, 1f);
    }

    // ------------------------------------------------------------------ actions

    public float getSolarPower() {
        return solarPower;
    }

    public int getSolarPanels() {
        return solarPanels;
    }

    public float getBalloonAvgTemp() {
        return balloonAvgTemp;
    }

    public int getBalloonStockPct() {
        return balloonStockPct;
    }

    public int getSootMax() {
        return sootMax;
    }

    public int getFuelItems() {
        return fuelItems;
    }

    public int getBurnersNoDraft() {
        return burnersNoDraft;
    }

    public int getBurnersNoFuel() {
        return burnersNoFuel;
    }

    /** Nombre de chaudières du circuit (maîtresse comprise). */
    public int getCascadeSize() {
        return cascadeSize;
    }

    public float getRadiatorAvgSetting() {
        return radiatorCount > 0 ? 100f * radiatorLoad / radiatorCount : 0f;
    }

    public boolean isMaster() {
        return master;
    }

    /** La chaudière qui porte réellement l'eau du circuit (elle-même si elle est maîtresse). */
    private BoilerBlockEntity authority() {
        if (!master && masterPos != null && level != null
                && level.getBlockEntity(masterPos) instanceof BoilerBlockEntity m && m != this) {
            return m;
        }
        return this;
    }

    public void adjustSetpoint(int delta) {
        BoilerBlockEntity a = authority();
        if (a != this) {
            a.adjustSetpoint(delta);
            return;
        }
        setpoint = Mth.clamp(setpoint + delta, MIN_SETPOINT, MAX_SETPOINT);
        computeEffectiveSetpoint();
        setChanged();
    }

    public float getEffectiveSetpoint() {
        return effSetpoint;
    }

    public boolean hasOutdoorSensor() {
        return !Float.isNaN(outdoor);
    }

    public float getOutdoor() {
        return outdoor;
    }

    /**
     * Loi d'eau : avec une sonde extérieure, la consigne est la température de départ maximale réglée (à -10 °C dehors)
     * qui descend linéairement jusqu'à 20 °C quand il fait 20 °C dehors. Avec un ballon raccordé, on garde au moins 55 °C.
     */
    private void computeEffectiveSetpoint() {
        summerCut = false;
        if (Float.isNaN(outdoor)) {
            effSetpoint = setpoint;
            return;
        }
        float curve = 20f + (setpoint - 20f) * Mth.clamp((20f - outdoor) / 30f, 0f, 1f);
        float eff = Mth.clamp(curve, Math.min(setpoint, 35f), setpoint);
        if (balloonCount > 0) {
            eff = Math.max(eff, Math.min(setpoint, HOT_WATER_MIN));
        } else if (outdoor >= SUMMER_CUT) {
            summerCut = true;
        }
        effSetpoint = eff;
    }

    /** Pression relative (bar) si le circuit contenait {@code newWater} mB. */
    private double gaugeIfWater(int newWater) {
        double newVolume = Hydraulics.waterVolume(newWater, temperature);
        double newAir = air;
        if (pressureAbs <= 1.001) {
            newAir = Math.max(0.03 * capacity, Math.max(0.0, capacity - newVolume));
        }
        return Hydraulics.solvePressure(capacity, newVolume, newAir, vesselGas) - 1.0;
    }

    /**
     * Ajoute de l'eau au circuit (seau ou robinet de remplissage), autant que possible sans dépasser
     * {@code maxGauge} bar. Retourne la quantité réellement ajoutée (en mB).
     */
    public int addWater(int amount, float maxGauge) {
        BoilerBlockEntity a = authority();
        if (a != this) {
            return a.addWater(amount, maxGauge);
        }
        int low = 0;
        int high = amount;
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (gaugeIfWater(water + mid) <= maxGauge) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        if (low <= 0) {
            return 0;
        }
        double newVolume = Hydraulics.waterVolume(water + low, temperature);
        if (pressureAbs <= 1.001) {
            air = (float) Math.max(0.03 * capacity, Math.max(0.0, capacity - newVolume));
        }
        water += low;
        setChanged();
        return low;
    }

    /** Répare la soupape de sécurité. Retourne false si elle est déjà en bon état. */
    public boolean repairValve() {
        BoilerBlockEntity a = authority();
        if (a != this) {
            return a.repairValve();
        }
        if (valveWear <= 0f) {
            return false;
        }
        valveWear = 0f;
        setChanged();
        return true;
    }

    /** Purge manuelle de la soupape (clé) : évacue de l'eau et de la pression. */
    public void purge(Level level, BlockPos pos) {
        BoilerBlockEntity a = authority();
        if (a != this) {
            a.purge(level, a.getBlockPos());
            return;
        }
        water = Math.max(0, water - 100);
        temperature = Math.max(AMBIENT, temperature - 8f);
        setChanged();
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.2f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                    12, 0.2, 0.1, 0.2, 0.05);
        }
    }

    /** Purge d'air d'un radiateur : évacue la majeure partie de l'air et un peu d'eau. */
    public void bleed() {
        BoilerBlockEntity a = authority();
        if (a != this) {
            a.bleed();
            return;
        }
        air *= 0.35f;
        water = Math.max(0, water - 20);
        setChanged();
    }

    // ------------------------------------------------------------------ simulation

    public static void serverTick(Level level, BlockPos pos, BlockState state, BoilerBlockEntity boiler) {
        boiler.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        if (!scanned) {
            // juste après le chargement : connaître la vraie capacité et les vases avant de calculer la pression
            // (sinon capacité par défaut + pas de vase = surpression fantôme et explosion)
            updateNetwork(level, pos);
            scanned = true;
        } else if (Math.floorMod(level.getGameTime() + pos.asLong(), 20L) == 0) {
            updateNetwork(level, pos);
        }

        if (!master) {
            tickSlave(level, pos, state);
            return;
        }

        // --- Pression ---
        double volume = Hydraulics.waterVolume(water, temperature);
        double pressure = Hydraulics.solvePressure(capacity, volume, air, vesselGas);
        if (water <= 0) {
            air = capacity;
            pressure = 1.0;
        } else if (pressure <= 1.001) {
            // circuit ouvert à l'air libre : l'air occupe tout le volume libre (avec un minimum résiduel)
            air = (float) Math.max(0.03 * capacity, Math.max(0.0, capacity - volume));
            pressure = Hydraulics.solvePressure(capacity, volume, air, vesselGas);
        }
        pressureAbs = pressure;
        float gauge = getPressure();

        // --- Soupape de sécurité ---
        if (!valveOpen && gauge >= VALVE_OPEN_BAR && valveWear < 100f) {
            valveOpen = true;
        } else if (valveOpen && (gauge < VALVE_CLOSE_BAR || valveWear >= 100f)) {
            valveOpen = false;
        }
        if (valveOpen) {
            water = Math.max(0, water - VALVE_VENT_PER_TICK);
            valveWear = Math.min(100f, valveWear + VALVE_WEAR_PER_TICK * wearFactor());
            long time = level.getGameTime();
            if (time % 5 == 0 && level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        2, 0.1, 0.05, 0.1, 0.02);
            }
            if (time % 20 == 0) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.4f);
            }
        }

        // --- Explosion ---
        if (graceTicks > 0) {
            graceTicks--;
        }
        if (gauge >= EXPLOSION_BAR && graceTicks <= 0) {
            explode(level, pos);
            return;
        }

        // --- Aquastat et brûleur(s) ---
        boolean canFire = water > 0 && gauge >= MIN_FIRE_BAR && temperature < HIGH_LIMIT;
        if (summerCut) {
            calling = false;
        } else if (!calling && temperature < effSetpoint - 5) {
            calling = true;
        } else if (calling && temperature >= effSetpoint) {
            calling = false;
        }
        // cascade : le 1er générateur suit l'aquastat ; chaque suivant ne s'enclenche que si la température
        // continue de baisser (8 °C de plus par étage) et se coupe 6 °C plus haut
        for (int k = 1; k < stage.length; k++) {
            float on = effSetpoint - 4f - 8f * k;
            if (!calling) {
                stage[k] = false;
            } else if (!stage[k] && temperature < on) {
                stage[k] = true;
            } else if (stage[k] && temperature >= on + 6f) {
                stage[k] = false;
            }
        }
        canFireNow = canFire;
        runSources(level, pos, calling, canFire, stage, 0);
        // chaleur des chaudières esclaves de la cascade (accumulée par leurs propres ticks)
        float burnerPower = tmpPower + pendingPower;
        boolean firing = tmpFiring || pendingPower > 0f;
        int index = tmpIndex + pendingSources;
        int enabledCount = tmpEnabled + pendingEnabled;
        sootMax = Math.round(Math.max(tmpSoot, pendingSoot));
        fuelItems = tmpFuel + pendingFuel;
        burnersNoDraft = tmpNoDraft + pendingNoDraft;
        burnersNoFuel = tmpNoFuel + pendingNoFuel;
        pendingPower = 0f;
        pendingSources = 0;
        pendingEnabled = 0;
        pendingSoot = 0f;
        pendingFuel = 0;
        pendingNoDraft = 0;
        pendingNoFuel = 0;
        burnerFiring = firing;
        sourceCount = index;
        stagesOn = enabledCount;
        lastPower = (burnerPower + solarPower) * 10f;        // 0,6 par tick = 6 kW
        energyKwh += (burnerPower + solarPower) * 10.0 / 72000.0; // 1 h = 72 000 ticks

        // --- Thermique ---
        float mass = 1f + water / 1000f;
        float delta = temperature - AMBIENT;
        float power = burnerPower + solarPower - jacketLoss() * delta - PIPE_LOSS * pipeCount * delta;
        if (water > 0) {
            power -= radiatorLoad * RAD_COEFF * Math.max(0f, temperature - AMBIENT) * flow() * airPenalty();
        }
        float previous = temperature;
        temperature = Math.max(AMBIENT, temperature + power / mass);

        if (firing != state.getValue(BoilerBlock.LIT)) {
            level.setBlock(pos, state.setValue(BoilerBlock.LIT, firing), Block.UPDATE_ALL);
        }
        if (firing || valveOpen || temperature != previous) {
            setChanged();
        }
    }

    /**
     * Fait tourner les générateurs collés à cette chaudière (brûleurs, résistances). Résultats dans les champs tmp*.
     * {@code rank} décale les étages de la cascade : la 2e chaudière démarre après la 1re, etc.
     */
    private void runSources(Level level, BlockPos pos, boolean callingNow, boolean canFire, boolean[] stages,
                            int rank) {
        tmpPower = 0f;
        tmpFiring = false;
        tmpIndex = 0;
        tmpEnabled = 0;
        tmpSoot = 0f;
        tmpFuel = 0;
        tmpNoDraft = 0;
        tmpNoFuel = 0;
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = pos.relative(direction);
            BlockEntity neighborEntity = level.getBlockEntity(neighbor);
            if (neighborEntity instanceof BurnerBlockEntity burner) {
                tmpSoot = Math.max(tmpSoot, burner.getSoot());
                tmpFuel += burner.getFuelItems();
                if (burner.getDraft() != Flue.OK) {
                    tmpNoDraft++;
                }
                if (burner.isOutOfFuel()) {
                    tmpNoFuel++;
                }
            }
            if (neighborEntity instanceof HeatSource source) {
                int k = Math.min(rank + tmpIndex, stages.length - 1);
                tmpIndex++;
                boolean enabled = callingNow && canFire && (k == 0 || stages[k]);
                if (enabled) {
                    tmpEnabled++;
                }
                source.setBoilerTemperature(temperature);
                float power = source.burn(level, neighbor, enabled);
                if (power > 0f) {
                    tmpPower += power;
                    tmpFiring = true;
                }
            } else if (neighborEntity != null && callingNow && canFire) {
                // Resistive Heater de Create: Electro Energetics (courant natif) : chauffe tant qu'il est alimenté
                float power = ElectroEnergeticsCompat.heaterPower(neighborEntity);
                if (power > 0.02f) {
                    tmpPower += power;
                    tmpFiring = true;
                }
            }
        }
    }

    /** Chaudière esclave : recopie l'état de la maîtresse et lui prête la chaleur de ses brûleurs. */
    private void tickSlave(Level level, BlockPos pos, BlockState state) {
        BoilerBlockEntity m = authority();
        if (m == this) {
            // maîtresse introuvable (chunk non chargé) : générateurs à l'arrêt
            runSources(level, pos, false, false, stage, rank);
        } else {
            temperature = m.temperature;
            water = m.water;
            air = m.air;
            valveWear = m.valveWear;
            setpoint = m.setpoint;
            effSetpoint = m.effSetpoint;
            outdoor = m.outdoor;
            summerCut = m.summerCut;
            calling = m.calling;
            valveOpen = m.valveOpen;
            pressureAbs = m.pressureAbs;
            capacity = m.capacity;
            vesselGas = m.vesselGas;
            pipeCount = m.pipeCount;
            radiatorCount = m.radiatorCount;
            radiatorLoad = m.radiatorLoad;
            vesselCount = m.vesselCount;
            pumpCount = m.pumpCount;
            balloonCount = m.balloonCount;
            pumpRunning = m.pumpRunning;
            dhwPriority = m.dhwPriority;
            energyKwh = m.energyKwh;
            runSources(level, pos, m.calling, m.canFireNow, m.stage, rank);
            m.pendingPower += tmpPower;
            m.pendingSources += tmpIndex;
            m.pendingEnabled += tmpEnabled;
            solarPower = m.solarPower;
            solarPanels = m.solarPanels;
            m.pendingSoot = Math.max(m.pendingSoot, tmpSoot);
            m.pendingFuel += tmpFuel;
            m.pendingNoDraft += tmpNoDraft;
            m.pendingNoFuel += tmpNoFuel;
            balloonAvgTemp = m.balloonAvgTemp;
            balloonStockPct = m.balloonStockPct;
            cascadeSize = m.cascadeSize;
        }
        burnerFiring = tmpFiring;
        sourceCount = tmpIndex;
        stagesOn = tmpEnabled;
        lastPower = tmpPower * 10f;
        if (tmpFiring != state.getValue(BoilerBlock.LIT)) {
            level.setBlock(pos, state.setValue(BoilerBlock.LIT, tmpFiring), Block.UPDATE_ALL);
        }
    }

    /** Chaque seconde : parcours du réseau, chaleur transmise, remplissage, dégazage. */
    private void updateNetwork(Level level, BlockPos pos) {
        Network net = Network.scan(level, pos);
        // élection de la chaudière maîtresse : la position la plus basse parmi celles du même circuit
        BlockPos lowest = pos;
        int below = 0;
        for (BlockPos other : net.boilers) {
            if (other.asLong() < lowest.asLong()) {
                lowest = other;
            }
            if (other.asLong() < pos.asLong()) {
                below++;
            }
        }
        boolean wasMaster = master;
        master = lowest.equals(pos);
        masterPos = lowest;
        rank = below;
        if (!master) {
            return;
        }
        if (!wasMaster) {
            graceTicks = Math.max(graceTicks, 100); // on vient de prendre la main : pas d'explosion immédiate
        }
        pipeCount = net.pipeCount;
        radiatorCount = net.radiators.size();
        balloonCount = net.balloons.size();
        vesselCount = net.vessels.size();
        pumpCount = net.pumps.size();
        capacity = (int) (BASE_CAPACITY * capacityFactor()) + 60 * pipeCount + 600 * radiatorCount + 800 * balloonCount
                + 300 * net.solars.size();
        vesselGas = (int) (Hydraulics.VESSEL_GAS * vesselCount);

        // sonde extérieure la plus proche (loi d'eau)
        OutdoorSensorBlockEntity sensor = OutdoorSensorBlockEntity.findNearest(level, pos);
        outdoor = sensor == null ? Float.NaN : sensor.getOutdoor();
        computeEffectiveSetpoint();

        pumpRunning = false;
        for (BlockPos pumpPos : net.pumps) {
            BlockState pumpState = level.getBlockState(pumpPos);
            if (pumpState.getBlock() instanceof CirculatorBlock && pumpState.getValue(CirculatorBlock.RUNNING)) {
                pumpRunning = true;
                break;
            }
        }
        if (water <= 0) {
            air = capacity;
            radiatorLoad = 0f;
        }

        cascadeSize = Math.max(1, net.boilers.size());
        // panneaux solaires thermiques : captent le soleil, rendement qui baisse quand l'eau est chaude, circulation nécessaire
        solarPanels = net.solars.size();
        float solar = 0f;
        if (water > 0 && solarPanels > 0) {
            for (BlockPos solarPos : net.solars) {
                solar += SolarPanelBlock.output(level, solarPos);
            }
            solar *= Mth.clamp(1f - (temperature - AMBIENT) / 70f, 0f, 1f) * Math.min(1f, flow());
        }
        solarPower = solar;
        float balloonTempSum = 0f;
        int balloonStock = 0;
        int balloonMax = 0;
        int balloonsFound = 0;
        for (BlockPos balloonPos : net.balloons) {
            if (level.getBlockEntity(balloonPos) instanceof BalloonBlockEntity b) {
                balloonTempSum += b.getTemperature();
                balloonStock += b.getStock();
                balloonMax += b.capacity();
                balloonsFound++;
            }
        }
        balloonAvgTemp = balloonsFound > 0 ? balloonTempSum / balloonsFound : AMBIENT;
        balloonStockPct = balloonMax > 0 ? balloonStock * 100 / balloonMax : 0;

        long time = level.getGameTime();
        float flow = flow();
        float mass = 1f + water / 1000f;

        if (water > 0) {
            // radiateurs : température de surface selon le débit, l'air dans le circuit et leur réglage (0 à 5)
            // priorité eau chaude sanitaire : tant qu'un ballon est froid, le chauffage est réduit de moitié
            float dhw = 1f;
            for (BlockPos balloonPos : net.balloons) {
                if (level.getBlockEntity(balloonPos) instanceof BalloonBlockEntity cold
                        && cold.getStock() > 0 && cold.getTemperature() < DHW_PRIORITY_BELOW) {
                    dhw = 0.5f;
                    break;
                }
            }
            dhwPriority = dhw < 1f;
            radiatorLoad = 0f;
            for (BlockPos radiatorPos : net.radiators) {
                if (level.getBlockEntity(radiatorPos) instanceof RadiatorBlockEntity radiator) {
                    int setting = radiator.getSetting();
                    // vanne 3 voies en amont : le radiateur ne voit pas plus chaud que son plafond
                    float supplyTemp = Math.min(temperature, net.caps.getOrDefault(radiatorPos, 999));
                    float ratio = temperature > AMBIENT + 0.1f
                            ? Math.max(0f, supplyTemp - AMBIENT) / (temperature - AMBIENT) : 1f;
                    float surfaceFull = (supplyTemp - AMBIENT) * flow * airPenalty() * dhw;
                    radiatorLoad += setting / 5f * ratio * dhw;
                    float surface = setting == 0 ? AMBIENT
                            : AMBIENT + surfaceFull * (0.4f + 0.6f * setting / 5f);
                    radiator.setHeat(surface, time);
                }
            }
            // ballons : le serpentin cède de la chaleur à l'eau stockée
            for (BlockPos balloonPos : net.balloons) {
                if (level.getBlockEntity(balloonPos) instanceof BalloonBlockEntity balloon
                        && balloon.getStock() > 0 && temperature > balloon.getTemperature()) {
                    float gap = temperature - balloon.getTemperature();
                    float heat = Math.min(20f * BALLOON_COEFF * gap * flow * balloon.exchangerFactor(),
                            gap * balloon.thermalMass() * 0.4f);
                    balloon.addHeat(heat);
                    temperature = Math.max(AMBIENT, temperature - heat / mass);
                }
            }
            // dégazage : de l'air se libère quand l'eau est chaude
            if (temperature > 70f) {
                air += 0.4f;
            }
        }

        // robinets de remplissage ouverts, au contact d'une source d'eau
        for (BlockPos valvePos : net.fillValves) {
            BlockState valveState = level.getBlockState(valvePos);
            if (!(valveState.getBlock() instanceof FillValveBlock) || !valveState.getValue(FillValveBlock.OPEN)) {
                continue;
            }
            if (!hasWaterSource(level, valvePos)) {
                continue;
            }
            if (addWater(500, FILL_TARGET_BAR) == 0) {
                // pression de remplissage atteinte : le robinet se referme
                level.setBlock(valvePos, valveState.setValue(FillValveBlock.OPEN, false), Block.UPDATE_ALL);
            }
        }
        setChanged();
    }

    private static boolean hasWaterSource(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            var fluid = level.getFluidState(pos.relative(direction));
            if (fluid.isSource() && fluid.is(Fluids.WATER)) {
                return true;
            }
        }
        return false;
    }

    private void explode(Level level, BlockPos pos) {
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.5f,
                Level.ExplosionInteraction.BLOCK);
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.chaudieres.boiler");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BoilerMenu(containerId, playerInventory, data, ContainerLevelAccess.create(level, worldPosition),
                this);
    }

    // ------------------------------------------------------------------ sauvegarde

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.putInt("Water", water);
        tag.putFloat("Air", air);
        tag.putFloat("ValveWear", valveWear);
        tag.putInt("Setpoint", setpoint);
        tag.putBoolean("Calling", calling);
        tag.putInt("Tier", tier);
        tag.putInt("Capacity", capacity);
        tag.putDouble("Energy", energyKwh);
        tag.putInt("VesselGas", vesselGas);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : AMBIENT;
        water = tag.getInt("Water");
        air = tag.getFloat("Air");
        valveWear = tag.getFloat("ValveWear");
        setpoint = tag.contains("Setpoint") ? Mth.clamp(tag.getInt("Setpoint"), MIN_SETPOINT, MAX_SETPOINT) : 75;
        effSetpoint = setpoint;
        calling = tag.getBoolean("Calling");
        tier = tag.contains("Tier") ? Mth.clamp(tag.getInt("Tier"), 1, MAX_TIER) : 1;
        if (tag.contains("Capacity")) {
            capacity = Math.max(1, tag.getInt("Capacity"));
            vesselGas = tag.getInt("VesselGas");
        }
        energyKwh = tag.getDouble("Energy");
        scanned = false;
        graceTicks = 100;
    }
}

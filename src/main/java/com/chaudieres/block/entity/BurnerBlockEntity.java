package com.chaudieres.block.entity;

import com.chaudieres.block.BurnerBlock;
import com.chaudieres.circuit.Flue;
import com.chaudieres.menu.BurnerMenu;
import com.chaudieres.registry.ModBlockEntities;
import com.chaudieres.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Brûleur : placé contre la chaudière, il brûle du combustible quand l'aquastat de la chaudière le demande.
 * La suie s'accumule et réduit le rendement ; un ramonage (clé) la remet à zéro.
 * Un signal de redstone coupe le brûleur.
 */
public class BurnerBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity
        implements MenuProvider, HeatSource {
    public static final int DATA_COUNT = 7;
    public static final int MAX_TIER = 3;
    public static final float POWER = 0.6f;            // puissance nominale par tick
    public static final float SOOT_PER_TICK = 0.0015f; // 100 = encrassé
    public static final float BASE_EFFICIENCY = 0.92f;
    public static final float SOOT_LOSS = 0.30f;       // rendement perdu quand la suie est à 100

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int burnTime = 0;
    private int burnTotal = 0;
    private float soot = 0f;
    private boolean firing = false;
    private boolean cutByRedstone = false;
    private int tier = 1;
    private float fuelPower = 1f; // puissance relative du combustible en cours
    private float fuelSoot = 1f;  // encrassement relatif du combustible en cours
    private float boilerTemp = 20f; // eau de la chaudière voisine (rendement à condensation)
    private int draft = Flue.NONE;   // état du conduit de fumée (voir Flue)
    private long draftChecked = Long.MIN_VALUE;
    private net.minecraft.core.BlockPos chimneyTop = null;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTime;
                case 1 -> burnTotal;
                case 2 -> Math.round(soot);
                case 3 -> Math.round(getEfficiency() * 100f);
                case 4 -> firing ? 1 : (cutByRedstone ? 2 : (draft != Flue.OK ? 3 : 0));
                case 5 -> tier;
                case 6 -> draft;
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

    public BurnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BURNER.get(), pos, state);
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Items.LAVA_BUCKET) && stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public float getEfficiency() {
        float tierBonus = tier == 1 ? 0f : (tier == 2 ? 0.03f : 0.06f);
        float efficiency = BASE_EFFICIENCY + tierBonus - SOOT_LOSS * soot / 100f;
        if (isCondensing()) {
            // condensation : les fumées sont refroidies sous 55 °C quand le retour est assez froid -> chaleur latente récupérée
            float returnTemp = Math.max(20f, boilerTemp - 10f);
            efficiency += CONDENSING_BONUS * Mth.clamp((62f - returnTemp) / 30f, 0f, 1f);
            efficiency = Math.min(efficiency, 1.10f);
        }
        return efficiency;
    }

    public static final float CONDENSING_BONUS = 0.14f;

    public boolean isCondensing() {
        return getBlockState().is(ModBlocks.CONDENSING_BURNER.get());
    }

    @Override
    public void setBoilerTemperature(float temperature) {
        boilerTemp = temperature;
    }

    public int getTier() {
        return tier;
    }

    /** Applique un kit d'amélioration. Retourne false si le brûleur est déjà au niveau maximal. */
    public boolean upgrade() {
        if (tier >= MAX_TIER) {
            return false;
        }
        tier++;
        setChanged();
        return true;
    }

    private float tierPower() {
        return tier == 1 ? 1f : (tier == 2 ? 1.4f : 1.8f);
    }

    private float tierSoot() {
        return tier == 1 ? 1f : (tier == 2 ? 0.7f : 0.5f);
    }

    /** Puissance relative du combustible : le bois chauffe moins que le charbon, la blaze rod beaucoup plus. */
    public static float fuelPowerOf(ItemStack stack) {
        if (stack.is(Items.BLAZE_ROD)) {
            return 1.8f;
        }
        if (stack.is(Items.COAL) || stack.is(Items.COAL_BLOCK)) {
            return 1.1f;
        }
        if (stack.is(Items.CHARCOAL)) {
            return 1.0f;
        }
        if (stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(ItemTags.PLANKS)) {
            return 0.8f;
        }
        return 0.7f;
    }

    /** Encrassement relatif : le bois encrasse beaucoup, le charbon de bois très peu. */
    public static float fuelSootOf(ItemStack stack) {
        if (stack.is(Items.BLAZE_ROD)) {
            return 0.3f;
        }
        if (stack.is(Items.CHARCOAL)) {
            return 0.5f;
        }
        if (stack.is(Items.COAL) || stack.is(Items.COAL_BLOCK)) {
            return 1.0f;
        }
        if (stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(ItemTags.PLANKS)) {
            return 2.0f;
        }
        return 1.6f;
    }

    /** État du conduit de fumée : voir {@link Flue}. */
    public int getDraft() {
        return draft;
    }

    public int getFuelItems() {
        return inventory.getStackInSlot(0).getCount();
    }

    /** Plus de combustible en réserve ni en cours de combustion. */
    public boolean isOutOfFuel() {
        return inventory.getStackInSlot(0).isEmpty() && burnTime <= 0;
    }

    public float getSoot() {
        return soot;
    }

    public void cleanSoot() {
        soot = 0f;
        setChanged();
    }

    /**
     * Appelé à chaque tick par la chaudière voisine.
     *
     * @return puissance thermique fournie pendant ce tick (0 si le brûleur est éteint)
     */
    @Override
    public float burn(Level level, BlockPos pos, boolean wanted) {
        cutByRedstone = level.hasNeighborSignal(pos);
        long now = level.getGameTime();
        if (draftChecked == Long.MIN_VALUE || now - draftChecked >= 20 || now < draftChecked) {
            Flue.Result result = Flue.trace(level, pos);
            draft = result.status();
            chimneyTop = result.top();
            draftChecked = now;
        }
        boolean want = wanted && !cutByRedstone && draft == Flue.OK;

        if (want && burnTime <= 0) {
            ItemStack fuel = inventory.getStackInSlot(0);
            int duration = fuel.isEmpty() ? 0 : fuel.getBurnTime(RecipeType.SMELTING);
            if (duration > 0) {
                burnTime = duration;
                burnTotal = duration;
                fuelPower = fuelPowerOf(fuel);
                fuelSoot = fuelSootOf(fuel);
                inventory.extractItem(0, 1, false);
            }
        }

        boolean nowFiring = want && burnTime > 0;
        if (nowFiring) {
            burnTime--;
            soot = Math.min(100f, soot + SOOT_PER_TICK * fuelSoot * tierSoot());
            setChanged();
        }
        if (nowFiring && chimneyTop != null && now % 6 == 0 && level instanceof ServerLevel server) {
            // fumée à la sortie du conduit : plus noire quand le brûleur est encrassé
            server.sendParticles(soot > 60f ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    chimneyTop.getX() + 0.5, chimneyTop.getY() + 1.0, chimneyTop.getZ() + 0.5,
                    1, 0.05, 0.0, 0.05, 0.01);
        }
        if (nowFiring != firing) {
            firing = nowFiring;
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(BurnerBlock.LIT) && state.getValue(BurnerBlock.LIT) != firing) {
                level.setBlock(pos, state.setValue(BurnerBlock.LIT, firing), Block.UPDATE_ALL);
            }
        }
        return nowFiring ? POWER * tierPower() * fuelPower * getEfficiency() : 0f;
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable(isCondensing() ? "container.chaudieres.condensing_burner"
                : "container.chaudieres.burner");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BurnerMenu(containerId, playerInventory, inventory, data,
                ContainerLevelAccess.create(level, worldPosition));
    }

    // ------------------------------------------------------------------ sauvegarde

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnTotal", burnTotal);
        tag.putFloat("Soot", soot);
        tag.putInt("Tier", tier);
        tag.putFloat("FuelPower", fuelPower);
        tag.putFloat("FuelSoot", fuelSoot);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        burnTime = tag.getInt("BurnTime");
        burnTotal = tag.getInt("BurnTotal");
        soot = tag.getFloat("Soot");
        tier = tag.contains("Tier") ? Math.max(1, Math.min(MAX_TIER, tag.getInt("Tier"))) : 1;
        fuelPower = tag.contains("FuelPower") ? tag.getFloat("FuelPower") : 1f;
        fuelSoot = tag.contains("FuelSoot") ? tag.getFloat("FuelSoot") : 1f;
    }
}

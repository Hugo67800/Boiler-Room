package com.chaudieres.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Source de chaleur posée contre une chaudière (brûleur à combustible, brûleur électrique...). */
public interface HeatSource {
    /**
     * Appelé à chaque tick par la chaudière voisine.
     *
     * @param wanted true si l'aquastat demande de la chaleur et que les sécurités l'autorisent
     * @return puissance thermique fournie pendant ce tick (0 si éteint)
     */
    float burn(Level level, BlockPos pos, boolean wanted);

    /** Température de l'eau de la chaudière, communiquée avant chaque tick (rendement des brûleurs à condensation, COP des pompes à chaleur). */
    default void setBoilerTemperature(float temperature) {}
}

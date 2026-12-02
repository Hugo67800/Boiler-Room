package com.chaudieres.compat;

import java.lang.reflect.Field;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Compatibilité facultative avec « Create: Electro Energetics » (mod id : electroenergetics).
 *
 * Son bloc « Resistive Heater » chauffe d'autant plus qu'il reçoit de courant (champ public {@code heat},
 * de 0 à 1). Posé contre une chaudière, il lui sert de source de chaleur, avec le courant natif du mod
 * (aucune conversion en FE). On lit ce champ par réflexion : pas de dépendance à la compilation, et
 * ton mod démarre normalement si Electro Energetics est absent.
 */
public final class ElectroEnergeticsCompat {
    private static final String HEATER_CLASS =
            "com.george_vi.electroenergetics.content.resistive_heater.ResistiveHeaterBlockEntity";

    /** Puissance thermique donnée à la chaudière par tick quand la résistance est à fond (heat = 1). */
    public static final float HEATER_POWER = 0.6f;

    private static Field heatField;
    private static boolean failed = false;

    private ElectroEnergeticsCompat() {}

    /** @return puissance thermique fournie par ce bloc s'il s'agit d'une résistance chauffante, sinon 0 */
    public static float heaterPower(BlockEntity blockEntity) {
        if (failed || !blockEntity.getClass().getName().equals(HEATER_CLASS)) {
            return 0f;
        }
        try {
            if (heatField == null) {
                heatField = blockEntity.getClass().getField("heat");
            }
            float heat = heatField.getFloat(blockEntity);
            return Math.max(0f, Math.min(1.5f, heat)) * HEATER_POWER;
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true; // structure du mod différente : on désactive l'intégration sans planter
            return 0f;
        }
    }
}

package com.chaudieres.circuit;

/**
 * Hydraulique d'un circuit de chauffage fermé.
 *
 * Volumes en mB, pressions absolues en bar. Le circuit a une capacité rigide C (chaudière, tuyaux, radiateurs).
 * L'espace libre contient un peu d'air (n_air, en mB à 1 atm) et, si présent, la chambre à gaz d'un vase
 * d'expansion (précharge 2 bar absolus) dans laquelle l'eau excédentaire peut entrer en comprimant le gaz.
 *
 * Équation d'équilibre : volume d'eau + air + eau dans le vase = capacité.
 */
public final class Hydraulics {
    /** Dilatation volumique de l'eau par °C au-dessus de 20 °C (≈ 3 % entre 20 et 85 °C). */
    public static final double EXPANSION = 0.00048;
    /** Précharge du vase d'expansion (1 bar relatif = 2 bar absolus). */
    public static final double PRECHARGE_ABS = 2.0;
    /** Volume de la chambre à gaz d'un vase d'expansion, en mB. */
    public static final double VESSEL_GAS = 1500.0;

    private Hydraulics() {}

    public static double waterVolume(double waterMb, double temperature) {
        return waterMb * (1.0 + EXPANSION * Math.max(0.0, temperature - 20.0));
    }

    /** Résout la pression absolue (bar) par dichotomie (la fonction est strictement décroissante en P). */
    public static double solvePressure(double capacity, double waterVolume, double air, double vesselGas) {
        double lo = 0.2;
        double hi = 60.0;
        for (int i = 0; i < 40; i++) {
            double mid = 0.5 * (lo + hi);
            double f = waterVolume + air / mid - capacity;
            if (vesselGas > 0.0 && mid > PRECHARGE_ABS) {
                f += vesselGas * (PRECHARGE_ABS / mid - 1.0);
            }
            if (f > 0.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return 0.5 * (lo + hi);
    }
}

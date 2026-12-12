package kete.convergence.combat;

/**
 * EXPERIMENTAL large Implosion Mortar (conv_exp_implosion_l): a fold 1.4 times the medium mortar's radius.
 */
public class ImplosionLargeOnFire extends ImplosionOnFire {
    @Override protected float scale() { return 1.4f; }
    @Override protected String feature() { return "Implosion Mortar (large)"; }
}

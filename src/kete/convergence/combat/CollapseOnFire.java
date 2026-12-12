package kete.convergence.combat;

/**
 * EXPERIMENTAL Collapse wing implosion torpedo (conv_exp_f_collapse_torp), test missions only: a larger fold
 * than the Implosion Mortar's, where the torpedo hits or runs out of flight.
 */
public class CollapseOnFire extends ImplosionOnFire {
    @Override protected float scale() { return 1.3f; }
    @Override protected String feature() { return "Collapse"; }
}

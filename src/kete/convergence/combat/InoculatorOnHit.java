package kete.convergence.combat;

/**
 * EXPERIMENTAL Inoculator parasite torpedo (conv_exp_f_inoculator_torp), test missions only: a hull hit plants
 * three lattice nodes around the impact, which pulse damage and push the ship toward resonance.
 */
public class InoculatorOnHit extends SeederOnHit {
    @Override protected float perSecond() { return 40f; }
    @Override protected float burst() { return 160f; }
    @Override protected int nodes() { return 3; }
    @Override protected String feature() { return "Inoculator"; }
}

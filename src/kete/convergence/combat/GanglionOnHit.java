package kete.convergence.combat;

/**
 * EXPERIMENTAL Ganglion wing seeder (conv_exp_f_ganglion), test missions only: weaker lattice nodes from a
 * support fighter, but half as strong again on a ship that already carries nodes ("prefers the infected").
 */
public class GanglionOnHit extends SeederOnHit {
    @Override protected float perSecond() { return 10f; }
    @Override protected float burst() { return 50f; }
    @Override protected String feature() { return "Ganglion"; }
    @Override protected float infectedMult(int existing) { return existing > 0 ? 1.5f : 1f; }
}

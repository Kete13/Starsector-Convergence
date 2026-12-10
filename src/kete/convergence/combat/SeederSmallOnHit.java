package kete.convergence.combat;

/**
 * EXPERIMENTAL small Lattice Seeder (conv_exp_seeder_s): the same nodes as the medium Seeder, at half strength,
 * so many small mounts don't out-seed one medium.
 */
public class SeederSmallOnHit extends SeederOnHit {
    @Override protected float perSecond() { return 15f; }
    @Override protected float burst() { return 60f; }
    @Override protected String feature() { return "Lattice Seeder (small)"; }
}

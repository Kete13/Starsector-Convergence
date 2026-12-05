package kete.convergence.hullmods;

import kete.convergence.AssimilationStage;

/** Stage hullmod for Converged hulls. Values in lattice.json. */
public class LatticeStageThree extends LatticeStageHullmod {
    public LatticeStageThree() {
        super(AssimilationStage.CONVERGED);
    }
}

package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnHitEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

/**
 * EXPERIMENTAL Lattice Seeder (conv_exp_seeder); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * A shot that reaches armour or hull seeds a lattice node at the impact point (see {@link LatticeNodes}): it
 * pulses energy damage for eight seconds, and the fifth node on a ship sets them all off. Shield hits seed
 * nothing. Node strength follows the firing ship's lattice reserve. Subclasses tune the node for other carriers
 * of the seed (the Ganglion wing, the Inoculator torpedo).
 */
public class SeederOnHit implements OnHitEffectPlugin {
    /** Full-potency damage per second of one node, and its burst on resonance. */
    protected float perSecond() { return 30f; }
    protected float burst() { return 120f; }
    /** Nodes seeded per hit, spread around the impact. */
    protected int nodes() { return 1; }
    protected String feature() { return "Lattice Seeder"; }
    /** Multiplier on the node when the ship already carries this many nodes. */
    protected float infectedMult(int existing) { return 1f; }

    @Override
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target, Vector2f point, boolean shieldHit,
                      ApplyDamageResultAPI result, CombatEngineAPI engine) {
        if (shieldHit || !(target instanceof ShipAPI) || projectile == null || point == null) return;
        Guard.run(feature(), () -> {
            ShipAPI ship = (ShipAPI) target;
            float k = infectedMult(LatticeNodes.on(engine, ship));
            for (int i = 0; i < nodes(); i++) {
                Vector2f at = new Vector2f(point);
                if (i > 0) {  // extra nodes land a little way in from the impact, around it
                    double a = Math.toRadians(projectile.getFacing() + 120f * i);
                    at.x += (float) Math.cos(a) * 18f;
                    at.y += (float) Math.sin(a) * 18f;
                }
                LatticeNodes.seed(engine, ship, projectile.getSource(), at, perSecond() * k, burst() * k,
                        ExperimentalShots.severed(projectile));
            }
        });
    }
}

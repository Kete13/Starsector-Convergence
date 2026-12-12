package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnHitEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * EXPERIMENTAL Synaptic Discharge (conv_exp_synaptic); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * A hit on a ship (shield or hull) jumps on as lightning to up to three more hostiles, each within CHAIN_RANGE of
 * the last, nearest first; each jump deals ARC_SHARE of the shot's damage as energy plus the same share of its
 * EMP. Fighters count as targets. Arcs respect shields like any EMP arc. The number of jumps follows the firing
 * ship's lattice reserve (three at full, at least one).
 */
public class SynapticOnHit implements OnHitEffectPlugin {
    static final int JUMPS = 3;
    static final float CHAIN_RANGE = 450f;
    static final float ARC_SHARE = 0.4f;
    static final Color FRINGE = new Color(255, 60, 80, 255);
    static final Color CORE = new Color(255, 220, 225, 255);

    @Override
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target, Vector2f point, boolean shieldHit,
                      ApplyDamageResultAPI result, CombatEngineAPI engine) {
        Guard.run("Synaptic Discharge", () -> {
            if (!(target instanceof ShipAPI) || projectile == null || projectile.getSource() == null) return;
            ShipAPI source = projectile.getSource();
            boolean sev = ExperimentalShots.severed(projectile);
            int jumps = ExperimentalShots.count(JUMPS, ExperimentalShots.potency(source, sev));
            float damage = projectile.getDamageAmount() * ARC_SHARE;
            float emp = projectile.getEmpAmount() * ARC_SHARE;
            Set<ShipAPI> struck = new HashSet<>();
            struck.add((ShipAPI) target);
            CombatEntityAPI from = target;
            Vector2f at = point;
            for (int i = 0; i < jumps; i++) {
                ShipAPI next = nearest(engine, source, at, struck);
                if (next == null) break;
                engine.spawnEmpArc(source, at, from, next, DamageType.ENERGY, damage, emp, 10000f,
                        "tachyon_lance_emp_impact", 14f, ExperimentalShots.tint(FRINGE, sev), ExperimentalShots.tint(CORE, sev));
                struck.add(next);
                from = next;
                at = next.getLocation();
            }
        });
    }

    static ShipAPI nearest(CombatEngineAPI engine, ShipAPI source, Vector2f from, Set<ShipAPI> exclude) {
        ShipAPI best = null;
        float bestDist = CHAIN_RANGE;
        List<ShipAPI> ships = new ArrayList<>(engine.getShips());
        for (ShipAPI s : ships) {
            if (s == null || exclude.contains(s) || s.isHulk() || !s.isAlive() || s.isPhased()) continue;
            if (s.getOwner() == source.getOwner() || s.getOwner() > 1) continue;
            float d = Misc.getDistance(from, s.getLocation()) - s.getCollisionRadius();
            if (d < bestDist) {
                bestDist = d;
                best = s;
            }
        }
        return best;
    }
}

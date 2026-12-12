package kete.convergence.combat;

import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.combat.listeners.DamageListener;
import com.fs.starfarer.api.input.InputEventAPI;
import kete.convergence.Guard;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EXPERIMENTAL test aid for the Target Range mission: turns every enemy ship into a target that can't move,
 * turn or fire and practically can't die (TARGET_HP hull), and reports how much damage each attacking ship deals
 * to it. Every WINDOW seconds, each player ship that hit a target shows its damage per second over that window
 * (shield, armour and hull together) above itself, and the target shows the total. A fighter's damage counts
 * for its carrier; arcs and lattice nodes count for the ship that caused them.
 *
 * The target's armour is restored every WINDOW seconds, so later readings aren't all straight to hull.
 */
public class TargetRange extends BaseEveryFrameCombatPlugin {
    static final float TARGET_HP = 1_000_000f;
    static final float WINDOW = 5f;
    static final String KEY = "conv_exp_target";
    static final Color TEXT = new Color(255, 200, 120, 255);

    private final Map<ShipAPI, Float> dealt = new HashMap<>();
    private float timer;
    private CombatEngineAPI engine;

    @Override
    public void init(CombatEngineAPI engine) {
        this.engine = engine;
    }

    @Override
    public void advance(float amount, List<InputEventAPI> events) {
        if (engine == null || engine.isPaused()) return;
        Guard.run("Target Range", () -> {
            for (ShipAPI s : engine.getShips()) {
                if (s.getOwner() == 1 && !s.isFighter() && !s.isHulk()) prepare(s);
            }
            timer += amount;
            if (timer < WINDOW) return;
            timer = 0f;
            report();
        });
    }

    private void prepare(ShipAPI target) {
        MutableShipStatsAPI stats = target.getMutableStats();
        if (!target.getCustomData().containsKey(KEY)) {
            target.setCustomData(KEY, Boolean.TRUE);
            target.setMaxHitpoints(TARGET_HP);
            target.setHitpoints(TARGET_HP);
            target.addListener(new Meter());
            stats.getMaxSpeed().modifyMult(KEY, 0f);
            stats.getAcceleration().modifyMult(KEY, 0f);
            stats.getDeceleration().modifyMult(KEY, 0f);
            stats.getMaxTurnRate().modifyMult(KEY, 0f);
            stats.getTurnAcceleration().modifyMult(KEY, 0f);
        }
        target.setHoldFire(true);
        target.getVelocity().set(0f, 0f);
        target.setAngularVelocity(0f);
        if (target.getHitpoints() < TARGET_HP * 0.5f) target.setHitpoints(TARGET_HP);
    }

    private void report() {
        float total = 0f;
        for (Map.Entry<ShipAPI, Float> e : dealt.entrySet()) {
            ShipAPI ship = e.getKey();
            float dps = e.getValue() / WINDOW;
            total += dps;
            if (engine.isEntityInPlay(ship)) {
                engine.addFloatingText(ship.getLocation(), String.format("%.0f dps", dps), 28f, TEXT, ship, 0.5f, 3f);
            }
        }
        dealt.clear();
        for (ShipAPI s : engine.getShips()) {
            if (!s.getCustomData().containsKey(KEY)) continue;
            if (total > 0f) {
                engine.addFloatingText(s.getLocation(), String.format("Total %.0f dps", total), 40f, Color.WHITE, s, 0.5f, 3f);
            }
            restoreArmor(s);
        }
    }

    private static void restoreArmor(ShipAPI s) {
        float[][] grid = s.getArmorGrid().getGrid();
        float max = s.getArmorGrid().getMaxArmorInCell();
        for (int x = 0; x < grid.length; x++) {
            for (int y = 0; y < grid[x].length; y++) s.getArmorGrid().setArmorValue(x, y, max);
        }
    }

    /** Credits damage on a target to the player ship behind it. */
    private final class Meter implements DamageListener {
        @Override
        public void reportDamageApplied(Object source, CombatEntityAPI target, ApplyDamageResultAPI r) {
            if (r == null) return;
            ShipAPI ship = attacker(source);
            if (ship == null) return;
            float d = r.getDamageToHull() + r.getTotalDamageToArmor() + r.getDamageToShields();
            Float prev = dealt.get(ship);
            dealt.put(ship, (prev == null ? 0f : prev) + d);
        }
    }

    static ShipAPI attacker(Object source) {
        ShipAPI ship = null;
        if (source instanceof DamagingProjectileAPI) ship = ((DamagingProjectileAPI) source).getSource();
        else if (source instanceof BeamAPI) ship = ((BeamAPI) source).getSource();
        else if (source instanceof ShipAPI) ship = (ShipAPI) source;
        if (ship != null && ship.isFighter() && ship.getWing() != null && ship.getWing().getSourceShip() != null) {
            ship = ship.getWing().getSourceShip();
        }
        return ship == null || ship.getOwner() != 0 ? null : ship;
    }
}

package kete.convergence.combat;

import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.EveryFrameWeaponEffectPlugin;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Impact effects for the experimental (and Severed) weapons' projectiles. Every shot ends in a small burst in its
 * own colours, so no projectile sprite just blinks out: a hit bursts where it struck, and a shot that ends without
 * hitting (it reaches the end of its range, or a weapon effect removes it, like the Bifurcation's split shots)
 * fizzles in a smaller one. Bursts scale with the shot's damage, so the Bifurcation's eighth-damage shots end in
 * little pops and the large Recursion's in a heavy flash.
 *
 * Each experimental ship weapon carries the {@link Hook} as its everyFrameEffect, which makes sure this one plugin
 * runs; the plugin watches every projectile whose spec is conv_exp_* or conv_sev_*, except those with an effect of
 * their own where they end (the Implosion Mortar's collapse, the Dormant Swarm's spores) and fighters' guns.
 */
public final class ShotImpacts extends BaseEveryFrameCombatPlugin {
    private static final String KEY = "conv_shot_impacts";
    /** At most this many shots followed at once; past it new ones end without a burst. */
    private static final int MAX = 600;

    /** The everyFrameEffect of every experimental ship weapon: keeps the impact plugin running in the battle. */
    public static final class Hook implements EveryFrameWeaponEffectPlugin {
        @Override
        public void advance(float amount, CombatEngineAPI engine, WeaponAPI weapon) {
            if (engine != null) get(engine);
        }
    }

    private static final class Shot {
        final Vector2f at = new Vector2f(), vel = new Vector2f();
        boolean done;
    }

    private CombatEngineAPI engine;
    private final Map<DamagingProjectileAPI, Shot> shots = new IdentityHashMap<>();

    static ShotImpacts get(CombatEngineAPI e) {
        Object o = e.getCustomData().get(KEY);
        if (o instanceof ShotImpacts && ((ShotImpacts) o).engine == e) return (ShotImpacts) o;
        ShotImpacts s = new ShotImpacts();
        s.engine = e;
        e.getCustomData().put(KEY, s);
        e.addPlugin(s);
        return s;
    }

    static boolean watched(String spec) {
        if (spec == null || !(spec.startsWith("conv_exp_") || spec.startsWith("conv_sev_"))) return false;
        String rest = spec.substring(9);
        return !rest.startsWith("f_") && !rest.startsWith("implosion") && !rest.equals("swarm_shot");
    }

    @Override
    public void advance(float amount, List<InputEventAPI> events) {
        if (engine == null || engine.isPaused()) return;
        Guard.run("Experimental weapon impacts", () -> {
            for (DamagingProjectileAPI p : engine.getProjectiles()) {
                if (shots.size() >= MAX) break;
                if (!shots.containsKey(p) && watched(p.getProjectileSpecId())) shots.put(p, new Shot());
            }
            for (Iterator<Map.Entry<DamagingProjectileAPI, Shot>> it = shots.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<DamagingProjectileAPI, Shot> e = it.next();
                DamagingProjectileAPI p = e.getKey();
                Shot s = e.getValue();
                boolean inPlay = engine.isEntityInPlay(p);
                if (inPlay && !p.didDamage()) {
                    s.at.set(p.getLocation());
                    s.vel.set(p.getVelocity());
                    // reaching the end of its range: burst as it starts to fade, hiding the fade
                    if (p.isFading() && !s.done) {
                        s.done = true;
                        burst(p, s.at, s.vel, false);
                    }
                    continue;
                }
                if (!s.done) burst(p, p.didDamage() ? new Vector2f(p.getLocation()) : s.at, s.vel, p.didDamage());
                it.remove();
            }
        });
    }

    /** A burst in the shot's colours at its end: larger for a hit, smaller for a shot that just ends. */
    private void burst(DamagingProjectileAPI p, Vector2f at, Vector2f vel, boolean hit) {
        float size = (float) Math.max(10.0, Math.min(44.0, 8.0 + Math.sqrt(Math.max(1f, p.getDamageAmount())) * 1.15));
        if (!hit) size *= 0.7f;
        Color fringe = colour(p);
        Vector2f drift = new Vector2f(vel);
        drift.scale(hit ? 0.05f : 0.2f);
        engine.spawnExplosion(new Vector2f(at), drift, fringe, size * (hit ? 1.6f : 1.2f), hit ? 0.35f : 0.25f);
        engine.addHitParticle(new Vector2f(at), drift, size, 1f, hit ? 0.18f : 0.12f, Color.WHITE);
        int sparks = hit ? 5 : 3;
        for (int i = 0; i < sparks; i++) {
            Vector2f v = Misc.getUnitVectorAtDegreeAngle((float) Math.random() * 360f);
            v.scale(size * (2f + (float) Math.random() * 3f));
            Vector2f.add(v, drift, v);
            engine.addSmoothParticle(new Vector2f(at), v, 3f + (float) Math.random() * 3f, 1f,
                    0.25f + (float) Math.random() * 0.25f, fringe);
        }
    }

    private static Color colour(DamagingProjectileAPI p) {
        Color c = p.getProjectileSpec() != null ? p.getProjectileSpec().getFringeColor() : null;
        if (c == null) c = ExperimentalShots.tint(ExperimentalShots.FLASH, ExperimentalShots.severed(p));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), 255);
    }
}

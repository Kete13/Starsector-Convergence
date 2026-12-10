package kete.convergence.combat;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * EXPERIMENTAL Implosion Mortar (conv_exp_implosion) and the Collapse wing's torpedo, test missions only.
 *
 * Where the shot ends, on a hit or at the end of its flight, space folds in: for PULL seconds every hostile
 * fighter and missile within RADIUS is dragged toward the centre, harder the closer it is, and then the fold
 * snaps shut, dealing CRUSH energy damage to every hostile fighter and missile within CORE. Ships are not pulled;
 * the shot's own hit is the damage they take. Pull strength and crush damage follow the firing ship's lattice
 * reserve. At most MAX_ACTIVE implosions run at once.
 */
public class ImplosionOnFire implements OnFireEffectPlugin {
    static final float RADIUS = 350f, CORE = 140f, PULL = 1.5f, PULL_ACCEL = 1100f, CRUSH = 200f;
    static final int MAX_ACTIVE = 20;
    static final Color COLOUR = new Color(90, 110, 255, 255);
    private static int active;
    private static CombatEngineAPI activeIn;  // the battle `active` counts for; a new battle starts from zero

    /** Radius multiplier, for heavier carriers of the fold (Collapse torpedo). */
    protected float scale() { return 1f; }
    protected String feature() { return "Implosion Mortar"; }

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run(feature(), () -> {
            if (projectile == null || engine == null) return;
            if (activeIn != engine) {
                activeIn = engine;
                active = 0;
            }
            ExperimentalShots.track(engine, new Shot(projectile, scale()));
        });
    }

    /** Follows the shot until it ends, then starts the implosion where it last was. */
    private static final class Shot implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final Vector2f last;
        final float scale;

        Shot(DamagingProjectileAPI shot, float scale) {
            this.shot = shot;
            this.scale = scale;
            this.last = new Vector2f(shot.getLocation());
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            boolean ended = !engine.isEntityInPlay(shot) || shot.didDamage() || shot.isFading()
                    || (shot instanceof MissileAPI && ((MissileAPI) shot).isFizzling());
            if (!ended) {
                last.set(shot.getLocation());
                return false;
            }
            if (active < MAX_ACTIVE) {
                active++;
                ExperimentalShots.track(engine, new Fold(new Vector2f(last), shot.getSource(),
                        ExperimentalShots.potency(shot.getSource()), scale));
            }
            if (engine.isEntityInPlay(shot) && !shot.didDamage()) engine.removeEntity(shot);
            return true;
        }
    }

    /** The implosion itself. */
    private static final class Fold implements ExperimentalShots.Behaviour {
        final Vector2f centre;
        final ShipAPI source;
        final float potency, radius, core;
        final int owner;
        float age, puff;

        Fold(Vector2f centre, ShipAPI source, float potency, float scale) {
            this.centre = centre;
            this.source = source;
            this.potency = potency;
            this.radius = RADIUS * scale;
            this.core = CORE * scale;
            this.owner = source == null ? 100 : source.getOwner();
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            age += amount;
            for (CombatEntityAPI e : smallCraft(engine)) {
                Vector2f to = Vector2f.sub(centre, e.getLocation(), null);
                float d = to.length();
                if (d > radius || d < 1f) continue;
                to.scale(PULL_ACCEL * potency * (1f - d / radius) * amount / d);
                Vector2f.add(e.getVelocity(), to, e.getVelocity());
            }
            puff -= amount;
            if (puff <= 0f) {  // a ring of glow drawn inward, the visible fold
                puff = 0.08f;
                for (int i = 0; i < 6; i++) {
                    double a = Math.random() * Math.PI * 2;
                    Vector2f at = new Vector2f(centre.x + (float) Math.cos(a) * radius * 0.9f,
                            centre.y + (float) Math.sin(a) * radius * 0.9f);
                    Vector2f v = Vector2f.sub(centre, at, null);
                    v.scale(1f / PULL);
                    engine.addSmoothParticle(at, v, 18f, 0.8f, PULL * 0.9f, COLOUR);
                }
            }
            if (age < PULL) return false;
            for (CombatEntityAPI e : smallCraft(engine)) {
                if (Misc.getDistance(centre, e.getLocation()) > core) continue;
                engine.applyDamage(e, e.getLocation(), CRUSH * potency, DamageType.ENERGY, 0f, true, false, source);
            }
            engine.spawnExplosion(centre, new Vector2f(), COLOUR, core * 1.6f, 0.5f);
            active = Math.max(0, active - 1);
            return true;
        }

        /** Hostile fighters and missiles. */
        List<CombatEntityAPI> smallCraft(CombatEngineAPI engine) {
            List<CombatEntityAPI> out = new ArrayList<>();
            for (ShipAPI s : engine.getShips()) {
                if (s.isFighter() && s.isAlive() && s.getOwner() != owner && !s.isPhased()) out.add(s);
            }
            for (MissileAPI m : engine.getMissiles()) {
                if (m.getOwner() != owner && !m.isFading()) out.add(m);
            }
            return out;
        }
    }
}

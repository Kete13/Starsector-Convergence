package kete.convergence.combat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.MissileAPI;
import com.fs.starfarer.api.combat.OnFireEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;

/**
 * EXPERIMENTAL Implosion Mortar (conv_exp_implosion) and the Collapse wing's torpedo; built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * Where the shot ends, on a hit or at the end of its flight, space folds in: for PULL seconds every hostile
 * fighter and missile within RADIUS is dragged toward the centre, harder the closer it is, and then the fold
 * snaps shut, dealing CRUSH energy damage to every hostile fighter and missile within CORE. Ships are not pulled;
 * the shot's own hit is the damage they take. Pull strength and crush damage follow the firing ship's lattice
 * reserve. At most MAX_ACTIVE implosions run at once. Drawn with the effects sheet's implosion spiral and
 * shockwave ring (see {@link Rings}).
 */
public class ImplosionOnFire implements OnFireEffectPlugin {
    static final float RADIUS = 350f, CORE = 140f, PULL = 1.5f, PULL_ACCEL = 1100f, CRUSH = 300f;
    static final int MAX_ACTIVE = 20;
    static final Color FLASH = new Color(255, 90, 110, 255);
    /** Seconds the shockwave ring takes to burst outward after the fold snaps shut. */
    static final float SHOCK = 0.45f;
    /** The ripple after the snap, like a sound wave: RIPPLES clean, round wavefronts (ripple_ring.png), evenly
     *  RIPPLE_GAP apart, each running out at a steady speed to RIPPLE_REACH × the fold's radius over RIPPLE_TIME and
     *  fading as it goes. */
    static final int RIPPLES = 4;
    static final float RIPPLE_GAP = 0.12f, RIPPLE_TIME = 0.9f, RIPPLE_REACH = 1.6f;
    static final Color WAVE = new Color(255, 120, 135, 255);
    static final float AFTER = Math.max(SHOCK, (RIPPLES - 1) * RIPPLE_GAP + RIPPLE_TIME);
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
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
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
                boolean sev = ExperimentalShots.severed(shot);
                ExperimentalShots.track(engine, new Fold(new Vector2f(last), shot.getSource(),
                        ExperimentalShots.potency(shot.getSource(), sev), scale, sev));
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
        final boolean severed;   // a Severed mortar's fold is drawn green
        float age;
        boolean drawn;

        Fold(Vector2f centre, ShipAPI source, float potency, float scale, boolean severed) {
            this.severed = severed;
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
            if (!drawn) {
                drawn = true;
                Rings.get(engine).add(this);
            }
            if (age < PULL) return false;
            for (CombatEntityAPI e : smallCraft(engine)) {
                if (Misc.getDistance(centre, e.getLocation()) > core) continue;
                engine.applyDamage(e, e.getLocation(), CRUSH * potency, DamageType.HIGH_EXPLOSIVE, 0f, true, false, source);
            }
            engine.addHitParticle(new Vector2f(centre), new Vector2f(), core * 1.4f, 1f, 0.2f, ExperimentalShots.tint(FLASH, severed));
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

    /**
     * Draws the folds with the effects sheet's rings (both additive): during the pull the implosion spiral
     * (implosion_ring, R2) fades in at the fold's full radius, turning ever faster as it tightens to a third of
     * that; when it snaps shut the shockwave ring (shockwave_ring, R1) bursts from the core outward and fades.
     */
    static final class Rings extends BaseCombatLayeredRenderingPlugin {
        static final String KEY = "conv_exp_implosion_rings";
        final List<Fold> folds = new ArrayList<>();
        CombatEngineAPI engine;
        SpriteAPI spiral, shock, wave, spiralSev, shockSev;

        static Rings get(CombatEngineAPI e) {
            Object o = e.getCustomData().get(KEY);
            if (o instanceof Rings && ((Rings) o).engine == e) return (Rings) o;
            Rings r = new Rings();
            r.engine = e;
            e.getCustomData().put(KEY, r);
            e.addLayeredRenderingPlugin(r);
            return r;
        }

        void add(Fold f) {
            if (folds.size() < MAX_ACTIVE * 2) folds.add(f);
        }

        @Override
        public void advance(float amount) {
            if (engine == null || engine.isPaused()) return;
            // a fold stops advancing when it snaps; the shockwave runs on here
            for (Iterator<Fold> it = folds.iterator(); it.hasNext(); ) {
                Fold f = it.next();
                if (f.age >= PULL) f.age += amount;
                if (f.age >= PULL + AFTER) it.remove();
            }
        }

        /** Diameter of a wavefront t (0..1) through its run: steady speed, from the core outward. */
        static float ripple(Fold f, float t) {
            float from = f.core * 1.2f, to = f.radius * 2f * RIPPLE_REACH;
            return from + (to - from) * t;
        }

        @Override
        public float getRenderRadius() {
            return Float.MAX_VALUE;
        }

        @Override
        public EnumSet<CombatEngineLayers> getActiveLayers() {
            return EnumSet.of(CombatEngineLayers.ABOVE_SHIPS_AND_MISSILES_LAYER);
        }

        @Override
        public void render(CombatEngineLayers layer, ViewportAPI viewport) {
            Guard.run("Implosion Mortar", () -> {
                if (folds.isEmpty()) return;
                if (spiral == null || shock == null || wave == null || spiralSev == null || shockSev == null) {
                    spiral = Global.getSettings().getSprite("conv_exp", "implosion_ring");
                    shock = Global.getSettings().getSprite("conv_exp", "shockwave_ring");
                    wave = Global.getSettings().getSprite("conv_exp", "ripple_ring");
                    spiralSev = Global.getSettings().getSprite("conv_exp", "implosion_ring_sev");
                    shockSev = Global.getSettings().getSprite("conv_exp", "shockwave_ring_sev");
                    if (spiral == null || shock == null || wave == null || spiralSev == null || shockSev == null) return;
                }
                for (Fold f : folds) {
                    SpriteAPI spiral = f.severed ? spiralSev : this.spiral;
                    SpriteAPI shock = f.severed ? shockSev : this.shock;
                    if (!viewport.isNearViewport(f.centre, f.radius * RIPPLE_REACH * 1.1f)) continue;
                    if (f.age < PULL) {
                        float t = f.age / PULL;
                        float size = f.radius * 2.2f * (1f - 0.65f * t * t);
                        spiral.setAdditiveBlend();
                        spiral.setSize(size, size);
                        // turning, a little faster as it tightens (the spiral's arms sweep inward when turned this way)
                        spiral.setAngle(-(40f * f.age + 50f * f.age * f.age));
                        spiral.setAlphaMult(Math.min(1f, t / 0.15f) * (0.75f + 0.25f * t));
                        spiral.renderAtCenter(f.centre.x, f.centre.y);
                    } else {
                        float after = f.age - PULL;
                        shock.setAdditiveBlend();
                        if (after < SHOCK) {  // the snap: a bright ring bursting from the core
                            float t = after / SHOCK;
                            float size = f.core * (0.6f + 2.4f * (1f - (1f - t) * (1f - t)));
                            shock.setSize(size, size);
                            shock.setAngle(0f);
                            shock.setAlphaMult(1f - t);
                            shock.renderAtCenter(f.centre.x, f.centre.y);
                        }
                        wave.setAdditiveBlend();
                        wave.setColor(ExperimentalShots.tint(WAVE, f.severed));
                        wave.setAngle(0f);
                        for (int i = 0; i < RIPPLES; i++) {  // the ripple: even, round wavefronts running outward
                            float t = (after - i * RIPPLE_GAP) / RIPPLE_TIME;
                            if (t < 0f || t > 1f) continue;
                            float size = ripple(f, t);
                            wave.setSize(size, size);
                            wave.setAlphaMult((1f - t) * (1f - 0.15f * i));
                            wave.renderAtCenter(f.centre.x, f.centre.y);
                        }
                    }
                }
            });
        }
    }
}

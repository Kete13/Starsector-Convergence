package kete.convergence.combat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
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
 * EXPERIMENTAL Dormant Swarm (conv_exp_swarm); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * Each shot flies for DEPLOY seconds, unless it hits something first, then goes dormant: it becomes a drifting
 * spore that coasts to a stop and waits up to LIFETIME seconds. When a hostile ship or fighter comes within WAKE,
 * the spore wakes and launches itself at it as a fast shot carrying the original damage, scaled by the firing
 * ship's lattice reserve at the moment it was fired. Unwoken spores fade away. Drawn with the effects sheet's
 * swarm sprites: S1 (swarm_dormant) for the shot and the tumbling dormant spore, S2 (swarm_active) for the woken
 * shot. Spores are drawn effects and can't
 * be shot down. At most MAX_SPORES exist in a battle; past that, shots just fly on.
 */
public class SwarmOnFire implements OnFireEffectPlugin {
    static final float DEPLOY = 0.45f, LIFETIME = 12f, WAKE = 450f, DRAG = 1.6f;
    static final int MAX_SPORES = 60;
    static final String WAKE_WEAPON = "conv_exp_swarm_wake";  // hidden weapon: the woken spore's fast shot
    static final String KEY = "conv_exp_swarm";
    static final Color GLOW = new Color(255, 70, 90, 255);
    /** On-screen size of a dormant spore (the effects sheet's S1, swarm_dormant.png). */
    static final float SPORE_SIZE = 22f;

    @Override
    public void onFire(DamagingProjectileAPI projectile, WeaponAPI weapon, CombatEngineAPI engine) {
        if (ExperimentalShots.ignore(projectile)) return;
        Guard.run("Dormant Swarm", () -> {
            if (projectile == null || weapon == null || engine == null) return;
            ExperimentalShots.link(projectile, weapon);  // Severed off-lattice: half damage
            ExperimentalShots.track(engine, new Deploy(projectile, weapon));
        });
    }

    private static final class Deploy implements ExperimentalShots.Behaviour {
        final DamagingProjectileAPI shot;
        final WeaponAPI weapon;

        Deploy(DamagingProjectileAPI shot, WeaponAPI weapon) {
            this.shot = shot;
            this.weapon = weapon;
        }

        @Override
        public boolean advance(float amount, CombatEngineAPI engine) {
            if (!ExperimentalShots.flying(engine, shot)) return true;
            if (shot.getElapsed() < DEPLOY) return false;
            Field f = Field.get(engine);
            if (f.spores.size() >= MAX_SPORES) return true;
            f.spores.add(new Spore(shot.getSource(), weapon, new Vector2f(shot.getLocation()),
                    new Vector2f(shot.getVelocity()), shot.getDamageAmount()
                    * ExperimentalShots.potency(shot.getSource(), ExperimentalShots.severed(weapon))));
            engine.removeEntity(shot);
            return true;
        }
    }

    private static final class Spore {
        final ShipAPI source;
        final WeaponAPI weapon;
        final Vector2f at, vel;
        final float damage;
        final float spin = (float) Math.random() * 360f, turn = 20f + (float) Math.random() * 30f;
        float age;

        Spore(ShipAPI source, WeaponAPI weapon, Vector2f at, Vector2f vel, float damage) {
            this.source = source;
            this.weapon = weapon;
            this.at = at;
            this.vel = vel;
            this.damage = damage;
        }
    }

    /** All dormant spores in the battle: drifts, wakes and draws them. */
    static final class Field extends BaseCombatLayeredRenderingPlugin {
        final List<Spore> spores = new ArrayList<>();
        CombatEngineAPI engine;
        SpriteAPI sprite, sprite_sev, glow;
        float scan;

        static Field get(CombatEngineAPI e) {
            Object o = e.getCustomData().get(KEY);
            if (o instanceof Field && ((Field) o).engine == e) return (Field) o;
            Field f = new Field();
            f.engine = e;
            e.getCustomData().put(KEY, f);
            e.addLayeredRenderingPlugin(f);
            return f;
        }

        @Override
        public void advance(float amount) {
            if (engine == null || engine.isPaused()) return;
            Guard.run("Dormant Swarm", () -> {
                scan -= amount;
                boolean look = scan <= 0f;
                if (look) scan = 0.1f;
                float drag = Math.max(0f, 1f - DRAG * amount);
                for (Iterator<Spore> it = spores.iterator(); it.hasNext(); ) {
                    Spore s = it.next();
                    s.age += amount;
                    s.vel.scale(drag);
                    s.at.x += s.vel.x * amount;
                    s.at.y += s.vel.y * amount;
                    if (s.age >= LIFETIME || s.source == null) {
                        it.remove();
                        continue;
                    }
                    if (!look) continue;
                    ShipAPI prey = nearestHostile(s);
                    if (prey == null) continue;
                    DamagingProjectileAPI p = ExperimentalShots.spawnAs(engine, s.source, s.weapon,
                            ExperimentalShots.sibling(s.weapon, WAKE_WEAPON), s.at,
                            Misc.getAngleInDegrees(s.at, prey.getLocation()), new Vector2f(), s.damage);
                    if (p != null) ExperimentalShots.flash(engine, s.at, 18f, ExperimentalShots.severed(s.weapon));
                    it.remove();
                }
            });
        }

        ShipAPI nearestHostile(Spore s) {
            ShipAPI best = null;
            float bestDist = WAKE;
            for (ShipAPI ship : engine.getShips()) {
                if (ship.isHulk() || !ship.isAlive() || ship.isPhased()) continue;
                if (ship.getOwner() == s.source.getOwner() || ship.getOwner() > 1) continue;
                float d = Misc.getDistance(s.at, ship.getLocation()) - ship.getCollisionRadius();
                if (d < bestDist) {
                    bestDist = d;
                    best = ship;
                }
            }
            return best;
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
            Guard.run("Dormant Swarm", () -> {
                if (spores.isEmpty()) return;
                if (sprite == null || sprite_sev == null || glow == null) {
                    sprite = Global.getSettings().getSprite("conv_exp", "swarm_dormant");
                    sprite_sev = Global.getSettings().getSprite("conv_exp", "swarm_dormant_sev");
                    glow = Global.getSettings().getSprite("conv_exp", "node");
                    if (sprite == null || sprite_sev == null || glow == null) return;
                }
                float t = engine.getTotalElapsedTime(false);
                for (Spore s : spores) {
                    if (!viewport.isNearViewport(s.at, 40f)) continue;
                    float pulse = 0.6f + 0.4f * (float) Math.sin(t * 3f + s.age * 2f);
                    float fade = Math.min(1f, Math.min(s.age / 0.3f, (LIFETIME - s.age) / 1.5f));
                    // the spore itself, slowly tumbling as it drifts (green from a Severed swarm)
                    boolean sev = ExperimentalShots.severed(s.weapon);
                    SpriteAPI body = sev ? sprite_sev : sprite;
                    body.setNormalBlend();
                    body.setSize(SPORE_SIZE, SPORE_SIZE);
                    body.setAngle(s.spin + s.turn * s.age);
                    body.setAlphaMult(fade);
                    body.renderAtCenter(s.at.x, s.at.y);
                    // its eye, breathing while it waits
                    glow.setAdditiveBlend();
                    glow.setSize(14f * pulse, 14f * pulse);
                    glow.setColor(ExperimentalShots.tint(GLOW, sev));
                    glow.setAlphaMult(fade * pulse * 0.7f);
                    glow.renderAtCenter(s.at.x, s.at.y);
                }
            });
        }
    }
}

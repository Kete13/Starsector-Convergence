package kete.convergence.combat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.OnHitEffectPlugin;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.EnumSet;

/**
 * EXPERIMENTAL Recursion Cannon (conv_exp_recursion); built into Bound and Converged hulls (tools/convergence_loadout.py), never sold or dropped.
 *
 * When a shot hits a ship, four fragments break away from the impact, fly outward and curve back into the same
 * point on the target, each dealing 15% of the shot's damage. They move with the target, so they come back to
 * where the shot landed even if it turns. Fragments are drawn effects, not projectiles: they can't be shot down
 * and can never trigger another recursion. Their damage respects shields (a raised shield over the point takes
 * it), skips a phased target, and stops if the target dies. At most MAX_ACTIVE recursions run at once.
 * Fragment damage scales with the firing ship's lattice reserve (ExperimentalShots.potency).
 */
public class RecursionOnHit implements OnHitEffectPlugin {
    static final int FRAGMENTS = 4;
    static final float FRAGMENT_SHARE = 0.15f;
    static final float FLIGHT = 0.75f;      // seconds out and back
    static final float REACH = 110f;        // how far the fragments swing out
    static final int MAX_ACTIVE = 24;
    static final float SHARD_SCALE = 0.6f;  // shards are drawn at 60% of the sprite's size
    static final float SHARD_W = 18f, SHARD_H = 40f;
    private static final Color RED = new Color(255, 65, 85, 220);
    private static int active;

    @Override
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target, Vector2f point, boolean shieldHit,
                      ApplyDamageResultAPI result, CombatEngineAPI engine) {
        Guard.run("Recursion Cannon", () -> {
            if (!(target instanceof ShipAPI) || projectile == null || projectile.getSource() == null || engine == null) return;
            ShipAPI ship = (ShipAPI) target;
            if (!ship.isAlive() || ship.getOwner() == projectile.getSource().getOwner()) return;
            if (active >= MAX_ACTIVE) return;
            active++;
            boolean sev = ExperimentalShots.severed(projectile);
            engine.addLayeredRenderingPlugin(new Recursion(ship, projectile.getSource(), point,
                    projectile.getDamageAmount() * FRAGMENT_SHARE * ExperimentalShots.potency(projectile.getSource(), sev),
                    projectile.getFacing(), sev));
        });
    }

    /** Four fragments out and back into one impact point; draws itself and deals the damage when they land. */
    private static final class Recursion extends BaseCombatLayeredRenderingPlugin {
        final ShipAPI target, source;
        final Vector2f offset;     // impact point relative to the target, unrotated
        final float facingAtHit;   // target facing when hit, to keep the point fixed on the hull
        final float damage, heading;
        final boolean severed;     // green shards from a Severed cannon
        float age;
        boolean done;
        SpriteAPI shard;

        Recursion(ShipAPI target, ShipAPI source, Vector2f point, float damage, float heading, boolean severed) {
            this.severed = severed;
            this.target = target;
            this.source = source;
            this.damage = damage;
            this.heading = heading;
            this.facingAtHit = target.getFacing();
            this.offset = Vector2f.sub(point, target.getLocation(), null);
        }

        /** The impact point now, following the target's movement and turning. */
        Vector2f impact() {
            double turn = Math.toRadians(target.getFacing() - facingAtHit);
            float c = (float) Math.cos(turn), s = (float) Math.sin(turn);
            return new Vector2f(target.getLocation().x + offset.x * c - offset.y * s,
                    target.getLocation().y + offset.x * s + offset.y * c);
        }

        /**
         * Fragment i at time t (0..1): out along a petal and back to the centre. Alternate fragments curve the
         * opposite way, so two sweep clockwise and two anticlockwise.
         */
        Vector2f fragment(int i, float t, Vector2f centre) {
            float spin = i % 2 == 0 ? 1f : -1f;
            double a = Math.toRadians(heading + 180f) + (i - (FRAGMENTS - 1) / 2f) * 0.9 + spin * t * Math.PI * 0.8;
            float r = REACH * (float) Math.sin(Math.PI * t);
            return new Vector2f(centre.x + r * (float) Math.cos(a), centre.y + r * (float) Math.sin(a));
        }

        @Override
        public void advance(float amount) {
            Guard.run("Recursion Cannon", () -> {
                CombatEngineAPI engine = Global.getCombatEngine();
                if (engine == null || done || engine.isPaused()) return;
                if (!target.isAlive() || !engine.isEntityInPlay(target)) { finish(); return; }
                age += amount;
                if (entity != null) entity.getLocation().set(impact());
                if (age >= FLIGHT) {
                    if (!target.isPhased()) {
                        Vector2f at = impact();
                        for (int i = 0; i < FRAGMENTS; i++) {
                            // not bypassing shields: a shield raised over the point takes the hit
                            engine.applyDamage(target, at, damage, DamageType.KINETIC, 0f, false, false, source);
                        }
                        engine.addHitParticle(at, target.getVelocity(), 60f, 1f, 0.2f, ExperimentalShots.tint(RED, severed));
                    }
                    finish();
                }
            });
        }

        void finish() {
            if (done) return;
            done = true;
            active = Math.max(0, active - 1);
        }

        @Override
        public boolean isExpired() {
            return done;
        }

        @Override
        public float getRenderRadius() {
            return REACH + 100f;
        }

        @Override
        public EnumSet<CombatEngineLayers> getActiveLayers() {
            return EnumSet.of(CombatEngineLayers.ABOVE_SHIPS_AND_MISSILES_LAYER);
        }

        @Override
        public void render(CombatEngineLayers layer, ViewportAPI viewport) {
            Guard.run("drawing the Recursion Cannon", () -> {
                if (done || target == null) return;
                if (shard == null) {
                    shard = Global.getSettings().getSprite("conv_exp", ExperimentalShots.sprite("shard", severed));
                    if (shard == null) return;
                    // from the image's fixed pixel size (shard.png is 18 x 40), so the scale can't compound
                    shard.setSize(SHARD_W * SHARD_SCALE, SHARD_H * SHARD_SCALE);
                }
                float t = Math.min(1f, age / FLIGHT);
                Vector2f centre = impact();
                float fade = viewport.getAlphaMult() * (t < 0.1f ? t / 0.1f : 1f);
                shard.setAdditiveBlend();
                shard.setColor(Color.WHITE);
                for (int i = 0; i < FRAGMENTS; i++) {
                    Vector2f p = fragment(i, t, centre);
                    Vector2f ahead = fragment(i, Math.min(1f, t + 0.02f), centre);
                    float angle = (float) Math.toDegrees(Math.atan2(ahead.y - p.y, ahead.x - p.x)) - 90f;
                    shard.setAngle(angle);
                    shard.setAlphaMult(fade);
                    shard.renderAtCenter(p.x, p.y);
                }
            });
        }
    }
}

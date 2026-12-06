package kete.convergence.combat;

import com.fs.starfarer.api.combat.*;
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI;
import org.lwjgl.util.vector.Vector2f;
import java.awt.Color;

/** Experimental: secondary strikes are scripted, not interceptable missiles. */
public class RecursionOnHit implements OnHitEffectPlugin {
    private static final Color RED = new Color(255, 65, 85, 220);
    public void onHit(DamagingProjectileAPI projectile, CombatEntityAPI target,
                      Vector2f point, boolean shieldHit, ApplyDamageResultAPI result,
                      CombatEngineAPI engine) {
        if (!(target instanceof ShipAPI) || projectile.getSource() == null) return;
        ShipAPI ship = (ShipAPI) target;
        if (!ship.isAlive() || ship.getOwner() == projectile.getSource().getOwner()) return;
        engine.addPlugin(new ReturnStrike(ship, projectile.getSource(), point,
                projectile.getDamageAmount() * 0.15f));
    }

    private static class ReturnStrike extends BaseEveryFrameCombatPlugin {
        final ShipAPI target, source;
        final Vector2f offset;
        final float damage;
        float age;
        ReturnStrike(ShipAPI target, ShipAPI source, Vector2f point, float damage) {
            this.target = target; this.source = source; this.damage = damage;
            offset = Vector2f.sub(point, target.getLocation(), null);
        }
        @Override public void advance(float amount, java.util.List<com.fs.starfarer.api.input.InputEventAPI> events) {
            CombatEngineAPI engine = com.fs.starfarer.api.Global.getCombatEngine();
            if (engine == null || engine.isPaused()) return;
            if (!target.isAlive() || !engine.isEntityInPlay(target)) { engine.removePlugin(this); return; }
            age += amount;
            float t = Math.min(1f, age / 0.75f);
            float radius = 110f * (float)Math.sin(Math.PI * t);
            Vector2f center = Vector2f.add(target.getLocation(), offset, null);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + t * Math.PI * 0.8;
                Vector2f p = new Vector2f(center.x + radius * (float)Math.cos(a),
                                          center.y + radius * (float)Math.sin(a));
                engine.addHitParticle(p, new Vector2f(), 8f, 0.8f, 0.09f, RED);
                if (t >= 1f && !target.isPhased()) {
                    engine.applyDamage(target, center, damage, DamageType.ENERGY, 0f, false, false, source);
                }
            }
            if (t >= 1f) engine.removePlugin(this);
        }
    }
}

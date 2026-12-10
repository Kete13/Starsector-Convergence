package kete.convergence.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.BeamAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.listeners.DamageDealtModifier;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.LatticeConfig;
import org.lwjgl.util.vector.Vector2f;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Convergence weapons (built into Bound and Converged hulls) hurt hull and armour more than
 * vanilla ones, and leave a burn behind. Attached by the stage hullmods as a damage listener on
 * the firing ship, so it covers every Convergence weapon (projectile or beam) without touching
 * each weapon's own data.
 *
 * Shield hits are left alone: the bonus and the burn only apply to hits that reach armour or hull.
 * The burn is dealt through the combat engine, ignoring shields, over a few seconds; it is not
 * counted as a Convergence weapon hit itself, so it cannot feed back into more burn.
 */
public class ConvergenceWeapons implements DamageDealtModifier {
    public static final String ID = "conv_weapon_damage";
    static final String WEAPON_PREFIX = "conv_";
    static final String ENGINE_KEY = "conv_burn_plugin";

    /** Gives the ship the listener if it lacks it. */
    public static void attach(ShipAPI ship) {
        if (ship != null && !ship.hasListenerOfClass(ConvergenceWeapons.class)) ship.addListener(new ConvergenceWeapons());
    }

    @Override
    public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
        if (shieldHit || target == null || damage == null) return null;
        WeaponAPI weapon = weaponOf(param);
        if (!isConvergence(weapon)) return null;
        // a starving lattice (empty reserve) weakens the bonus and the burn
        float k = LatticeReserve.bonusMult(weapon.getShip());
        float mult = 1f + (LatticeConfig.weaponHullArmorMult - 1f) * k;
        damage.getModifier().modifyMult(ID, mult);
        if (target instanceof ShipAPI && weapon.getShip() != null) {
            float burn = damage.getDamage() * LatticeConfig.weaponBurnFraction * k * mult;
            if (param instanceof BeamAPI) {
                // a beam's damage is per second and it ticks many times a second: hold a steady burn at that rate
                Burns.get().add((ShipAPI) target, point, burn, false, weapon.getShip());
            } else {
                // a shot adds its burn on top of any already running, spread over the burn's duration
                Burns.get().add((ShipAPI) target, point, burn / Math.max(0.1f, LatticeConfig.weaponBurnSeconds), true, weapon.getShip());
            }
        }
        return ID;
    }

    static WeaponAPI weaponOf(Object param) {
        if (param instanceof DamagingProjectileAPI) return ((DamagingProjectileAPI) param).getWeapon();
        if (param instanceof BeamAPI) return ((BeamAPI) param).getWeapon();
        return null;
    }

    static boolean isConvergence(WeaponAPI w) {
        // experimental and Severed weapons (conv_exp_, conv_sev_) are balanced on their own and skip the bonus and burn
        return w != null && w.getId() != null && w.getId().startsWith(WEAPON_PREFIX)
                && !w.getId().startsWith("conv_exp_") && !w.getId().startsWith("conv_sev_");
    }

    /** All burns in the current battle, ticked by one engine plugin. */
    static final class Burns extends BaseEveryFrameCombatPlugin {
        private static final float TICK = 0.5f;

        private static final class Burn {
            final ShipAPI target;
            final ShipAPI source;
            final Vector2f local; // hit point in the target's own frame
            float remaining, perSecond;
            Burn(ShipAPI target, ShipAPI source, Vector2f local, float perSecond, float seconds) {
                this.target = target;
                this.source = source;
                this.local = local;
                this.perSecond = perSecond;
                this.remaining = seconds;
            }
        }

        private final Map<ShipAPI, Burn> burns = new LinkedHashMap<>();
        private float tick;
        private CombatEngineAPI engine;

        static Burns get() {
            CombatEngineAPI e = Global.getCombatEngine();
            Object o = e.getCustomData().get(ENGINE_KEY);
            if (o instanceof Burns && ((Burns) o).engine == e) return (Burns) o;
            Burns b = new Burns();
            b.engine = e;
            e.getCustomData().put(ENGINE_KEY, b);
            e.addPlugin(b);
            return b;
        }

        /** @param stack true: add to a running burn up to the cap; false: raise it to this rate (beams) */
        void add(ShipAPI target, Vector2f point, float perSecond, boolean stack, ShipAPI source) {
            if (perSecond <= 0f || LatticeConfig.weaponBurnSeconds <= 0f) return;
            float seconds = LatticeConfig.weaponBurnSeconds;
            Vector2f local = point == null ? new Vector2f() : Misc.rotateAroundOrigin(
                    Vector2f.sub(point, target.getLocation(), null), -target.getFacing());
            Burn b = burns.get(target);
            if (b == null) {
                burns.put(target, new Burn(target, source, local, perSecond, seconds));
                return;
            }
            // a new hit refreshes the burn and, for shots, adds to it up to the cap
            if (stack) {
                float cap = perSecond * Math.max(1f, LatticeConfig.weaponBurnStackCap);
                b.perSecond = Math.min(b.perSecond + perSecond, Math.max(cap, b.perSecond));
            } else {
                b.perSecond = Math.max(b.perSecond, perSecond);
            }
            b.remaining = seconds;
            b.local.set(local);
        }

        @Override
        public void advance(float amount, List<InputEventAPI> events) {
            kete.convergence.Guard.run("Convergence weapon effects", () -> advanceGuarded(amount, events));
        }

        private void advanceGuarded(float amount, List<InputEventAPI> events) {
            if (engine == null || engine.isPaused() || burns.isEmpty()) return;
            tick += amount;
            if (tick < TICK) return;
            float dt = tick;
            tick = 0f;
            for (Iterator<Burn> it = burns.values().iterator(); it.hasNext(); ) {
                Burn b = it.next();
                if (!b.target.isAlive() || !engine.isEntityInPlay(b.target)) {
                    it.remove();
                    continue;
                }
                float step = Math.min(dt, b.remaining);
                Vector2f p = Misc.rotateAroundOrigin(new Vector2f(b.local), b.target.getFacing());
                Vector2f.add(p, b.target.getLocation(), p);
                // ignores shields; armour still absorbs part of it, so a burn is hull and armour damage
                engine.applyDamage(b.target, p, b.perSecond * step, DamageType.ENERGY, 0f, true, false, b.source, false);
                b.remaining -= step;
                if (b.remaining <= 0f) it.remove();
            }
        }
    }
}

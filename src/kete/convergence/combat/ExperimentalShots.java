package kete.convergence.combat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import kete.convergence.Guard;
import kete.convergence.hullmods.LatticeReserve;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * EXPERIMENTAL weapons (built into Bound and Converged hulls): one engine plugin that follows projectiles fired by the
 * experimental weapons and runs their in-flight behaviour (splitting, echoes, re-targeting).
 *
 * Projectiles this class spawns never start a new behaviour of their own: {@link #spawning} is set while they
 * are created and each is remembered as a child afterwards, and the weapons' onFire effects ignore both
 * (see {@link #ignore}), whether the game calls onFire during the spawn or later. Only children that a
 * behaviour tracks itself (a split's next generation, a hunter's next pass) keep going, and each of those
 * counts down to a fixed limit. At most MAX_TRACKED behaviours run at once; past that, new shots just fly
 * as ordinary projectiles.
 *
 * Every experimental effect is powered by the firing ship's lattice reserve: see {@link #potency}.
 */
public final class ExperimentalShots extends BaseEveryFrameCombatPlugin {
    static final String KEY = "conv_exp_shots";
    static final int MAX_TRACKED = 300;
    static final Color FLASH = new Color(255, 70, 90, 255);

    /** True while this class is spawning a projectile, so onFire effects don't treat it as a new shot. */
    static boolean spawning;
    /** Projectiles spawned here; weak, so they're forgotten once the game drops them. */
    private static final Set<DamagingProjectileAPI> children =
            Collections.newSetFromMap(new WeakHashMap<DamagingProjectileAPI, Boolean>());

    /** True if an onFire call is for a projectile this class spawned, which must not start a behaviour. */
    static boolean ignore(DamagingProjectileAPI p) {
        return spawning || (p != null && children.contains(p));
    }

    /** One projectile's behaviour; advance returns true when it is finished. */
    interface Behaviour {
        boolean advance(float amount, CombatEngineAPI engine);
    }

    private final List<Behaviour> active = new ArrayList<>();
    private final List<Behaviour> added = new ArrayList<>();
    private CombatEngineAPI engine;

    static ExperimentalShots get(CombatEngineAPI e) {
        Object o = e.getCustomData().get(KEY);
        if (o instanceof ExperimentalShots && ((ExperimentalShots) o).engine == e) return (ExperimentalShots) o;
        ExperimentalShots s = new ExperimentalShots();
        s.engine = e;
        e.getCustomData().put(KEY, s);
        e.addPlugin(s);
        return s;
    }

    /** Starts following a behaviour, unless the cap is reached. */
    static void track(CombatEngineAPI e, Behaviour b) {
        if (e == null || b == null) return;
        ExperimentalShots s = get(e);
        if (s.active.size() + s.added.size() >= MAX_TRACKED) return;
        s.added.add(b);
    }

    @Override
    public void advance(float amount, List<InputEventAPI> events) {
        if (engine == null || engine.isPaused()) return;
        Guard.run("Experimental weapons", () -> {
            active.addAll(added);
            added.clear();
            for (Iterator<Behaviour> it = active.iterator(); it.hasNext(); ) {
                if (it.next().advance(amount, engine)) it.remove();
            }
        });
    }

    /** Potency of a ship with no lattice reserve (Taken hulls, unconverted ships). */
    static final float NO_RESERVE = 0.5f;
    /**
     * Severed weapons (conv_sev_*, recovered at the Galatia Academy) on a ship with no lattice reserve: effects at
     * OFF_LATTICE and every shot or beam at OFF_LATTICE_DAMAGE of its damage ({@link #link}).
     */
    public static final float OFF_LATTICE = 0.1f, OFF_LATTICE_DAMAGE = 0.5f;
    public static final String EXP = "conv_exp_", SEV = "conv_sev_";
    static final String OFF_LATTICE_KEY = "conv_sev_off_lattice";
    /** Potency at an empty reserve; it rises linearly to 1 at a full one. */
    static final float EMPTY_RESERVE = 0.35f;

    /**
     * How strongly a ship's experimental effects work, 0..1, from its lattice reserve: 1 at a full reserve,
     * falling linearly to EMPTY_RESERVE as it drains. Ships without a reserve (Taken, unconverted) work at
     * NO_RESERVE. A fighter uses its carrier's reserve. Each weapon decides what potency scales (fragment
     * damage, number of splits, heal, pull...).
     */
    public static float potency(ShipAPI ship) {
        return potency(ship, false);
    }

    /** As {@link #potency(ShipAPI)}; a Severed weapon on a ship without a reserve works at only OFF_LATTICE. */
    public static float potency(ShipAPI ship, boolean severed) {
        LatticeReserve.Live r = LatticeReserve.peek(lattice(ship));
        if (r == null || r.capacity <= 0f) return severed ? OFF_LATTICE : NO_RESERVE;
        return EMPTY_RESERVE + (1f - EMPTY_RESERVE) * r.level();
    }

    /** The ship whose lattice powers this one's weapons: a fighter's carrier, otherwise the ship itself. */
    static ShipAPI lattice(ShipAPI ship) {
        if (ship != null && ship.isFighter() && ship.getWing() != null && ship.getWing().getSourceShip() != null) {
            return ship.getWing().getSourceShip();
        }
        return ship;
    }

    /** True if the ship (or a fighter's carrier) has no lattice reserve to power a Severed weapon. */
    static boolean offLattice(ShipAPI ship) {
        LatticeReserve.Live r = LatticeReserve.peek(lattice(ship));
        return r == null || r.capacity <= 0f;
    }

    // ---- Severed family: conv_sev_ weapons are the experimental ones in green, recovered at the Academy ----

    static boolean severed(String id) {
        return id != null && id.startsWith(SEV);
    }

    static boolean severed(WeaponAPI w) {
        return w != null && severed(w.getId());
    }

    static boolean severed(DamagingProjectileAPI p) {
        return p != null && (severed(p.getProjectileSpecId()) || severed(p.getWeapon()));
    }

    /** A helper weapon (echo, woken spore, seeker) of the same family as the weapon that uses it. */
    static String sibling(WeaponAPI w, String expId) {
        return severed(w) ? SEV + expId.substring(EXP.length()) : expId;
    }

    /** The settings sprite key (category conv_exp) for an effect: name, or name_sev for the green version. */
    static String sprite(String name, boolean severed) {
        return severed ? name + "_sev" : name;
    }

    /** A crimson effect colour, or the same colour in the Severed green (hue turned 144 degrees, as the art). */
    static Color tint(Color c, boolean severed) {
        if (!severed) return c;
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        Color g = Color.getHSBColor((hsb[0] + 144f / 360f) % 1f, hsb[1], hsb[2]);
        return new Color(g.getRed(), g.getGreen(), g.getBlue(), c.getAlpha());
    }

    /**
     * A fresh shot from a Severed weapon whose ship has no lattice reserve deals OFF_LATTICE_DAMAGE of its damage.
     * Called from every Severed projectile's onFire (SeveredOnFire, or the weapon's own). Children spawned by the
     * effects take their damage from their parent, so they are skipped.
     */
    static void link(DamagingProjectileAPI p, WeaponAPI w) {
        if (p == null || ignore(p) || !severed(w) || !offLattice(w.getShip())) return;
        p.setDamageAmount(p.getDamageAmount() * OFF_LATTICE_DAMAGE);
    }

    /** As {@link #link} for a beam: its weapon's damage, once. */
    static void link(WeaponAPI w) {
        if (!severed(w) || !offLattice(w.getShip())) return;
        w.getDamage().getModifier().modifyMult(OFF_LATTICE_KEY, OFF_LATTICE_DAMAGE);
    }

    /** n scaled by potency, rounded, at least 1. */
    static int count(int n, float potency) {
        return Math.max(1, Math.min(n, Math.round(n * potency)));
    }

    /** True if the projectile is still flying and hasn't hit anything. */
    static boolean flying(CombatEngineAPI engine, DamagingProjectileAPI p) {
        return p != null && engine.isEntityInPlay(p) && !p.didDamage();
    }

    /**
     * Spawns another of the weapon's own projectiles, with the given damage. specId must be null (kept for the
     * callers' signature).
     * Returns null if nothing was spawned.
     */
    static DamagingProjectileAPI spawn(CombatEngineAPI engine, ShipAPI ship, WeaponAPI weapon, String specId,
                                       Vector2f at, float angle, Vector2f shipVel, float damage) {
        if (ship == null || weapon == null) return null;
        CombatEntityAPI e;
        spawning = true;
        try {
            // never the overload taking a projectile spec id: a shot spawned that way has no weapon to take its
            // speed and range from, and vanishes at once (the first Echo Cannon echoes). Use spawnAs with a hidden
            // weapon instead.
            e = engine.spawnProjectile(ship, weapon, weapon.getId(), new Vector2f(at), angle, shipVel);
        } finally {
            spawning = false;
        }
        if (!(e instanceof DamagingProjectileAPI)) return null;
        DamagingProjectileAPI p = (DamagingProjectileAPI) e;
        children.add(p);
        p.setDamageAmount(damage);
        return p;
    }

    /**
     * Spawns the projectile of another (hidden) weapon, weaponId, credited to the given weapon's ship; used when
     * a child needs its own speed or guidance, like the Brood's seekers. Returns null if nothing was spawned.
     */
    static DamagingProjectileAPI spawnAs(CombatEngineAPI engine, ShipAPI ship, WeaponAPI weapon, String weaponId,
                                         Vector2f at, float angle, Vector2f shipVel, float damage) {
        if (ship == null || weapon == null || weaponId == null) return null;
        CombatEntityAPI e;
        spawning = true;
        try {
            e = engine.spawnProjectile(ship, weapon, weaponId, new Vector2f(at), angle, shipVel);
        } finally {
            spawning = false;
        }
        if (!(e instanceof DamagingProjectileAPI)) return null;
        DamagingProjectileAPI p = (DamagingProjectileAPI) e;
        children.add(p);
        p.setDamageAmount(damage);
        return p;
    }

    /** A small flash where a projectile splits, echoes or turns. */
    static void flash(CombatEngineAPI engine, Vector2f at, float size) {
        flash(engine, at, size, false);
    }

    static void flash(CombatEngineAPI engine, Vector2f at, float size, boolean severed) {
        engine.addHitParticle(new Vector2f(at), new Vector2f(), size, 0.8f, 0.15f, tint(FLASH, severed));
    }
}

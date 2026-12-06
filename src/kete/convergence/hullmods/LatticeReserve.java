package kete.convergence.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorAPI;
import com.fs.starfarer.api.combat.ArmorGridAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import kete.convergence.LatticeConfig;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The lattice's finite reserve of regeneration. Every hull and armour point the lattice repairs in combat is paid
 * for from it. Its size is a fraction of the ship's maximum hull (Taken 33, Bound 66, Converged and Severed 100
 * percent, in lattice.json). It does not refill during a battle; afterwards it recovers like combat readiness, at
 * the ship's CR recovery rate. When it runs dry the lattice starves: regeneration stops and the lattice's other
 * combat bonuses are weakened.
 *
 * The campaign keeps only depleted ships, with the level they were left at and when; recovery is worked out
 * when the level is next read, so no script runs between battles and fully recovered ships drop out of the map.
 * Applies to every fleet, the Convergence's own included.
 */
public final class LatticeReserve {
    private LatticeReserve() {}

    private static final String SAVE_KEY = "conv_lattice_reserve";
    private static final String COMBAT_KEY = "conv_lattice_reserve_live";

    /** A depleted ship in the campaign: its level (0..1) when it left its last battle, and when that was. */
    public static final class Saved {
        float level;
        long stamp;
    }

    /** One ship's reserve in the current battle. Amounts are hull points. */
    public static final class Live {
        public final float capacity;
        public float left;
        public boolean starving;
        final String memberId;
        final float recoveryPerDay;
        final boolean persist;

        Live(float capacity, float level, String memberId, float recoveryPerDay, boolean persist) {
            this.capacity = capacity;
            this.left = capacity * level;
            this.memberId = memberId;
            this.recoveryPerDay = recoveryPerDay;
            this.persist = persist;
            this.starving = capacity <= 0f || left <= 0f;
        }

        public float level() {
            return capacity <= 0f ? 0f : Math.max(0f, Math.min(1f, left / capacity));
        }
    }

    // ------------------------------------------------------------------ campaign

    @SuppressWarnings("unchecked")
    private static Map<String, Saved> saved(boolean create) {
        SectorAPI sector = Global.getSector();
        if (sector == null) return null;
        Map<String, Object> data = sector.getPersistentData();
        Object o = data.get(SAVE_KEY);
        if (o instanceof Map) return (Map<String, Saved>) o;
        if (!create) return null;
        Map<String, Saved> m = new HashMap<>();
        data.put(SAVE_KEY, m);
        return m;
    }

    /** Percent of the reserve regained per day: the ship's CR recovery rate, times the configured multiplier. */
    public static float recoveryPerDay(FleetMemberAPI m) {
        float rate = 5f;
        try {
            if (m != null && m.getStats() != null) rate = m.getStats().getBaseCRRecoveryRatePercentPerDay().getModifiedValue();
        } catch (Throwable ignored) {
        }
        return Math.max(0f, rate * LatticeConfig.reserveRecoveryMult);
    }

    private static float recovered(Saved s, float perDay) {
        float days = Global.getSector().getClock().getElapsedDaysSince(s.stamp);
        return Math.min(1f, s.level + Math.max(0f, days) * perDay / 100f);
    }

    /** A fleet member's reserve level now (0..1); 1 when it has never been drawn on or has fully recovered. */
    public static float level(FleetMemberAPI m) {
        if (m == null) return 1f;
        return level(m.getId(), recoveryPerDay(m));
    }

    static float level(String memberId, float perDay) {
        Map<String, Saved> map = saved(false);
        if (map == null || memberId == null) return 1f;
        Saved s = map.get(memberId);
        if (s == null) return 1f;
        float now = recovered(s, perDay);
        if (now >= 1f) map.remove(memberId);
        return now;
    }

    private static void store(Live r) {
        Map<String, Saved> map = saved(true);
        if (map == null || r.memberId == null) return;
        float level = r.level();
        if (level >= 1f) {
            map.remove(r.memberId);
            return;
        }
        Saved s = map.get(r.memberId);
        if (s == null) map.put(r.memberId, s = new Saved());
        s.level = level;
        s.stamp = Global.getSector().getClock().getTimestamp();
    }

    /** Drops ships that have fully recovered (assuming the slowest normal rate) or are long gone. Called on load. */
    public static void prune() {
        Map<String, Saved> map = saved(false);
        if (map == null) return;
        for (Iterator<Saved> it = map.values().iterator(); it.hasNext(); ) {
            Saved s = it.next();
            if (s == null || Global.getSector().getClock().getElapsedDaysSince(s.stamp) > 365f) it.remove();
        }
    }

    // ------------------------------------------------------------------ combat

    /** This ship's reserve for the battle, created from its campaign level the first time it is asked for. */
    public static Live of(ShipAPI ship, float fraction) {
        Object o = ship.getCustomData().get(COMBAT_KEY);
        if (o instanceof Live) return (Live) o;
        CombatEngineAPI engine = Global.getCombatEngine();
        // the campaign's own battles carry the reserve over; simulator runs and missions start full and change nothing
        boolean persist = engine != null && engine.isInCampaign() && !engine.isSimulation() && Global.getSector() != null;
        FleetMemberAPI member = null;
        try {
            member = ship.getFleetMember();
        } catch (Throwable ignored) {
        }
        String id = member != null ? member.getId() : ship.getFleetMemberId();
        float perDay = recoveryPerDay(member);
        float level = persist ? level(id, perDay) : 1f;
        Live r = new Live(Math.max(0f, fraction) * ship.getMaxHitpoints(), level, id, perDay, persist);
        ship.setCustomData(COMBAT_KEY, r);
        return r;
    }

    /** The reserve already set up for this ship in this battle, or null for ships without a lattice. */
    public static Live peek(ShipAPI ship) {
        Object o = ship == null ? null : ship.getCustomData().get(COMBAT_KEY);
        return o instanceof Live ? (Live) o : null;
    }

    /** Multiplier on the lattice's combat bonuses: 1, or the starved multiplier once the reserve has run dry. */
    public static float bonusMult(ShipAPI ship) {
        Live r = peek(ship);
        return r != null && r.starving ? LatticeConfig.reserveStarvedBonusMult : 1f;
    }

    /**
     * Regenerates hull and armour, paid for from the reserve: a hull point costs one point, and restoring the
     * whole armour grid costs armourCost times the ship's maximum hull. When the reserve can't cover a frame's
     * repair, the repair is scaled down to what is left.
     */
    static void regenerate(ShipAPI ship, Live r, float amount, float hullPerSecond, float armorPerSecond) {
        if (ship == null || r == null || !ship.isAlive() || ship.isHulk() || amount <= 0f) return;
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null || engine.isPaused()) return;
        if (r.left <= 0f) {
            starve(r);
            return;
        }
        float max = ship.getMaxHitpoints();
        float hull = 0f;
        if (hullPerSecond > 0f) hull = Math.max(0f, Math.min(max - ship.getHitpoints(), max * hullPerSecond / 100f * amount));

        ArmorGridAPI grid = ship.getArmorGrid();
        float[][] cells = grid == null ? null : grid.getGrid();
        float maxCell = grid == null ? 0f : grid.getMaxArmorInCell();
        float armorAdd = maxCell * armorPerSecond / 100f * amount, armorMissing = 0f, gridTotal = 0f;
        if (cells != null && armorPerSecond > 0f && maxCell > 0f) {
            for (float[] col : cells) {
                for (float v : col) {
                    gridTotal += maxCell;
                    if (v < maxCell) armorMissing += Math.min(armorAdd, maxCell - v);
                }
            }
        }
        float armorCostPerPoint = gridTotal > 0f ? max * LatticeConfig.reserveArmorCost / gridTotal : 0f;
        float cost = hull + armorMissing * armorCostPerPoint;
        if (cost <= 0f) return;
        float scale = Math.min(1f, r.left / cost);

        if (hull > 0f) ship.setHitpoints(Math.min(max, ship.getHitpoints() + hull * scale));
        if (armorMissing > 0f) {
            float add = armorAdd * scale;
            for (int x = 0; x < cells.length; x++) {
                for (int y = 0; y < cells[x].length; y++) {
                    float v = cells[x][y];
                    if (v < maxCell) grid.setArmorValue(x, y, Math.min(maxCell, v + add));
                }
            }
            ship.syncWithArmorGridState();
        }
        r.left = Math.max(0f, r.left - cost * scale);
        if (r.left <= 0f) starve(r);
        if (r.persist) store(r);
    }

    private static void starve(Live r) {
        if (r.starving) return;
        r.starving = true;
        if (r.persist) store(r);
    }

    /** Shows the player's own ship's reserve in the combat status list. */
    static void status(ShipAPI ship, Live r) {
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null || r == null || engine.getPlayerShip() != ship) return;
        String icon = "graphics/icons/cargo/conv_lattice_node.png";
        if (r.starving) {
            engine.maintainStatusForPlayerShip(COMBAT_KEY, icon, "Lattice starving",
                    "no regeneration, bonuses -" + Math.round((1f - LatticeConfig.reserveStarvedBonusMult) * 100f) + "%", true);
        } else {
            engine.maintainStatusForPlayerShip(COMBAT_KEY, icon, "Lattice reserve",
                    Math.round(r.level() * 100f) + "% left", false);
        }
    }
}

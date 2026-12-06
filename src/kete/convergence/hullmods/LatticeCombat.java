package kete.convergence.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ArmorGridAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatFleetManagerAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import kete.convergence.LatticeConfig;
import kete.convergence.campaign.LatticeCaptains;

/** In-combat lattice effects shared by the stage hullmods and Symbiotic Lattice. */
final class LatticeCombat {
    private LatticeCombat() {}

    /** NPC fleets' Convergence ships have weaker shields (idempotent: keyed modifier). */
    static void npcShields(ShipAPI ship) {
        boolean npc = ship.getOwner() == 1;
        com.fs.starfarer.api.fleet.FleetMemberAPI m = ship.getFleetMember();
        if (m != null && m.getFleetData() != null && m.getFleetData().getFleet() != null) {
            npc = !m.getFleetData().getFleet().isPlayerFleet();
        }
        if (npc) ship.getMutableStats().getShieldDamageTakenMult().modifyMult("conv_npc_shields", 1f + LatticeConfig.npcShieldWeakness);
    }

    /**
     * Hull and armour regeneration.
     *
     * @param hullPerSecond  percent of maximum hull per second
     * @param hullCap        fraction of maximum hull it repairs up to
     * @param armorPerSecond percent of each cell's maximum armour per second
     */
    static void regenerate(ShipAPI ship, float amount, float hullPerSecond, float hullCap, float armorPerSecond) {
        if (ship == null || !ship.isAlive() || ship.isHulk() || amount <= 0f) return;
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null || engine.isPaused()) return;

        if (hullPerSecond > 0f) {
            float max = ship.getMaxHitpoints();
            float cap = max * hullCap;
            float hp = ship.getHitpoints();
            if (hp < cap) ship.setHitpoints(Math.min(cap, hp + max * hullPerSecond / 100f * amount));
        }

        if (armorPerSecond > 0f) {
            ArmorGridAPI grid = ship.getArmorGrid();
            if (grid == null) return;
            float maxCell = grid.getMaxArmorInCell();
            float add = maxCell * armorPerSecond / 100f * amount;
            float[][] cells = grid.getGrid();
            boolean changed = false;
            for (int x = 0; x < cells.length; x++) {
                for (int y = 0; y < cells[x].length; y++) {
                    float v = cells[x][y];
                    if (v < maxCell) {
                        grid.setArmorValue(x, y, Math.min(maxCell, v + add));
                        changed = true;
                    }
                }
            }
            if (changed) ship.syncWithArmorGridState();
        }
    }

    /** Regeneration multiplier from Severed engineering crew (1 if none). */
    static float crewRegen(ShipAPI ship) {
        if (ship == null) return 1f;
        return 1f + ship.getMutableStats().getDynamic().getStat(kete.convergence.research.SeveredCrew.REGEN_STAT).getPercentMod() / 100f;
    }

    /**
     * The Convergence doesn't retreat: ships under a Convergence captain cancel
     * any retreat order, and their side can't be ordered into a full retreat.
     */
    static void holdTheLine(ShipAPI ship) {
        if (!LatticeConfig.neverRetreat || ship == null || !ship.isAlive()) return;
        if (!LatticeCaptains.isConvergence(ship.getCaptain())) return;
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null || ship == engine.getPlayerShip()) return;
        CombatFleetManagerAPI fm = engine.getFleetManager(ship.getOwner());
        if (fm != null) {
            if (fm.getTaskManager(false) != null) fm.getTaskManager(false).setPreventFullRetreat(true);
            if (fm.getTaskManager(true) != null) fm.getTaskManager(true).setPreventFullRetreat(true);
        }
        if (ship.isRetreating()) ship.setRetreating(false, false);
    }
}

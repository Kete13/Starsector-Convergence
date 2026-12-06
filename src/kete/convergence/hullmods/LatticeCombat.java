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

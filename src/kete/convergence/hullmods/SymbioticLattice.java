package kete.convergence.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.LatticeConfig;

/**
 * Built into the ships the Galatia Academy rebuilds around a calmed lattice.
 * Minor hull and armour regeneration, a little more armour, and much better
 * flux dissipation. No drawbacks. Values in lattice.json ("hybrid").
 */
public class SymbioticLattice extends BaseHullMod {

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        kete.convergence.Guard.run("the lattice hullmods", () -> applyEffectsBeforeShipCreationGuarded(hullSize, stats, id));
    }

    private void applyEffectsBeforeShipCreationGuarded(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        stats.getArmorBonus().modifyPercent(id, LatticeConfig.hybridArmorPercent);
        stats.getFluxDissipation().modifyPercent(id, LatticeConfig.hybridFluxDissipationPercent);
        stats.getMinCrewMod().modifyMult(id, LatticeConfig.MIN_CREW_MULT);
        kete.convergence.research.SeveredCrew.apply(stats, id);
    }

    @Override
    public void advanceInCombat(ShipAPI ship, float amount) {
        kete.convergence.Guard.run("lattice regeneration", () -> advanceInCombatGuarded(ship, amount));
    }

    private void advanceInCombatGuarded(ShipAPI ship, float amount) {
        LatticeCombat.npcShields(ship);
        float r = LatticeCombat.crewRegen(ship);
        LatticeReserve.Live reserve = LatticeReserve.of(ship, LatticeConfig.hybridReserve);
        LatticeReserve.regenerate(ship, reserve, amount, LatticeConfig.hybridHullRegenPerSecond * r,
                LatticeConfig.hybridArmorRegenPerSecond * r);
        LatticeReserve.status(ship, reserve);
        LatticeGlow.attach(ship, true);
        if (reserve.starving && !ship.getCustomData().containsKey("conv_starved")) {
            // starving: the flux dissipation and armour bonuses shrink
            ship.setCustomData("conv_starved", Boolean.TRUE);
            float k = LatticeConfig.reserveStarvedBonusMult;
            ship.getMutableStats().getFluxDissipation().modifyPercent(spec.getId(), LatticeConfig.hybridFluxDissipationPercent * k);
            ship.getMutableStats().getArmorBonus().modifyPercent(spec.getId(), LatticeConfig.hybridArmorPercent * k);
        }
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize, ShipAPI ship, float width, boolean isForModSpec) {
        float pad = 10f, sub = 3f;
        tooltip.addPara("Flux dissipation increased by %s.", pad, Misc.getHighlightColor(),
                Math.round(LatticeConfig.hybridFluxDissipationPercent) + "%");
        tooltip.addPara("Minimum crew requirement reduced by %s.", sub, Misc.getHighlightColor(),
                Math.round((1f - LatticeConfig.MIN_CREW_MULT) * 100f) + "%");
        tooltip.addPara("Armour rating increased by %s.", sub, Misc.getHighlightColor(),
                Math.round(LatticeConfig.hybridArmorPercent) + "%");
        tooltip.addPara("Repairs %s of maximum hull and restores %s of each armour cell's maximum per second in combat.",
                sub, Misc.getHighlightColor(),
                LatticeStageHullmod.pct(LatticeConfig.hybridHullRegenPerSecond),
                LatticeStageHullmod.pct(LatticeConfig.hybridArmorRegenPerSecond));
        LatticeStageHullmod.reserveTooltip(tooltip, ship, LatticeConfig.hybridReserve, true);
    }
}

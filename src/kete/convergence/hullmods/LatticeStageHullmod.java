package kete.convergence.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.AssimilationStage;
import kete.convergence.LatticeConfig;
import kete.convergence.campaign.LatticeCaptains;

import java.awt.Color;

/**
 * Shared base for the three stage hullmods. Each stage hull has exactly one of
 * these built in. Values come from lattice.json (or the LunaLib menu).
 *
 * Bonuses (regeneration) always apply, and the lattice ruptures violently when
 * the ship dies. The penalties apply only when the ship's captain doesn't tend
 * the lattice: every Convergence captain does, so the Convergence's own fleets
 * never suffer them; a captain freed at the Galatia Academy does too.
 */
public abstract class LatticeStageHullmod extends BaseHullMod {
    private final AssimilationStage stage;

    protected LatticeStageHullmod(AssimilationStage stage) {
        this.stage = stage;
    }

    private LatticeConfig.Stage cfg() {
        return LatticeConfig.stage(stage);
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        LatticeConfig.Stage c = cfg();
        stats.getRepairRatePercentPerDay().modifyPercent(id, c.repairRatePercent);
        stats.getPeakCRDuration().modifyFlat(id + "_bonus", LatticeConfig.stagePeakTimeBonusSeconds);
        stats.getMinCrewMod().modifyMult(id, LatticeConfig.MIN_CREW_MULT);
        stats.getDynamic().getStat(Stats.EXPLOSION_DAMAGE_MULT).modifyMult(id, c.explosionDamageMult);
        stats.getDynamic().getStat(Stats.EXPLOSION_RADIUS_MULT).modifyMult(id, c.explosionRadiusMult);

        // Severed crew (Captains, Crews & Consciousness): department benefits; science softens the penalties
        float k = kete.convergence.research.SeveredCrew.apply(stats, id);

        if (LatticeCaptains.tends(stats)) return;
        // Untended, maximum CR is capped at (0.7 - maxCRPenalty): 30, 20 or 10 percent. A cap, not a deduction,
        // so CR bonuses from skills and hullmods can't lift the ship above it. Severed Science crew (k < 1) lets
        // part of the excess back through. Applied as a multiplier, which the stat applies after all flat bonuses.
        float cur = stats.getMaxCombatReadiness().getModifiedValue();
        float cap = Math.max(0f, 0.7f - c.maxCRPenalty);
        float target = cap + (1f - k) * Math.max(0f, cur - cap);
        if (cur > target && cur > 0f) stats.getMaxCombatReadiness().modifyMult(id, target / cur, "Neural lattice");
        stats.getSuppliesPerMonth().modifyPercent(id, c.suppliesPercent * k);
        stats.getPeakCRDuration().modifyPercent(id, c.peakTimePercent * k);
        stats.getCRLossPerSecondPercent().modifyPercent(id, c.crDecayPercent * k);
        stats.getCrewLossMult().modifyPercent(id, c.crewLossPercent * k);
        stats.getWeaponMalfunctionChance().modifyFlat(id, c.weaponMalfunctionChance * k);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
        ship.setExplosionScale(ship.getExplosionScale() * cfg().explosionRadiusMult);
        if (stage != AssimilationStage.TAKEN) ConvergenceWeapons.attach(ship); // Taken ships carry vanilla weapons
        // In combat the captain is on the ship itself; if the fleet member couldn't tell us
        // earlier, lift the penalties now rather than leave a tended ship penalised.
        if (LatticeCaptains.tends(ship.getCaptain())) {
            MutableShipStatsAPI stats = ship.getMutableStats();
            stats.getMaxCombatReadiness().unmodify(id);
            stats.getSuppliesPerMonth().unmodify(id);
            stats.getPeakCRDuration().unmodify(id);
            stats.getCRLossPerSecondPercent().unmodify(id);
            stats.getCrewLossMult().unmodify(id);
            stats.getWeaponMalfunctionChance().unmodify(id);
        }
    }

    @Override
    public void advanceInCombat(ShipAPI ship, float amount) {
        LatticeConfig.Stage c = cfg();
        float r = LatticeCombat.crewRegen(ship);
        LatticeCombat.regenerate(ship, amount, c.hullRegenPerSecond * r, c.hullRegenCap, c.armorRegenPerSecond * r);
        LatticeCombat.holdTheLine(ship);
    }

    @Override
    public boolean shouldAddDescriptionToTooltip(HullSize hullSize, ShipAPI ship, boolean isForModSpec) {
        return true;
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize, ShipAPI ship, float width, boolean isForModSpec) {
        LatticeConfig.Stage c = cfg();
        Color h = Misc.getHighlightColor(), bad = Misc.getNegativeHighlightColor(), good = Misc.getPositiveHighlightColor();
        float pad = 10f, sub = 3f;
        tooltip.addSectionHeading("Regeneration", com.fs.starfarer.api.ui.Alignment.MID, pad);
        tooltip.addPara("Repairs %s of maximum hull per second in combat, up to %s.", pad, good,
                pct(c.hullRegenPerSecond), Math.round(c.hullRegenCap * 100f) + "%");
        tooltip.addPara("Restores %s of each armour cell's maximum per second in combat.", sub, good, pct(c.armorRegenPerSecond));
        tooltip.addPara("Repairs %s faster between battles.", sub, good, Math.round(c.repairRatePercent) + "%");
        tooltip.addPara("Peak performance time extended by %s.", sub, good, trim(LatticeConfig.stagePeakTimeBonusSeconds / 60f) + " minutes");
        if (stage != AssimilationStage.TAKEN) {
            tooltip.addPara("Convergence weapons deal %s damage to armour and hull (shields are unaffected) and burn their target "
                    + "for a further %s of that damage over %s seconds.", sub, good,
                    "+" + Math.round((LatticeConfig.weaponHullArmorMult - 1f) * 100f) + "%",
                    Math.round(LatticeConfig.weaponBurnFraction * 100f) + "%", trim(LatticeConfig.weaponBurnSeconds));
        }
        tooltip.addPara("Minimum crew requirement reduced by %s.", sub, good, Math.round((1f - LatticeConfig.MIN_CREW_MULT) * 100f) + "%");

        tooltip.addSectionHeading("Rupture", com.fs.starfarer.api.ui.Alignment.MID, pad);
        tooltip.addPara("When the ship is destroyed the lattice ruptures: explosion damage %s, radius %s.", pad, bad,
                "x" + trim(c.explosionDamageMult), "x" + trim(c.explosionRadiusMult));

        tooltip.addSectionHeading("Untended lattice", com.fs.starfarer.api.ui.Alignment.MID, pad);
        boolean tended = ship != null && LatticeCaptains.tends(ship.getMutableStats());
        tooltip.addPara("Unless the captain tends the lattice (a Convergence captain, or one freed at the Galatia Academy):",
                pad, tended ? Misc.getGrayColor() : Misc.getTextColor(), h);
        tooltip.addPara("Maximum combat readiness %s, supply use %s, peak performance time %s, CR loss after peak %s, "
                        + "crew casualties %s, weapon malfunction chance %s.", sub, bad,
                "capped at " + Math.round(Math.max(0f, 0.7f - c.maxCRPenalty) * 100f) + "%", "+" + Math.round(c.suppliesPercent) + "%",
                Math.round(c.peakTimePercent) + "%", "+" + Math.round(c.crDecayPercent) + "%",
                "+" + Math.round(c.crewLossPercent) + "%", "+" + pct(c.weaponMalfunctionChance * 100f));
        if (tended) tooltip.addPara("This ship's captain tends the lattice: no penalties.", sub, good);
    }

    static String pct(float percent) {
        return trim(percent) + "%";
    }

    static String trim(float f) {
        if (Math.abs(f - Math.round(f)) < 0.001f) return String.valueOf(Math.round(f));
        return String.valueOf(Math.round(f * 100f) / 100f);
    }
}

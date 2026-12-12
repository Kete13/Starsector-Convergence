package kete.convergence.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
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
    private static final String ENGINE_KEY = "conv_lattice_engines";
    private static final java.awt.Color BOUND_FLAME = new java.awt.Color(235, 85, 70, 255),
            BOUND_CONTRAIL = new java.awt.Color(150, 45, 40, 120),
            CONVERGED_FLAME = new java.awt.Color(255, 40, 60, 255),
            CONVERGED_CONTRAIL = new java.awt.Color(130, 15, 35, 140);

    protected LatticeStageHullmod(AssimilationStage stage) {
        this.stage = stage;
    }

    private LatticeConfig.Stage cfg() {
        return LatticeConfig.stage(stage);
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        kete.convergence.Guard.run("the lattice hullmods", () -> applyEffectsBeforeShipCreationGuarded(hullSize, stats, id));
    }

    private void applyEffectsBeforeShipCreationGuarded(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        LatticeConfig.Stage c = cfg();
        stats.getRepairRatePercentPerDay().modifyPercent(id, c.repairRatePercent);
        stats.getPeakCRDuration().modifyFlat(id + "_bonus", LatticeConfig.stagePeakTimeBonusSeconds);
        stats.getMinCrewMod().modifyMult(id, LatticeConfig.MIN_CREW_MULT);
        stats.getDynamic().getStat(Stats.EXPLOSION_DAMAGE_MULT).modifyMult(id, c.explosionDamageMult);
        stats.getDynamic().getStat(Stats.EXPLOSION_RADIUS_MULT).modifyMult(id, c.explosionRadiusMult);

        // Severed crew (Captains, Crews & Consciousness): department benefits; science softens the penalties
        float k = kete.convergence.research.SeveredCrew.apply(stats, id);

        // A Convergence captain tends the lattice: no penalties. A freed captain (Lattice Rapport) removes the CR
        // penalty and only part of the others.
        PersonAPI captain = LatticeCaptains.captainOf(stats);
        if (LatticeCaptains.tends(captain)) return;
        boolean rapport = LatticeCaptains.rapport(captain);
        if (rapport) k *= 1f - LatticeConfig.freedMitigation;
        // Untended, maximum CR is capped at (0.7 - maxCRPenalty): 30, 20 or 10 percent. A cap, not a deduction,
        // so CR bonuses from skills and hullmods can't lift the ship above it. Severed Science crew (k < 1) lets
        // part of the excess back through. Applied as a multiplier, which the stat applies after all flat bonuses.
        if (!rapport) {
            float cur = stats.getMaxCombatReadiness().getModifiedValue();
            float cap = Math.max(0f, 0.7f - c.maxCRPenalty);
            // a cap of 0 (Converged) is absolute: nothing gets through without a freed captain
            float target = cap <= 0f ? 0f : cap + (1f - k) * Math.max(0f, cur - cap);
            if (cur > target && cur > 0f) stats.getMaxCombatReadiness().modifyMult(id, target / cur, "Neural lattice");
        }
        stats.getSuppliesPerMonth().modifyPercent(id, c.suppliesPercent * k);
        stats.getPeakCRDuration().modifyPercent(id, c.peakTimePercent * k);
        stats.getCRLossPerSecondPercent().modifyPercent(id, c.crDecayPercent * k);
        stats.getCrewLossMult().modifyPercent(id, c.crewLossPercent * k);
        stats.getWeaponMalfunctionChance().modifyFlat(id, c.weaponMalfunctionChance * k);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
        kete.convergence.Guard.run("the lattice hullmods", () -> applyEffectsAfterShipCreationGuarded(ship, id));
    }

    private void applyEffectsAfterShipCreationGuarded(ShipAPI ship, String id) {
        ship.setExplosionScale(ship.getExplosionScale() * cfg().explosionRadiusMult);
        if (stage != AssimilationStage.TAKEN) ConvergenceWeapons.attach(ship); // Taken ships carry vanilla weapons
        // In combat the captain is on the ship itself; if the fleet member couldn't tell us
        // earlier, lift the penalties now rather than leave a tended ship penalised.
        PersonAPI captain = ship.getCaptain();
        MutableShipStatsAPI stats = ship.getMutableStats();
        if (LatticeCaptains.tends(captain)) {
            stats.getMaxCombatReadiness().unmodify(id);
            stats.getSuppliesPerMonth().unmodify(id);
            stats.getPeakCRDuration().unmodifyPercent(id);
            stats.getCRLossPerSecondPercent().unmodify(id);
            stats.getCrewLossMult().unmodify(id);
            stats.getWeaponMalfunctionChance().unmodify(id);
        } else if (LatticeCaptains.rapport(captain)) {
            // freed captain: no CR penalty, the rest softened (same values the fleet member path gives)
            LatticeConfig.Stage c = cfg();
            float k = kete.convergence.research.SeveredCrew.apply(stats, id) * (1f - LatticeConfig.freedMitigation);
            stats.getMaxCombatReadiness().unmodify(id);
            stats.getSuppliesPerMonth().modifyPercent(id, c.suppliesPercent * k);
            stats.getPeakCRDuration().modifyPercent(id, c.peakTimePercent * k);
            stats.getCRLossPerSecondPercent().modifyPercent(id, c.crDecayPercent * k);
            stats.getCrewLossMult().modifyPercent(id, c.crewLossPercent * k);
            stats.getWeaponMalfunctionChance().modifyFlat(id, c.weaponMalfunctionChance * k);
        }
    }

    @Override
    public void advanceInCombat(ShipAPI ship, float amount) {
        kete.convergence.Guard.run("lattice regeneration", () -> advanceInCombatGuarded(ship, amount));
    }

    private void advanceInCombatGuarded(ShipAPI ship, float amount) {
        LatticeCombat.npcShields(ship);
        LatticeConfig.Stage c = cfg();
        // Taken ships' lattice hasn't taken hold: no regeneration, reserve or glow
        if (stage == AssimilationStage.TAKEN) {
            LatticeCombat.holdTheLine(ship);
            return;
        }
        float r = LatticeCombat.crewRegen(ship);
        LatticeReserve.Live reserve = LatticeReserve.of(ship, c.reserve);
        LatticeReserve.regenerate(ship, reserve, amount, c.hullRegenPerSecond * r, c.armorRegenPerSecond * r);
        LatticeReserve.status(ship, reserve);
        LatticeGlow.attach(ship, false);
        // the lattice burns through the drives: dark crimson flames (Converged deeper than Bound)
        if (ship.getEngineController() != null) {
            boolean converged = stage == AssimilationStage.CONVERGED;
            ship.getEngineController().fadeToOtherColor(ENGINE_KEY, converged ? CONVERGED_FLAME : BOUND_FLAME,
                    converged ? CONVERGED_CONTRAIL : BOUND_CONTRAIL, 1f, 1f);
        }
        if (reserve.starving && !ship.getCustomData().containsKey("conv_starved")) {
            // starving: the peak time bonus shrinks with the other bonuses (Convergence weapons check the reserve themselves)
            ship.setCustomData("conv_starved", Boolean.TRUE);
            ship.getMutableStats().getPeakCRDuration().modifyFlat(spec.getId() + "_bonus",
                    LatticeConfig.stagePeakTimeBonusSeconds * LatticeConfig.reserveStarvedBonusMult);
        }
        LatticeCombat.holdTheLine(ship);
    }

    /** The reserve section shared with the Severed hullmod. */
    static void reserveTooltip(TooltipMakerAPI tooltip, ShipAPI ship, float fraction, boolean severed) {
        Color h = Misc.getHighlightColor(), bad = Misc.getNegativeHighlightColor();
        float sub = 3f;
        tooltip.addPara("Regeneration draws on a finite lattice reserve of %s of maximum hull (a full armour repair costs %s). "
                        + "It does not refill during a battle; between battles it recovers at the ship's combat readiness recovery rate.",
                sub, h, Math.round(fraction * 100f) + "%", Math.round(LatticeConfig.reserveArmorCost * 100f) + "%");
        tooltip.addPara("When the reserve runs dry the lattice starves: regeneration stops and its other combat bonuses are %s weaker.",
                sub, bad, Math.round((1f - LatticeConfig.reserveStarvedBonusMult) * 100f) + "%");
        com.fs.starfarer.api.fleet.FleetMemberAPI m = null;
        try {
            if (ship != null) m = ship.getFleetMember();
        } catch (Throwable ignored) {
        }
        if (m != null && Global.getSector() != null) {
            float level = LatticeReserve.level(m);
            tooltip.addPara("This ship's reserve: %s.", sub, level >= 1f ? Misc.getPositiveHighlightColor() : level <= 0f ? bad : h,
                    Math.round(level * 100f) + "%");
        }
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
        if (stage == AssimilationStage.TAKEN) {
            tooltip.addPara("The lattice hasn't taken hold yet: no regeneration in combat.", pad, Misc.getGrayColor());
        } else {
            tooltip.addPara("Repairs %s of maximum hull and %s of each armour cell's maximum per second in combat.", pad, good,
                    pct(c.hullRegenPerSecond), pct(c.armorRegenPerSecond));
            reserveTooltip(tooltip, ship, c.reserve, false);
        }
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
        PersonAPI captain = ship == null ? null : ship.getCaptain();
        boolean tended = LatticeCaptains.tends(captain), rapport = LatticeCaptains.rapport(captain);
        tooltip.addPara("Unless the captain is a Convergence captain, who tends the lattice:",
                pad, tended ? Misc.getGrayColor() : Misc.getTextColor(), h);
        tooltip.addPara("Maximum combat readiness %s, supply use %s, peak performance time %s, CR loss after peak %s, "
                        + "crew casualties %s, weapon malfunction chance %s.", sub, bad,
                "capped at " + Math.round(Math.max(0f, 0.7f - c.maxCRPenalty) * 100f) + "%", "+" + Math.round(c.suppliesPercent) + "%",
                Math.round(c.peakTimePercent) + "%", "+" + Math.round(c.crDecayPercent) + "%",
                "+" + Math.round(c.crewLossPercent) + "%", "+" + pct(c.weaponMalfunctionChance * 100f));
        if (tended) tooltip.addPara("This ship's captain tends the lattice: no penalties.", sub, good);
        else if (rapport) tooltip.addPara("This ship's captain was freed at the Galatia Academy: Lattice Rapport removes the combat "
                + "readiness penalty and reduces the others by %s.", sub, good, Math.round(LatticeConfig.freedMitigation * 100f) + "%");
        else tooltip.addPara("A captain freed at the Galatia Academy removes the combat readiness penalty and reduces the others by %s.",
                sub, Misc.getGrayColor(), h, Math.round(LatticeConfig.freedMitigation * 100f) + "%");
    }

    static String pct(float percent) {
        return trim(percent) + "%";
    }

    static String trim(float f) {
        if (Math.abs(f - Math.round(f)) < 0.001f) return String.valueOf(Math.round(f));
        return String.valueOf(Math.round(f * 100f) / 100f);
    }
}

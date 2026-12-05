package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.events.OfficerManagerEvent;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.ConvIds;
import kete.convergence.LatticeConfig;
import kete.convergence.StageHullTable;
import kete.convergence.research.FreedCaptains;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The captains of Convergence ships. Every Convergence ship has one: a person of
 * the Sector, woven into the ship, fearless, with the face of the ship's stage.
 * They tend the lattice, so their ships suffer none of its penalties.
 */
public final class LatticeCaptains {
    private static final Logger log = Global.getLogger(LatticeCaptains.class);
    /** Person tag: a Convergence captain (tends the lattice; never retreats). */
    public static final String TAG = "conv_lattice_captain";

    private LatticeCaptains() {}

    public static boolean isConvergence(PersonAPI p) {
        return p != null && !p.isDefault() && p.hasTag(TAG);
    }

    /** True if this person keeps a lattice fully calm: a Convergence captain (no penalties at all). */
    public static boolean tends(PersonAPI p) {
        return isConvergence(p);
    }

    public static boolean tends(MutableShipStatsAPI stats) {
        return tends(captainOf(stats));
    }

    /** True for a captain freed at the Galatia Academy: Lattice Rapport removes the CR penalty and softens the rest. */
    public static boolean rapport(PersonAPI p) {
        return !isConvergence(p) && FreedCaptains.isFreed(p);
    }

    public static PersonAPI captainOf(MutableShipStatsAPI stats) {
        FleetMemberAPI m = stats == null ? null : stats.getFleetMember();
        return m == null ? null : m.getCaptain();
    }

    /**
     * A new captain for a Convergence ship of the given stage.
     *
     * @param originFaction the faction they served before they were taken (null: independent)
     * @param disguised     an impostor's captain: still shows their original face and faction until revealed
     */
    public static PersonAPI create(AssimilationStage stage, String originFaction, boolean disguised, Random rng) {
        if (stage == AssimilationStage.ORIGINAL) stage = AssimilationStage.TAKEN;
        FactionAPI origin = Global.getSector().getFaction(originFaction != null ? originFaction : Factions.INDEPENDENT);
        if (origin == null) origin = Global.getSector().getFaction(Factions.INDEPENDENT);
        PersonAPI p;
        try {
            p = OfficerManagerEvent.createOfficer(origin, Math.max(1, LatticeConfig.captainLevel(stage)),
                    OfficerManagerEvent.SkillPickPreference.ANY, rng);
        } catch (RuntimeException ex) {
            log.warn("Convergence: couldn't create an officer, using a plain person", ex);
            p = origin.createRandomPerson(rng);
        }
        p.setPersonality(LatticeConfig.captainPersonality);
        p.addTag(TAG);
        p.setFaction(disguised && originFaction != null ? originFaction : ConvIds.FACTION);
        CaptainIdentity id = CaptainAssimilation.bind(p, portraitSetFor(p.getGender(), rng));
        if (!disguised) CaptainAssimilation.setStage(p, id, stage, "woven into a Convergence ship");
        return p;
    }

    /** Gives every ship in the list a captain (keeping any it has). Returns the ones created. */
    public static List<PersonAPI> crew(List<FleetMemberAPI> members, String originFaction, boolean disguised,
                                       Map<String, String> swaps, Random rng) {
        List<PersonAPI> out = new ArrayList<>();
        for (FleetMemberAPI m : members) {
            if (m.getCaptain() != null && !m.getCaptain().isDefault()) continue;
            PersonAPI p = create(stageOf(m, swaps), originFaction, disguised, rng);
            assign(m, p);
            out.add(p);
        }
        return out;
    }

    /**
     * Puts a captain in command and refills CR. The ship's CR must be set after
     * the captain: until then the untended lattice penalty lowers its maximum CR.
     */
    public static void assign(FleetMemberAPI m, PersonAPI p) {
        m.setCaptain(p);
        topUp(m);
    }

    /** Recalculates stats (captain-dependent) and fills CR to the maximum. */
    public static void topUp(FleetMemberAPI m) {
        m.updateStats();
        m.getRepairTracker().setCR(m.getRepairTracker().getMaxCR());
    }

    /** Revealed impostor: every captain shows the face of the stage of the ship they now command. */
    public static void reveal(List<FleetMemberAPI> members, String reason) {
        for (FleetMemberAPI m : members) {
            PersonAPI p = m.getCaptain();
            if (p == null || p.isDefault()) continue;
            p.setFaction(ConvIds.FACTION);
            CaptainIdentity id = CaptainAssimilation.identityOf(p);
            if (id != null) CaptainAssimilation.setStage(p, id, stageOf(m, null), reason);
        }
    }

    /** The ship's stage; for a disguised ship, the stage it really is. */
    public static AssimilationStage stageOf(FleetMemberAPI m, Map<String, String> swaps) {
        String hull = m.getHullSpec().getHullId();
        if (swaps != null && swaps.containsKey(m.getId())) {
            String variant = swaps.get(m.getId());
            if (Global.getSettings().doesVariantExist(variant)) {
                hull = Global.getSettings().getVariant(variant).getHullSpec().getHullId();
            }
        }
        AssimilationStage st = StageHullTable.stageOf(hull);
        return st == AssimilationStage.ORIGINAL ? AssimilationStage.TAKEN : st;
    }

    /** A portrait set whose face matches the gender, or any set if none does. */
    public static String portraitSetFor(FullName.Gender gender, Random rng) {
        List<String> match = new ArrayList<>(), all = new ArrayList<>();
        for (CaptainIdentityTable.PortraitSet s : CaptainIdentityTable.all().values()) {
            all.add(s.identityId);
            if (s.gender == null || s.gender == gender) match.add(s.identityId);
        }
        List<String> from = match.isEmpty() ? all : match;
        return from.isEmpty() ? null : from.get(rng.nextInt(from.size()));
    }

    /**
     * A captain for a mission (no campaign, so no identity record): fearless,
     * tends the lattice, and has the face of the ship's stage.
     */
    public static PersonAPI forMission(FleetMemberAPI m, Random rng) {
        PersonAPI p = Global.getSettings().createPerson();
        p.setPersonality(LatticeConfig.captainPersonality);
        p.addTag(TAG);
        String setId = portraitSetFor(p.getGender(), rng);
        CaptainIdentityTable.PortraitSet set = setId == null ? null : CaptainIdentityTable.get(setId);
        if (set != null) {
            if (set.gender != null) p.setGender(set.gender);
            String path = set.portraitFor(stageOf(m, null));
            if (path != null) p.setPortraitSprite(path);
        }
        assign(m, p);
        return p;
    }
}

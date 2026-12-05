package kete.convergence.research;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import kete.convergence.world.ConvergenceFleetManager;
import kete.convergence.world.TrackedFleet;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the player is in the Galatia Academy arc, plus everything the Academy is
 * holding for them. Saved with the game; also an EveryFrameScript so it can open
 * the captain-discovery dialog once the post-battle dialog has closed.
 */
public class ResearchState implements EveryFrameScript {
    private static final Logger log = Global.getLogger(ResearchState.class);
    private static final String KEY = "convergence_research";
    /** Global memory flag the Academy's rules.csv option checks. */
    public static final String MEM_ACTIVE = "$conv_research";

    public enum Stage { NONE, CARRYING, AT_ACADEMY, UNLOCKED }

    public Stage stage = Stage.NONE;

    /** The first, catatonic captain. */
    public PersonAPI subject;
    public String subjectIdentityId;
    public String subjectShip;
    public long deliveredAt;

    /** Woven captains recovered with Convergence ships, waiting in the medical bay. */
    public final List<WovenCaptain> held = new ArrayList<>();
    /** Captains in rehabilitation at the Academy. */
    public final List<WovenCaptain> inRehab = new ArrayList<>();
    public long rehabSince;
    /** Ships being hybridised at the Academy. */
    public final List<FleetMemberAPI> inHybrid = new ArrayList<>();
    public long hybridSince;

    /** Fleet member ids of every ship the Convergence has fielded; recovering one yields its woven captain. */
    public final Set<String> convergenceMembers = new HashSet<>();

    public ResearchIntel intel;

    /** A captain found after a battle, waiting for the battle dialog to close. */
    private transient PendingCaptain pending;

    static final class PendingCaptain {
        final PersonAPI person;
        final String identityId;
        final String ship;

        PendingCaptain(PersonAPI person, String identityId, String ship) {
            this.person = person;
            this.identityId = identityId;
            this.ship = ship;
        }
    }

    public static ResearchState get() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object o = data.get(KEY);
        if (o instanceof ResearchState) return (ResearchState) o;
        ResearchState s = new ResearchState();
        data.put(KEY, s);
        Global.getSector().addScript(s);
        return s;
    }

    public boolean isUnlocked() {
        return stage == Stage.UNLOCKED;
    }

    public static float daysSince(long t) {
        return Global.getSector().getClock().getElapsedDaysSince(t);
    }

    /** Keeps the global flag that shows the Academy option in step with the stage. */
    public void syncFlags() {
        Global.getSector().getMemoryWithoutUpdate().set(MEM_ACTIVE, stage != Stage.NONE);
    }

    // ------------------------------------------------------------ battle

    /** A battle the player won against a Convergence fleet; maybe the boarding crews find a captain. */
    public void onConvergenceBattleWon(CampaignFleetAPI enemy) {
        if (stage != Stage.NONE || pending != null) return;
        if (Math.random() >= ResearchConfig.chance(ResearchConfig.captainChance)) return;
        TrackedFleet t = null;
        for (TrackedFleet f : ConvergenceFleetManager.get().fleets()) {
            if (f.fleet == enemy) t = f;
        }
        PersonAPI person;
        String identityId;
        String ship = null;
        if (t != null && t.captain != null) {
            person = t.captain;
            identityId = t.identityId;
        } else {
            person = Victims.create(kete.convergence.AssimilationStage.BOUND);
            identityId = kete.convergence.campaign.CaptainAssimilation.identityOf(person).identityId;
        }
        if (enemy.getFlagship() != null) ship = enemy.getFlagship().getShipName();
        pending = new PendingCaptain(person, identityId, ship);
        log.info("Convergence: catatonic captain found after battle (" + person.getNameString() + ")");
    }

    @Override
    public void advance(float amount) {
        if (pending == null || Global.getSector().getCampaignUI().isShowingDialog()) return;
        PendingCaptain p = pending;
        pending = null;
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf != null) {
            Global.getSector().getCampaignUI().showInteractionDialog(new CaptainFoundDialog(p.person, p.identityId, p.ship), pf);
        }
    }

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public boolean runWhilePaused() {
        return true;
    }

    // ------------------------------------------------------------ arc steps

    public void takeAboard(PersonAPI person, String identityId, String ship) {
        subject = person;
        subjectIdentityId = identityId;
        subjectShip = ship;
        stage = Stage.CARRYING;
        syncFlags();
        intel = new ResearchIntel();
        Global.getSector().getIntelManager().addIntel(intel);
    }

    public void handOver() {
        stage = Stage.AT_ACADEMY;
        deliveredAt = Global.getSector().getClock().getTimestamp();
        syncFlags();
    }

    public boolean researchReady() {
        return stage == Stage.AT_ACADEMY && daysSince(deliveredAt) >= ResearchConfig.days(ResearchConfig.researchDays);
    }

    /** The Academy's answer: Convergence ships become recoverable from now on, including fleets already out there. */
    public void unlock() {
        stage = Stage.UNLOCKED;
        syncFlags();
        for (TrackedFleet t : ConvergenceFleetManager.get().fleets()) {
            t.fleet.getMemoryWithoutUpdate().unset(MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY);
            t.fleet.getMemoryWithoutUpdate().unset(MemFlags.MEMORY_KEY_NO_SHIP_DERELICTS_IN_POST_BATTLE_DEBRIS);
        }
        log.info("Convergence: Academy research complete; Convergence ships are now recoverable");
    }

    /** Applies the recovery lock to a new Convergence fleet while the research isn't done. */
    public void applyRecoveryLock(CampaignFleetAPI fleet) {
        for (FleetMemberAPI m : fleet.getFleetData().getMembersListCopy()) convergenceMembers.add(m.getId());
        if (isUnlocked()) return;
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY, true);
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_SHIP_DERELICTS_IN_POST_BATTLE_DEBRIS, true);
    }

    /** When a captain in rehabilitation started (older saves kept one time for the whole batch). */
    public long rehabStart(WovenCaptain w) {
        return w.rehabSince != 0 ? w.rehabSince : rehabSince;
    }

    public boolean rehabReady(WovenCaptain w) {
        return daysSince(rehabStart(w)) >= ResearchConfig.days(ResearchConfig.rehabDays);
    }

    /** Captains whose rehabilitation is finished. */
    public List<WovenCaptain> rehabDone() {
        List<WovenCaptain> out = new ArrayList<>();
        for (WovenCaptain w : inRehab) if (rehabReady(w)) out.add(w);
        return out;
    }

    public boolean rehabReady() {
        return !rehabDone().isEmpty();
    }

    /** Days until the next captain in rehabilitation is ready (0 if one already is). */
    public float rehabDaysLeft() {
        float best = Float.MAX_VALUE;
        for (WovenCaptain w : inRehab) best = Math.min(best, daysLeft(rehabStart(w), ResearchConfig.rehabDays));
        return best == Float.MAX_VALUE ? 0f : best;
    }

    /** Sends the first {@code count} catatonic captains aboard into rehabilitation. */
    public List<WovenCaptain> startRehab(int count) {
        List<WovenCaptain> out = new ArrayList<>();
        long now = Global.getSector().getClock().getTimestamp();
        while (out.size() < count && !held.isEmpty()) {
            WovenCaptain w = held.remove(0);
            w.rehabSince = now;
            w.rehabOutcome = rollOutcome();
            inRehab.add(w);
            out.add(w);
        }
        rehabSince = now;
        return out;
    }

    /** fit with rehabFitChance; otherwise death, madness or despair by their weights. */
    static String rollOutcome() {
        if (Math.random() < ResearchConfig.rehabFitChance) return WovenCaptain.FIT;
        float d = Math.max(0f, ResearchConfig.lossWeightDeath), m = Math.max(0f, ResearchConfig.lossWeightMadness),
                b = Math.max(0f, ResearchConfig.lossWeightDespair);
        float r = (float) Math.random() * Math.max(0.0001f, d + m + b);
        if (r < d) return WovenCaptain.DEAD;
        if (r < d + m) return WovenCaptain.MAD;
        return WovenCaptain.BROKEN;
    }

    /** Dormant Lattice Nodes needed to put this many captains into rehabilitation. */
    public static int nodesForCaptains(int n) {
        int per = Math.max(1, ResearchConfig.captainsPerNode);
        return (n + per - 1) / per;
    }

    /** Catatonic captains in the player's fleet: the first subject while carried, plus every woven captain held. */
    public int aboard() {
        return held.size() + (stage == Stage.CARRYING ? 1 : 0);
    }

    public boolean hybridReady() {
        return !inHybrid.isEmpty() && daysSince(hybridSince) >= ResearchConfig.days(ResearchConfig.hybridDays);
    }

    public float daysLeft(long since, float total) {
        return Math.max(0f, ResearchConfig.days(total) - daysSince(since));
    }
}

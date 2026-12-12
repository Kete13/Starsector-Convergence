package kete.convergence.research;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.AssimilationStage;
import kete.convergence.StageHullTable;
import kete.convergence.Text;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import kete.convergence.world.ConvergenceFleetManager;
import kete.convergence.world.TrackedFleet;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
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
    /** Ships left to be stripped under an earlier test build; they are handed back. Created on first use. */
    private List<FleetMemberAPI> inRecovery;
    public long recoverySince;
    /** Broken experimental weapons (their experimental ids) being restored at the Academy. Created on first use. */
    private List<String> workshop;
    public long workshopSince;

    /** Fleet member ids of every ship the Convergence has fielded; recovering one yields its woven captain. */
    public final Set<String> convergenceMembers = new HashSet<>();

    public ResearchIntel intel;

    // ---- the Onslaught lead (Captain Ilyra Sable)
    /** The "readings going wild" message has been shown. */
    public boolean onslaughtSignalled;
    /** An Onslaught was recovered after the message; the lead is complete. */
    public boolean onslaughtRecovered;
    /** Fleet member id of that recovered Onslaught. */
    public String onslaughtMemberId;
    /** The Academy has told the player what it found in that Onslaught, and she has joined. */
    public boolean vigilSceneDone;
    /** Onslaughts in Convergence fleets that have been made always-recoverable. Created on first use (older saves lack it). */
    private Set<String> onslaughtIds;
    private float onslaughtTimer;

    /** Convergence ships the player defeated in the last battle, waiting for the salvage dialog to close (not saved). */
    /** Text queued for the open dialog (the Onslaught signal). */
    private transient String dialogNote;
    private transient List<FleetMemberAPI> defeated;
    private transient float defeatedDelay;
    /** Convergence fleets' ships as last seen with no dialog open (not saved). */
    private transient Map<CampaignFleetAPI, Map<String, FleetMemberAPI>> rosters;
    private transient float rosterQuiet;
    private static final float ROSTER_QUIET = 3f;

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
        kete.convergence.Guard.run("the Academy research", () -> advanceGuarded(amount));
    }

    private void advanceGuarded(float amount) {
        onslaughtTimer -= Global.getSector().getClock().convertToDays(amount);
        if (onslaughtTimer <= 0f) {
            onslaughtTimer = 0.5f;
            if (onslaughtArmed()) {
                prepareAllOnslaughts();
                catchUpOnslaught();
            }
        }
        refreshRosters(amount);
        showDialogSignal();
        if (defeated != null && !Global.getSector().getCampaignUI().isShowingDialog() && (defeatedDelay -= amount) <= 0f) {
            resolveDefeated();
        }
        if (pending == null || Global.getSector().getCampaignUI().isShowingDialog()) return;
        PendingCaptain p = pending;
        pending = null;
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (pf != null) {
            Global.getSector().getCampaignUI().showInteractionDialog(new CaptainFoundDialog(p.person, p.identityId, p.ship), pf);
        }
    }

    /**
     * Defeated Convergence ships nobody recovered (RecoveryListener takes recovered ships out of
     * convergenceMembers): each may still give up its captain to the salvage crews.
     */
    private void resolveDefeated() {
        List<FleetMemberAPI> list = defeated;
        defeated = null;
        int found = 0;
        for (FleetMemberAPI m : list) {
            if (!convergenceMembers.remove(m.getId())) continue; // recovered: it already has its woven captain
            if (Math.random() >= ResearchConfig.chance(ResearchConfig.lostCaptainChance)) continue;
            weaveFrom(m);
            found++;
        }
        if (found > 0) {
            Global.getSector().getCampaignUI().addMessage(
                    Text.get("lost_captains", "count", "" + found, "s", Text.plural(found)), Misc.getHighlightColor());
            log.info("Convergence: salvage crews pulled " + found + " catatonic captain(s) from unrecovered ships");
        }
    }

    /** The ship's captain, woven into it, as a catatonic captain in the medical bay. */
    public WovenCaptain weaveFrom(FleetMemberAPI m) {
        AssimilationStage st = StageHullTable.stageOf(m.getHullSpec().getHullId());
        if (st == AssimilationStage.ORIGINAL) st = AssimilationStage.TAKEN;
        PersonAPI p = m.getCaptain();
        CaptainIdentity id = p == null || p.isDefault() ? null : CaptainAssimilation.identityOf(p);
        if (id == null) {
            p = Victims.create(st);
            id = CaptainAssimilation.identityOf(p);
        }
        m.setCaptain(null);
        WovenCaptain w = new WovenCaptain(p, id.identityId, st, m.getShipName());
        held.add(w);
        return w;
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
        prepareAllOnslaughts();
        log.info("Convergence: Academy research complete; Convergence ships are now recoverable");
    }

    /** Applies the recovery lock to a new Convergence fleet while the research isn't done. */
    public void applyRecoveryLock(CampaignFleetAPI fleet) {
        for (FleetMemberAPI m : fleet.getFleetData().getMembersListCopy()) convergenceMembers.add(m.getId());
        if (!isUnlocked()) {
            fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_SHIP_RECOVERY, true);
            fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_SHIP_DERELICTS_IN_POST_BATTLE_DEBRIS, true);
        }
        prepareOnslaughts(fleet);
    }

    // ------------------------------------------------------------ the Onslaught lead

    /** Once the Academy's research is done (Convergence ships are recoverable), until an Onslaught has been recovered. */
    public boolean onslaughtArmed() {
        return stage == Stage.UNLOCKED && !onslaughtRecovered;
    }

    private Set<String> onslaughtIds() {
        if (onslaughtIds == null) onslaughtIds = new HashSet<>();
        return onslaughtIds;
    }

    /** A Convergence Onslaught of any stage (not the XIV or other variants of the hull). */
    public static boolean isOnslaught(FleetMemberAPI m) {
        if (m == null || m.getHullSpec() == null) return false;
        StageHullTable.Entry e = StageHullTable.entryFor(m.getHullSpec().getHullId());
        return e != null && "onslaught".equals(e.baseHullId);
    }

    /**
     * While the lead is armed (research done), every Onslaught in a Convergence fleet is always recoverable when it is defeated.
     */
    public void prepareOnslaughts(CampaignFleetAPI fleet) {
        if (fleet == null || !onslaughtArmed()) return;
        for (FleetMemberAPI m : fleet.getFleetData().getMembersListCopy()) {
            if (!isOnslaught(m) || m.getVariant() == null) continue;
            m.getVariant().addTag(Tags.VARIANT_ALWAYS_RECOVERABLE);
            onslaughtIds().add(m.getId());
        }
    }

    /** Covers fleets that already existed when the lead was armed, and saves from before it existed. */
    private void prepareAllOnslaughts() {
        for (TrackedFleet t : ConvergenceFleetManager.get().fleets()) prepareOnslaughts(t.fleet);
    }

    /**
     * A battle the player won against a Convergence fleet (called when it finishes). Works out which Convergence
     * ships were lost from the rosters seen before the battle: the battle's own fleet snapshots hold copies
     * whose ids don't match the real ships, so they can't be compared. Then:
     * the first Onslaught defeated after the research is complete signals the Academy lead, and (research done)
     * the ships nobody recovers may give up their captains once the salvage dialog closes.
     */
    public void onBattleWon() {
        List<FleetMemberAPI> gone = lostSinceLastRoster();
        if (gone.isEmpty()) return;
        if (isUnlocked()) {
            if (defeated == null) defeated = new ArrayList<>();
            for (FleetMemberAPI m : gone) if (convergenceMembers.contains(m.getId())) defeated.add(m);
            defeatedDelay = 1f;
        }
        if (!onslaughtArmed() || onslaughtSignalled) return;
        for (FleetMemberAPI m : gone) {
            if (!isOnslaught(m)) continue;
            if (!onslaughtSignalled) log.info("Convergence: an Onslaught was defeated; the Academy lead is signalled (silently: the dialog missed it)");
            onslaughtSignalled = true;
            return;
        }
    }

    /**
     * The Onslaught signal is a highlighted paragraph in the post-battle dialog, at the end of the text just above
     * the recovery/continue options. While the fleet dialog is up, an Onslaught missing from its fleet's roster
     * (the roster is frozen while dialogs are open) triggers it; a queued note is written to whatever dialog is open.
     */
    private void showDialogSignal() {
        InteractionDialogAPI d = Global.getSector().getCampaignUI().getCurrentInteractionDialog();
        if (d == null) return;
        if (dialogNote == null && !onslaughtSignalled && onslaughtArmed()
                && d.getPlugin() instanceof FleetInteractionDialogPluginImpl
                && (d.getOptionPanel().hasOption(FleetInteractionDialogPluginImpl.OptionId.RECOVERY_SELECT)
                    || d.getOptionPanel().hasOption(FleetInteractionDialogPluginImpl.OptionId.RECOVERY_CONTINUE)
                    || d.getOptionPanel().hasOption(FleetInteractionDialogPluginImpl.OptionId.CONTINUE_LOOT))) {
            for (FleetMemberAPI m : peekLost()) {
                if (!isOnslaught(m)) continue;
                onslaughtSignalled = true;
                dialogNote = Text.get("onslaught_signal");
                break;
            }
        }
        if (dialogNote != null) {
            d.getTextPanel().addPara(dialogNote, Misc.getHighlightColor());
            dialogNote = null;
        }
    }

    /** Like lostSinceLastRoster, but leaves the rosters alone. */
    private List<FleetMemberAPI> peekLost() {
        List<FleetMemberAPI> gone = new ArrayList<>();
        if (rosters == null) return gone;
        for (Map.Entry<CampaignFleetAPI, Map<String, FleetMemberAPI>> e : rosters.entrySet()) {
            Set<String> now = new HashSet<>();
            for (FleetMemberAPI m : e.getKey().getFleetData().getMembersListCopy()) now.add(m.getId());
            for (Map.Entry<String, FleetMemberAPI> r : e.getValue().entrySet()) if (!now.contains(r.getKey())) gone.add(r.getValue());
        }
        return gone;
    }

    /** Members of Convergence fleets that were there at the last roster and aren't in their fleet now. */
    private List<FleetMemberAPI> lostSinceLastRoster() {
        List<FleetMemberAPI> gone = new ArrayList<>();
        if (rosters == null) return gone;
        for (Map.Entry<CampaignFleetAPI, Map<String, FleetMemberAPI>> e : rosters.entrySet()) {
            Set<String> now = new HashSet<>();
            for (FleetMemberAPI m : e.getKey().getFleetData().getMembersListCopy()) now.add(m.getId());
            for (Map.Entry<String, FleetMemberAPI> r : e.getValue().entrySet()) if (!now.contains(r.getKey())) gone.add(r.getValue());
        }
        rosters.clear();
        rosterQuiet = ROSTER_QUIET;
        return gone;
    }

    /** Remembers each live Convergence fleet's ships while no dialog is open (so a battle's losses can be told afterwards). */
    private void refreshRosters(float amount) {
        if (Global.getSector().getCampaignUI().isShowingDialog()) {
            rosterQuiet = ROSTER_QUIET; // a battle's own dialogs: keep the roster from before it
            return;
        }
        if ((rosterQuiet -= amount) > 0f) return;
        if (rosters == null) rosters = new java.util.IdentityHashMap<>();
        rosters.clear();
        for (TrackedFleet t : ConvergenceFleetManager.get().fleets()) {
            if (t.fleet == null || !t.fleet.isAlive()) continue;
            Map<String, FleetMemberAPI> r = new HashMap<>();
            for (FleetMemberAPI m : t.fleet.getFleetData().getMembersListCopy()) r.put(m.getId(), m);
            rosters.put(t.fleet, r);
        }
    }

    /**
     * Called with every recovery, before the research check. While the lead is armed, the first Convergence
     * Onslaught recovered completes it. If the signal hasn't been given yet (the battle's losses weren't
     * recognised), it is given now, so a recovered Onslaught can never be left without the Academy scene.
     */
    public void onShipsRecovered(List<FleetMemberAPI> ships) {
        if (!onslaughtArmed() || ships == null) return;
        for (FleetMemberAPI m : ships) {
            if (!isOnslaught(m)) continue;
            completeOnslaughtLead(m);
            return;
        }
    }

    /** An Onslaught already in the player's fleet while the lead was armed but not complete (older saves, or a missed signal). */
    private void catchUpOnslaught() {
        if (!onslaughtArmed() || Global.getSector().getPlayerFleet() == null) return;
        for (FleetMemberAPI m : Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy()) {
            if (!isOnslaught(m)) continue;
            completeOnslaughtLead(m);
            return;
        }
    }

    private void completeOnslaughtLead(FleetMemberAPI m) {
        if (!onslaughtSignalled) {
            onslaughtSignalled = true;
            dialogNote = Text.get("onslaught_signal_aboard");
        }
        onslaughtRecovered = true;
        onslaughtMemberId = m.getId();
        for (TrackedFleet t : ConvergenceFleetManager.get().fleets()) {
            for (FleetMemberAPI o : t.fleet.getFleetData().getMembersListCopy()) {
                if (o.getVariant() != null && onslaughtIds().contains(o.getId())) o.getVariant().removeTag(Tags.VARIANT_ALWAYS_RECOVERABLE);
            }
        }
        if (m.getVariant() != null) m.getVariant().removeTag(Tags.VARIANT_ALWAYS_RECOVERABLE);
        onslaughtIds().clear();
        log.info("Convergence: Onslaught recovered; the Academy lead is complete (" + m.getShipName() + ")");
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
        if (kete.convergence.world.SpawnConfig.testMode) return n > 0 ? 1 : 0;
        int per = Math.max(1, ResearchConfig.captainsPerNode);
        return (n + per - 1) / per;
    }

    /** Catatonic captains in the player's fleet: the first subject while carried, plus every woven captain held. */
    public int aboard() {
        return held.size() + (stage == Stage.CARRYING ? 1 : 0);
    }

    public List<FleetMemberAPI> recovering() {
        if (inRecovery == null) inRecovery = new ArrayList<>();
        return inRecovery;
    }

    public List<String> workshop() {
        if (workshop == null) workshop = new ArrayList<>();
        return workshop;
    }

    public boolean workshopReady() {
        return !workshop().isEmpty() && daysSince(workshopSince) >= ResearchConfig.days(ResearchConfig.recoverDays);
    }

    public boolean hybridReady() {
        return !inHybrid.isEmpty() && daysSince(hybridSince) >= ResearchConfig.days(ResearchConfig.hybridDays);
    }

    public float daysLeft(long since, float total) {
        return Math.max(0f, ResearchConfig.days(total) - daysSince(since));
    }
}

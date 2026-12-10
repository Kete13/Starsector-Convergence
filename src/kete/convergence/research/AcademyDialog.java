package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetMemberPickerListener;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.FireAll;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * The Convergence conversation at the Galatia Academy. Swapped in for the
 * Academy's own dialog by the ConvAcademy rule command, and swapped back on "Back".
 * All text is in data/strings/convergence_text.json.
 */
public class AcademyDialog implements InteractionDialogPlugin {
    private enum Opt { HAND_OVER, ASK, LEARN, REHAB, REHAB_CANCEL, HYBRID, COLLECT_REHAB, COLLECT_HYBRID, RESTORE,
        RESTORE_START, RESTORE_CANCEL, COLLECT_RESTORE, COLLECT_LEGACY, BACK }

    /** Option data: put one broken weapon of this kind on the bench. */
    private static final class RestorePick {
        final String expId;

        RestorePick(String expId) {
            this.expId = expId;
        }
    }

    /** Broken weapons picked in this visit but not yet left with the yard (their items and nodes already taken). */
    private final List<String> bench = new ArrayList<>();
    private int benchNodes;

    /** Option data for "leave N captains". */
    private static final class RehabCount {
        final int count;

        RehabCount(int count) {
            this.count = count;
        }
    }

    private final InteractionDialogPlugin original;
    private final Map<String, MemoryAPI> memoryMap;
    private InteractionDialogAPI dialog;

    public AcademyDialog(InteractionDialogPlugin original, Map<String, MemoryAPI> memoryMap) {
        this.original = original;
        this.memoryMap = memoryMap;
    }

    @Override
    public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        onslaughtArrival();
        options();
    }

    /**
     * Arriving with the Onslaught from the lead: the Academy says so straight away, not only in the ship picker,
     * and says what's in the way (it's the flagship; no room among notable captains). Only with CCC's hero API.
     */
    private void onslaughtArrival() {
        ResearchState s = ResearchState.get();
        if (s.vigilSceneDone || s.stage != ResearchState.Stage.UNLOCKED) return;
        FleetMemberAPI onslaught = vigilTarget(Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy(), s);
        if (onslaught == null) return;
        String status = SeveredHero.status();
        Global.getLogger(AcademyDialog.class).info("Convergence: the lead's Onslaught is at the Academy (" + onslaught.getShipName()
                + "); CCC says the severed captain is " + status);
        if (status == null || SeveredHero.RECRUITED.equals(status)) return;
        Text.add(text(), "academy_onslaught_arrival", "ship", onslaught.getShipName());
        if (onslaught.isFlagship()) Text.add(text(), "academy_onslaught_flagship");
        if ("LIMIT".equals(status)) Text.add(text(), "academy_onslaught_limit");
    }

    private TextPanelAPI text() {
        return dialog.getTextPanel();
    }

    private OptionPanelAPI opts() {
        return dialog.getOptionPanel();
    }

    private static float credits() {
        return Global.getSector().getPlayerFleet().getCargo().getCredits().get();
    }

    private void options() {
        ResearchState s = ResearchState.get();
        opts().clearOptions();
        switch (s.stage) {
            case CARRYING:
                opts().addOption(Text.get("academy_opt_hand_over"), Opt.HAND_OVER);
                break;
            case AT_ACADEMY:
                opts().addOption(Text.get("academy_opt_ask"), s.researchReady() ? Opt.LEARN : Opt.ASK);
                break;
            case UNLOCKED:
                unlockedOptions(s);
                break;
            default:
        }
        opts().addOption(Text.get("academy_opt_back"), Opt.BACK);
    }

    private void unlockedOptions(ResearchState s) {
        if (s.rehabReady()) opts().addOption(Text.get("academy_opt_collect_rehab"), Opt.COLLECT_REHAB);
        if (s.hybridReady()) opts().addOption(Text.get("academy_opt_collect_hybrid"), Opt.COLLECT_HYBRID);
        if (s.workshopReady()) opts().addOption(Text.get("academy_opt_collect_restore"), Opt.COLLECT_RESTORE);
        if (!s.recovering().isEmpty()) opts().addOption(Text.get("academy_opt_collect_legacy"), Opt.COLLECT_LEGACY);
        if (!s.held.isEmpty()) {
            opts().addOption(Text.get("academy_opt_rehab", "count", "" + s.held.size()), Opt.REHAB);
        }
        if (s.inHybrid.isEmpty() && !hybridCandidates().isEmpty()) {
            int nodes = LatticeNodes.count();
            opts().addOption(Text.get("academy_opt_hybrid", "nodes", "" + nodes), Opt.HYBRID);
            if (nodes <= 0) {
                opts().setEnabled(Opt.HYBRID, false);
                opts().setTooltip(Opt.HYBRID, Text.get("academy_hybrid_need_nodes"));
            }
        }
        Map<String, Integer> broken = BrokenWeapons.inCargo();
        if (s.workshop().isEmpty() && !broken.isEmpty()) {
            int count = 0;
            for (int n : broken.values()) count += n;
            int nodes = LatticeNodes.count();
            opts().addOption(Text.get("academy_opt_restore", "count", "" + count, "nodes", "" + nodes), Opt.RESTORE);
            if (nodes <= 0) {
                opts().setEnabled(Opt.RESTORE, false);
                opts().setTooltip(Opt.RESTORE, Text.get("academy_restore_need_nodes"));
            }
        }
    }

    /** "about 1 in 7" style odds, for text without percent signs. */
    private static String odds(float p) {
        if (p <= 0f) return "none";
        if (p >= 0.95f) return "nearly all";
        if (p >= 0.5f) return "about " + Math.round(p * 10f) + " in 10";
        return "about 1 in " + Math.max(2, Math.round(1f / p));
    }

    /** How many captains to offer: 1 to 5, then steps of 5 and 10, then all. */
    private static List<Integer> rehabCounts(int held) {
        TreeSet<Integer> c = new TreeSet<>();
        for (int i = 1; i <= Math.min(5, held); i++) c.add(i);
        for (int i = 10; i < held; i += (i < 30 ? 5 : 10)) c.add(i);
        c.add(held);
        // keep the list short enough to fit the option panel
        List<Integer> out = new ArrayList<>(c);
        while (out.size() > 9) out.remove(out.size() - 2);
        return out;
    }

    private void rehabOptions(ResearchState s) {
        int held = s.held.size();
        int nodes = LatticeNodes.count();
        Text.add(text(), "academy_rehab_pick", "count", "" + held, "s", Text.plural(held),
                "cost", Misc.getDGSCredits(ResearchConfig.rehabCost()),
                "odds", odds(ResearchConfig.rehabFitChance),
                "per", "" + Math.max(1, ResearchConfig.captainsPerNode), "have", "" + nodes);
        opts().clearOptions();
        for (int n : rehabCounts(held)) {
            int cost = n * ResearchConfig.rehabCost();
            int need = ResearchState.nodesForCaptains(n);
            String label = n == held && held > 1
                    ? Text.get("academy_opt_rehab_all", "count", "" + n, "cost", Misc.getDGSCredits(cost), "nodes", "" + need)
                    : Text.get("academy_opt_rehab_count", "count", "" + n, "cost", Misc.getDGSCredits(cost), "nodes", "" + need);
            RehabCount data = new RehabCount(n);
            opts().addOption(label, data);
            if (need > nodes) {
                opts().setEnabled(data, false);
                opts().setTooltip(data, Text.get("academy_not_enough_nodes"));
            } else if (credits() < cost) {
                opts().setEnabled(data, false);
                opts().setTooltip(data, Text.get("academy_not_enough_credits"));
            }
        }
        opts().addOption(Text.get("academy_opt_rehab_cancel"), Opt.REHAB_CANCEL);
    }

    /** Convergence stage ships in the player's fleet, except the flagship. */
    private static List<FleetMemberAPI> hybridCandidates() {
        List<FleetMemberAPI> out = new ArrayList<>();
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
            if (m.isFlagship()) continue;
            if (Hybrids.canHybridise(m)) out.add(m);
        }
        return out;
    }

    @Override
    public void optionSelected(String optionText, Object data) {
        ResearchState s = ResearchState.get();
        if (data == Opt.BACK) {
            for (String id : bench) BrokenWeapons.give(id);
            if (benchNodes > 0) {
                Global.getSector().getPlayerFleet().getCargo().addSpecial(new com.fs.starfarer.api.campaign.SpecialItemData(LatticeNodes.ID, null), benchNodes);
            }
            bench.clear();
            benchNodes = 0;
            dialog.setPlugin(original);
            FireAll.fire(null, dialog, memoryMap, "PopulateOptions");
            return;
        }
        if (data instanceof RehabCount) {
            int n = ((RehabCount) data).count;
            int cost = n * ResearchConfig.rehabCost();
            int need = ResearchState.nodesForCaptains(n);
            Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(cost);
            LatticeNodes.remove(need);
            List<WovenCaptain> left = s.startRehab(n);
            if (!left.isEmpty()) left.get(0).crewOnCollect += SeveredCrew.roll(left.size(), need, new java.util.Random());
            Text.add(text(), "academy_rehab_left", "count", "" + left.size(), "s", Text.plural(left.size()),
                    "days", Text.days(ResearchConfig.days(ResearchConfig.rehabDays)), "cost", Misc.getDGSCredits(cost),
                    "nodes", "" + need);
        } else if (data == Opt.REHAB) {
            rehabOptions(s);
            return;
        } else if (data == Opt.REHAB_CANCEL) {
            // back to the main options
        } else if (data == Opt.HAND_OVER) {
            Text.add(text(), "academy_hand_over", "days", Text.days(ResearchConfig.days(ResearchConfig.researchDays)));
            s.handOver();
        } else if (data == Opt.ASK) {
            Text.add(text(), "academy_not_yet", "days", Text.days(s.daysLeft(s.deliveredAt, ResearchConfig.researchDays)));
        } else if (data == Opt.LEARN) {
            Text.add(text(), "academy_answer");
            s.unlock();
        } else if (data == Opt.COLLECT_REHAB) {
            List<WovenCaptain> done = s.rehabDone();
            int freed = 0;
            for (WovenCaptain w : done) {
                String out = w.rehabOutcome != null ? w.rehabOutcome : WovenCaptain.FIT;
                String name = w.person.getNameString();
                if (WovenCaptain.FIT.equals(out)) {
                    FreedCaptains.free(w);
                    Text.add(text(), "academy_freed_one", "name", name);
                    freed++;
                } else if (WovenCaptain.MAD.equals(out)) {
                    Text.add(text(), "academy_mad_one", "name", name);
                } else if (WovenCaptain.BROKEN.equals(out)) {
                    Text.add(text(), "academy_broken_one", "name", name);
                } else {
                    Text.add(text(), "academy_died_one", "name", name);
                }
            }
            Text.add(text(), freed > 0 ? "academy_freed" : "academy_freed_none");
            int crew = 0;
            for (WovenCaptain w : done) crew += w.crewOnCollect;
            if (crew > 0 && SeveredCrew.available()) {
                Text.add(text(), "academy_crew_intro", "count", "" + crew, "s", Text.plural(crew));
                java.util.Random rng = new java.util.Random();
                for (int i = 0; i < crew; i++) {
                    String[] c = SeveredCrew.add(rng);
                    if (c != null && c.length == 3) {
                        Text.add(text(), "academy_crew_one", "name", c[0], "role", c[1],
                                "department", c[2].charAt(0) + c[2].substring(1).toLowerCase(java.util.Locale.ROOT));
                    }
                }
            }
            s.inRehab.removeAll(done);
        } else if (data == Opt.HYBRID) {
            pickShips();
            return;
        } else if (data == Opt.RESTORE) {
            Text.add(text(), "academy_restore_intro",
                    "base", "" + ResearchConfig.nodesPerShip(ResearchConfig.brokenNodeCost), "have", "" + LatticeNodes.count());
            restoreOptions();
            return;
        } else if (data instanceof RestorePick) {
            String id = ((RestorePick) data).expId;
            int cost = BrokenWeapons.nodes(id);
            BrokenWeapons.take(id);
            LatticeNodes.remove(cost);
            bench.add(id);
            benchNodes += cost;
            Text.add(text(), "academy_restore_picked", "weapon", BrokenWeapons.name(id));
            restoreOptions();
            return;
        } else if (data == Opt.RESTORE_CANCEL) {
            for (String id : bench) BrokenWeapons.give(id);
            Global.getSector().getPlayerFleet().getCargo().addSpecial(new com.fs.starfarer.api.campaign.SpecialItemData(LatticeNodes.ID, null), benchNodes);
            bench.clear();
            benchNodes = 0;
        } else if (data == Opt.RESTORE_START) {
            s.workshop().addAll(bench);
            s.workshopSince = Global.getSector().getClock().getTimestamp();
            Text.add(text(), "academy_restore_left", "count", "" + bench.size(), "s", Text.plural(bench.size()),
                    "days", Text.days(ResearchConfig.days(ResearchConfig.recoverDays)), "nodes", "" + benchNodes);
            bench.clear();
            benchNodes = 0;
        } else if (data == Opt.COLLECT_RESTORE) {
            Map<String, Integer> got = new java.util.LinkedHashMap<>();
            for (String id : s.workshop()) {
                String name = BrokenWeapons.restore(id);
                if (name != null) got.merge(name, 1, Integer::sum);
            }
            StringBuilder items = new StringBuilder();
            for (Map.Entry<String, Integer> e : got.entrySet()) {
                if (items.length() > 0) items.append(", ");
                if (e.getValue() > 1) items.append(e.getValue()).append(" × ");
                items.append(e.getKey());
            }
            if (items.length() > 0) Text.add(text(), "academy_restore_got", "items", items.toString());
            Text.add(text(), "academy_restore_done");
            s.workshop().clear();
        } else if (data == Opt.COLLECT_LEGACY) {
            for (FleetMemberAPI m : s.recovering()) {
                Global.getSector().getPlayerFleet().getFleetData().addFleetMember(m);
                Text.add(text(), "academy_legacy_back", "ship", m.getShipName());
            }
            s.recovering().clear();
        } else if (data == Opt.COLLECT_HYBRID) {
            FleetMemberAPI vigilShip = s.vigilSceneDone || !SeveredHero.available() ? null : vigilTarget(s.inHybrid, s);
            for (FleetMemberAPI m : s.inHybrid) {
                Hybrids.convert(m);
                Global.getSector().getPlayerFleet().getFleetData().addFleetMember(m);
                Text.add(text(), "academy_hybrid_back", "ship", m.getShipName(), "hull", m.getHullSpec().getHullName());
                // The Onslaught from the lead: the Academy found someone inside it. Only if CCC can actually bring her aboard.
                if (m == vigilShip) {
                    Text.add(text(), "academy_vigil_notice");
                    Text.add(text(), "academy_vigil_found");
                    java.util.Set<com.fs.starfarer.api.characters.PersonAPI> before = officers();
                    if (SeveredHero.recruit()) {
                        s.vigilSceneDone = true;
                        SeveredHero.refit(m);
                        // she takes command of her own ship: the officer CCC just added
                        for (com.fs.starfarer.api.characters.PersonAPI p : officers()) {
                            if (!before.contains(p)) {
                                m.setCaptain(p);
                                break;
                            }
                        }
                        Text.add(text(), "academy_vigil_joins");
                    }
                }
            }
            s.inHybrid.clear();
        }
        options();
    }

    /**
     * The Onslaught the Academy's lead is about: the one remembered from the recovery, otherwise (the member's
     * id doesn't always survive a recovery) any Convergence Onslaught while the lead is complete.
     */
    private static java.util.Set<com.fs.starfarer.api.characters.PersonAPI> officers() {
        java.util.Set<com.fs.starfarer.api.characters.PersonAPI> out = new java.util.HashSet<>();
        for (com.fs.starfarer.api.characters.OfficerDataAPI o : Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy()) {
            if (o.getPerson() != null) out.add(o.getPerson());
        }
        return out;
    }

    private static FleetMemberAPI vigilTarget(List<FleetMemberAPI> ships, ResearchState s) {
        FleetMemberAPI any = null;
        for (FleetMemberAPI m : ships) {
            if (!ResearchState.isOnslaught(m)) continue;
            if (m.getId().equals(s.onslaughtMemberId)) return m;
            if (any == null && s.onslaughtRecovered) any = m;
        }
        return any;
    }

    private void pickShips() {
        final List<FleetMemberAPI> pool = hybridCandidates();
        if (!ResearchState.get().vigilSceneDone && SeveredHero.available() && vigilTarget(pool, ResearchState.get()) != null) {
            Text.add(text(), "academy_onslaught_notice");
        }
        Text.add(text(), "academy_hybrid_prices",
                "frigate", "" + ResearchConfig.nodesPerShip(ResearchConfig.nodesFrigate), "destroyer", "" + ResearchConfig.nodesPerShip(ResearchConfig.nodesDestroyer),
                "cruiser", "" + ResearchConfig.nodesPerShip(ResearchConfig.nodesCruiser), "capital", "" + ResearchConfig.nodesPerShip(ResearchConfig.nodesCapital),
                "costFrigate", Misc.getDGSCredits(ResearchConfig.hybridCost(ResearchConfig.costMultFrigate)),
                "costDestroyer", Misc.getDGSCredits(ResearchConfig.hybridCost(ResearchConfig.costMultDestroyer)),
                "costCruiser", Misc.getDGSCredits(ResearchConfig.hybridCost(ResearchConfig.costMultCruiser)),
                "costCapital", Misc.getDGSCredits(ResearchConfig.hybridCost(ResearchConfig.costMultCapital)),
                "have", "" + LatticeNodes.count());
        // what each candidate would cost
        for (FleetMemberAPI m : hybridCandidates()) {
            Text.add(text(), "academy_hybrid_quote", "ship", m.getShipName(), "hull", m.getHullSpec().getHullName(),
                    "cost", Misc.getDGSCredits(LatticeNodes.cost(m)), "nodes", "" + LatticeNodes.needed(m));
        }
        dialog.showFleetMemberPickerDialog(Text.get("academy_pick_ships_title"), "Confirm", "Cancel",
                3, 7, 58f, true, true, pool, new FleetMemberPickerListener() {
                    @Override
                    public void pickedFleetMembers(List<FleetMemberAPI> members) {
                        if (members == null || members.isEmpty()) {
                            options();
                            return;
                        }
                        int cost = 0;
                        for (FleetMemberAPI m : members) cost += LatticeNodes.cost(m);
                        int need = LatticeNodes.needed(members), have = LatticeNodes.count();
                        if (have < need) {
                            Text.add(text(), "academy_hybrid_not_enough_nodes", "need", "" + need, "have", "" + have);
                            options();
                            return;
                        }
                        if (credits() < cost) {
                            Text.add(text(), "academy_hybrid_too_expensive", "cost", Misc.getDGSCredits(cost));
                            options();
                            return;
                        }
                        ResearchState s = ResearchState.get();
                        Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(cost);
                        LatticeNodes.remove(need);
                        for (FleetMemberAPI m : members) {
                            Global.getSector().getPlayerFleet().getFleetData().removeFleetMember(m);
                            s.inHybrid.add(m);
                        }
                        s.hybridSince = Global.getSector().getClock().getTimestamp();
                        Text.add(text(), "academy_hybrid_left", "count", "" + members.size(), "s", Text.plural(members.size()),
                                "days", Text.days(ResearchConfig.days(ResearchConfig.hybridDays)), "cost", Misc.getDGSCredits(cost),
                                "nodes", "" + need);
                        options();
                    }

                    @Override
                    public void cancelledFleetMemberPicking() {
                        options();
                    }
                });
    }

    /** The restore bench: one option per kind of broken weapon in cargo, each putting one on the bench. */
    private static final int MAX_KINDS = 8;

    private void restoreOptions() {
        opts().clearOptions();
        int nodes = LatticeNodes.count(), shown = 0;
        Map<String, Integer> broken = BrokenWeapons.inCargo();
        for (Map.Entry<String, Integer> e : broken.entrySet()) {
            if (shown++ >= MAX_KINDS) {
                Text.add(text(), "academy_restore_more");
                break;
            }
            String id = e.getKey();
            int cost = BrokenWeapons.nodes(id);
            RestorePick pick = new RestorePick(id);
            opts().addOption(Text.get("academy_opt_restore_one", "weapon", BrokenWeapons.name(id), "size", BrokenWeapons.sizeName(id),
                    "nodes", "" + cost, "s", cost == 1 ? "" : "s", "count", "" + e.getValue()), pick);
            if (cost > nodes) {
                opts().setEnabled(pick, false);
                opts().setTooltip(pick, Text.get("academy_not_enough_nodes"));
            }
        }
        if (!bench.isEmpty()) {
            opts().addOption(Text.get("academy_opt_restore_start", "count", "" + bench.size(), "s", Text.plural(bench.size()),
                    "nodes", "" + benchNodes, "days", Text.days(ResearchConfig.days(ResearchConfig.recoverDays))), Opt.RESTORE_START);
        }
        opts().addOption(Text.get("academy_opt_restore_cancel"), Opt.RESTORE_CANCEL);
    }

    @Override
    public void optionMousedOver(String optionText, Object optionData) {}

    @Override
    public void advance(float amount) {}

    @Override
    public void backFromEngagement(EngagementResultAPI battleResult) {}

    @Override
    public Object getContext() {
        return null;
    }

    @Override
    public Map<String, MemoryAPI> getMemoryMap() {
        return memoryMap;
    }
}

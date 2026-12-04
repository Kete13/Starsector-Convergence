package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetMemberPickerListener;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.FireAll;
import com.fs.starfarer.api.util.Misc;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Convergence conversation at the Galatia Academy. Swapped in for the
 * Academy's own dialog by the ConvAcademy rule command, and swapped back on "Back".
 */
public class AcademyDialog implements InteractionDialogPlugin {
    private enum Opt { HAND_OVER, ASK, LEARN, REHAB, HYBRID, COLLECT_REHAB, COLLECT_HYBRID, BACK }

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
        options();
    }

    private TextPanelAPI text() {
        return dialog.getTextPanel();
    }

    private void options() {
        ResearchState s = ResearchState.get();
        dialog.getOptionPanel().clearOptions();
        switch (s.stage) {
            case CARRYING:
                dialog.getOptionPanel().addOption("Hand over the catatonic captain", Opt.HAND_OVER);
                break;
            case AT_ACADEMY:
                dialog.getOptionPanel().addOption("Ask about the captain you left here", s.researchReady() ? Opt.LEARN : Opt.ASK);
                break;
            case UNLOCKED:
                unlockedOptions(s);
                break;
            default:
        }
        dialog.getOptionPanel().addOption("Back", Opt.BACK);
    }

    private void unlockedOptions(ResearchState s) {
        float credits = Global.getSector().getPlayerFleet().getCargo().getCredits().get();
        if (s.rehabReady()) dialog.getOptionPanel().addOption("Collect the freed captains", Opt.COLLECT_REHAB);
        if (s.hybridReady()) dialog.getOptionPanel().addOption("Collect the hybridised ships", Opt.COLLECT_HYBRID);

        if (!s.held.isEmpty() && s.inRehab.isEmpty()) {
            int cost = s.held.size() * ResearchConfig.rehabCostPerCaptain;
            dialog.getOptionPanel().addOption("Leave " + s.held.size() + " woven captain" + (s.held.size() == 1 ? "" : "s")
                    + " for rehabilitation (" + Misc.getDGSCredits(cost) + ")", Opt.REHAB);
            if (credits < cost) {
                dialog.getOptionPanel().setEnabled(Opt.REHAB, false);
                dialog.getOptionPanel().setTooltip(Opt.REHAB, "You don't have enough credits.");
            }
        }
        if (s.inHybrid.isEmpty()) {
            List<FleetMemberAPI> pool = hybridCandidates();
            if (!pool.isEmpty()) {
                dialog.getOptionPanel().addOption("Leave Convergence ships for hybridisation", Opt.HYBRID);
            }
        }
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
        Color h = Misc.getHighlightColor();
        if (data == Opt.BACK) {
            dialog.setPlugin(original);
            FireAll.fire(null, dialog, memoryMap, "PopulateOptions");
            return;
        }
        if (data == Opt.HAND_OVER) {
            text().addPara("The Academy's people don't need much explaining. A team arrives with a sealed stretcher "
                    + "and more questions than you can answer: where the ship was found, how long it had been missing, "
                    + "whether anyone in your crew has touched the fibres with bare skin.");
            text().addPara("Then the captain is gone, behind doors you aren't invited through. The researcher who stays "
                    + "behind is polite and distracted. Come back in %s, they say. They'll know more then, or they'll "
                    + "know they can't.", h, (int) ResearchConfig.days(ResearchConfig.researchDays) + " days");
            s.handOver();
        } else if (data == Opt.ASK) {
            int left = (int) Math.ceil(s.daysLeft(s.deliveredAt, ResearchConfig.researchDays));
            text().addPara("The researcher looks up from a slate covered in lattice diagrams. \"Not yet. Give us another "
                    + "%s.\"", h, left + (left == 1 ? " day" : " days"));
        } else if (data == Opt.LEARN) {
            text().addPara("The researcher meets you in person this time, which tells you most of it before they speak.");
            text().addPara("The captain died partway through. Nothing they did caused it, they think, and nothing they did "
                    + "could have stopped it: the lattice had been holding the body together for a long time, and it let go.");
            text().addPara("But they had time enough. They mapped how the lattice binds to its host and to the ship, and "
                    + "they found that it can be quietened. Not killed, but calmed, for long enough to cut a ship and its "
                    + "crew free.");
            text().addPara("Convergence ships can now be recovered after battle, and the captains woven into them come "
                    + "with them. The Academy will take both: captains for rehabilitation, ships to be made into "
                    + "something a human crew can live with.", Misc.getPositiveHighlightColor());
            s.unlock();
        } else if (data == Opt.REHAB) {
            int cost = s.held.size() * ResearchConfig.rehabCostPerCaptain;
            Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(cost);
            text().addPara("The woven captains are taken in, one stretcher at a time. Come back in %s.", h,
                    (int) ResearchConfig.days(ResearchConfig.rehabDays) + " days");
            text().addPara("Lost " + Misc.getDGSCredits(cost), Misc.getNegativeHighlightColor());
            s.inRehab.addAll(s.held);
            s.held.clear();
            s.rehabSince = Global.getSector().getClock().getTimestamp();
        } else if (data == Opt.COLLECT_REHAB) {
            for (WovenCaptain w : s.inRehab) {
                FreedCaptains.free(w);
                text().addPara(w.person.getNameString() + " walks out under their own power.", Misc.getPositiveHighlightColor());
            }
            text().addPara("They're quiet, and the implants the Academy couldn't safely remove are still there. But they "
                    + "know their own names again, and every one of them can feel a Convergence lattice the way the "
                    + "rest of us feel the weather. Each has joined your fleet as an officer with Lattice Rapport.");
            s.inRehab.clear();
        } else if (data == Opt.HYBRID) {
            pickShips();
            return;
        } else if (data == Opt.COLLECT_HYBRID) {
            for (FleetMemberAPI m : s.inHybrid) {
                Hybrids.convert(m);
                Global.getSector().getPlayerFleet().getFleetData().addFleetMember(m);
                text().addPara("The " + m.getShipName() + " rejoins your fleet as a " + m.getHullSpec().getHullName() + ".", h);
            }
            s.inHybrid.clear();
        }
        options();
    }

    private void pickShips() {
        final List<FleetMemberAPI> pool = hybridCandidates();
        dialog.showFleetMemberPickerDialog("Choose Convergence ships to leave with the Academy", "Confirm", "Cancel",
                3, 7, 58f, true, true, pool, new FleetMemberPickerListener() {
                    @Override
                    public void pickedFleetMembers(List<FleetMemberAPI> members) {
                        if (members == null || members.isEmpty()) {
                            options();
                            return;
                        }
                        int cost = 0;
                        for (FleetMemberAPI m : members) cost += m.getFleetPointCost() * ResearchConfig.hybridCostPerFP;
                        float credits = Global.getSector().getPlayerFleet().getCargo().getCredits().get();
                        if (credits < cost) {
                            text().addPara("That would cost " + Misc.getDGSCredits(cost) + ", more than you have.",
                                    Misc.getNegativeHighlightColor());
                            options();
                            return;
                        }
                        ResearchState s = ResearchState.get();
                        Global.getSector().getPlayerFleet().getCargo().getCredits().subtract(cost);
                        for (FleetMemberAPI m : members) {
                            Global.getSector().getPlayerFleet().getFleetData().removeFleetMember(m);
                            s.inHybrid.add(m);
                        }
                        s.hybridSince = Global.getSector().getClock().getTimestamp();
                        text().addPara("The Academy's yard crews take " + members.size() + " ship"
                                + (members.size() == 1 ? "" : "s") + " into the long dock. Come back in "
                                + (int) ResearchConfig.days(ResearchConfig.hybridDays) + " days.", Misc.getHighlightColor());
                        text().addPara("Lost " + Misc.getDGSCredits(cost), Misc.getNegativeHighlightColor());
                        options();
                    }

                    @Override
                    public void cancelledFleetMemberPicking() {
                        options();
                    }
                });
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

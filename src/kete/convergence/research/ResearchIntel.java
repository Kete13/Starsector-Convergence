package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin.ListInfoMode;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Text;

import java.awt.Color;
import java.util.LinkedHashSet;
import java.util.Set;

/** Intel entry that follows the Galatia Academy arc and lists what the Academy is holding. */
public class ResearchIntel extends BaseIntelPlugin {

    @Override
    protected String getName() {
        return Text.get("intel_title");
    }

    @Override
    public void createIntelInfo(TooltipMakerAPI info, ListInfoMode mode) {
        Color c = getTitleColor(mode);
        info.addPara(getName(), c, 0f);
        info.addPara(summary(), Misc.getGrayColor(), 3f);
        int aboard = ResearchState.get().aboard();
        if (aboard > 0) {
            LabelAPI l = info.addPara(Text.get("intel_summary_aboard", "count", "" + aboard), Misc.getGrayColor(), 0f);
            l.setHighlight("" + aboard);
            l.setHighlightColor(Misc.getHighlightColor());
        }
    }

    private String summary() {
        ResearchState s = ResearchState.get();
        switch (s.stage) {
            case CARRYING: return Text.get("intel_summary_carrying");
            case AT_ACADEMY: return Text.get(s.researchReady() ? "intel_summary_ready" : "intel_summary_studying");
            case UNLOCKED: return Text.get("intel_summary_unlocked");
            default: return "";
        }
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        ResearchState s = ResearchState.get();
        float pad = 10f;
        switch (s.stage) {
            case CARRYING:
                Text.add(info, pad, "intel_carrying", "ship", s.subjectShip != null ? ", the " + s.subjectShip : "");
                break;
            case AT_ACADEMY:
                Text.add(info, pad, "intel_at_academy");
                float left = s.daysLeft(s.deliveredAt, ResearchConfig.researchDays);
                if (left > 0f) Text.add(info, pad, "intel_come_back", "days", Text.days(left));
                else Text.add(info, pad, "intel_answer_waiting");
                break;
            case UNLOCKED:
                Text.add(info, pad, "intel_unlocked");
                Text.add(info, pad, "intel_aboard", "count", "" + s.held.size());
                for (WovenCaptain w : s.held) {
                    Text.add(info, 3f, "intel_aboard_one", "name", w.person.getNameString(),
                            "stage", w.stage.displayName, "ship", w.fromShip != null ? w.fromShip : "unknown ship");
                }
                Text.add(info, pad, "intel_nodes", "count", "" + LatticeNodes.count());
                if (!s.inRehab.isEmpty()) {
                    float l = s.rehabDaysLeft();
                    Text.add(info, pad, "intel_in_rehab", "count", "" + s.inRehab.size(),
                            "when", l > 0 ? Text.get("intel_ready_in", "days", Text.days(l)) : Text.get("intel_ready"));
                }
                if (!s.recovering().isEmpty()) {
                    float l = s.daysLeft(s.recoverySince, ResearchConfig.recoverDays);
                    Text.add(info, pad, "intel_in_recovery", "count", "" + s.recovering().size(),
                            "when", l > 0 ? Text.get("intel_ready_in", "days", Text.days(l)) : Text.get("intel_ready"));
                }
                if (!s.inHybrid.isEmpty()) {
                    float l = s.daysLeft(s.hybridSince, ResearchConfig.hybridDays);
                    Text.add(info, pad, "intel_in_hybrid", "count", "" + s.inHybrid.size(),
                            "when", l > 0 ? Text.get("intel_ready_in", "days", Text.days(l)) : Text.get("intel_ready"));
                }
                break;
            default:
        }
    }

    @Override
    public String getIcon() {
        return "graphics/hullmods/conv_lattice_3.png";
    }

    @Override
    public Set<String> getIntelTags(SectorMapAPI map) {
        Set<String> tags = new LinkedHashSet<>();
        tags.add(Tags.INTEL_STORY);
        tags.add(Tags.INTEL_EXPLORATION);
        return tags;
    }

    @Override
    public SectorEntityToken getMapLocation(SectorMapAPI map) {
        return Academy.find();
    }

    @Override
    public boolean shouldRemoveIntel() {
        return false;
    }
}

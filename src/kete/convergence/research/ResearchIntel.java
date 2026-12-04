package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin.ListInfoMode;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import java.awt.Color;
import java.util.LinkedHashSet;
import java.util.Set;

/** Intel entry that follows the Galatia Academy arc and lists what the Academy is holding. */
public class ResearchIntel extends BaseIntelPlugin {

    @Override
    protected String getName() {
        return "The Convergence: Academy Research";
    }

    @Override
    public void createIntelInfo(TooltipMakerAPI info, ListInfoMode mode) {
        Color c = getTitleColor(mode);
        info.addPara(getName(), c, 0f);
        info.addPara(summary(), 3f, Misc.getGrayColor(), Misc.getHighlightColor());
    }

    private String summary() {
        ResearchState s = ResearchState.get();
        switch (s.stage) {
            case CARRYING: return "Take the catatonic captain to the Galatia Academy";
            case AT_ACADEMY:
                return s.researchReady() ? "The Academy has an answer" : "The Academy is studying the captain";
            case UNLOCKED: return "Convergence ships can be recovered";
            default: return "";
        }
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        ResearchState s = ResearchState.get();
        Color h = Misc.getHighlightColor();
        float pad = 10f;
        switch (s.stage) {
            case CARRYING:
                info.addPara("Your boarding crews recovered a captain from a Convergence ship"
                        + (s.subjectShip != null ? ", the " + s.subjectShip : "") + ": alive, breathing and "
                        + "completely unresponsive. Nobody in your fleet knows what has been done to them.", pad);
                info.addPara("The Galatia Academy is the most likely place in the Sector to find someone who might.", pad);
                break;
            case AT_ACADEMY:
                info.addPara("You left the catatonic captain with the Galatia Academy's researchers.", pad);
                float left = s.daysLeft(s.deliveredAt, ResearchConfig.researchDays);
                if (left > 0f) {
                    info.addPara("They asked you to come back in %s.", pad, h, days(left));
                } else {
                    info.addPara("Enough time has passed. The Academy should have something to tell you.", pad);
                }
                break;
            case UNLOCKED:
                info.addPara("The Academy's researchers found a way to calm the Convergence's lattice. "
                        + "Convergence ships can now be recovered after battle, and the captains woven into them "
                        + "come with them.", pad);
                info.addPara("Woven captains in your medical bay: %s", pad, h, "" + s.held.size());
                if (!s.inRehab.isEmpty()) {
                    float l = s.daysLeft(s.rehabSince, ResearchConfig.rehabDays);
                    info.addPara("Captains in rehabilitation at the Academy: %s, %s", pad, h,
                            "" + s.inRehab.size(), l > 0 ? "ready in " + days(l) : "ready to collect");
                }
                if (!s.inHybrid.isEmpty()) {
                    float l = s.daysLeft(s.hybridSince, ResearchConfig.hybridDays);
                    info.addPara("Ships being hybridised at the Academy: %s, %s", pad, h,
                            "" + s.inHybrid.size(), l > 0 ? "ready in " + days(l) : "ready to collect");
                }
                break;
            default:
        }
    }

    private static String days(float d) {
        int n = (int) Math.ceil(d);
        return n + (n == 1 ? " day" : " days");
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

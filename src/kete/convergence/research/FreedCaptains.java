package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Personalities;
import com.fs.starfarer.api.impl.campaign.ids.Ranks;
import kete.convergence.AssimilationStage;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import kete.convergence.campaign.ConvergenceRegistry;

/** Turning rehabilitated woven captains into officers with Lattice Rapport. */
public final class FreedCaptains {
    /** Person memory flag: a freed captain. Stage hullmods and Symbiotic Lattice check it. */
    public static final String MEM_FREED = "$conv_freed";

    private FreedCaptains() {}

    public static boolean isFreed(PersonAPI p) {
        return p != null && !p.isDefault() && p.getMemoryWithoutUpdate().getBoolean(MEM_FREED);
    }

    public static void free(WovenCaptain w) {
        PersonAPI p = w.person;
        CaptainIdentity id = ConvergenceRegistry.get().getCaptain(w.identityId);
        if (id != null) {
            // their own name back; the face keeps the residual implants (Stage I) where there's art for it
            if (id.originalFirstName != null) {
                FullName n = p.getName();
                n.setFirst(id.originalFirstName);
                n.setLast(id.originalLastName == null ? "" : id.originalLastName);
                p.setName(n);
            }
            CaptainAssimilation.setStage(p, id, AssimilationStage.TAKEN, "freed at the Galatia Academy");
        }
        p.setFaction(Factions.PLAYER);
        p.setRankId(Ranks.SPACE_LIEUTENANT);
        p.setPostId(Ranks.POST_OFFICER);
        p.setPersonality(Personalities.STEADY);
        p.getStats().setLevel(ResearchConfig.freedLevel);
        for (String skill : ResearchConfig.freedSkills) {
            try {
                p.getStats().setSkillLevel(skill, 1f);
            } catch (RuntimeException ex) {
                Global.getLogger(FreedCaptains.class).warn("Convergence: unknown skill '" + skill + "' for freed captain");
            }
        }
        p.getMemoryWithoutUpdate().set(MEM_FREED, true);
        Global.getSector().getPlayerFleet().getFleetData().addOfficer(p);
    }
}

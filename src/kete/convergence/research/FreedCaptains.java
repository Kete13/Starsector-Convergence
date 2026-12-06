package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.Personalities;
import com.fs.starfarer.api.impl.campaign.ids.Ranks;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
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

    /**
     * The identity's own severed portrait if it has one; otherwise a pool portrait of
     * the same gender, preferring one no other officer in the player's fleet already has.
     */
    static String severedFace(PersonAPI p, CaptainIdentity id) {
        CaptainIdentityTable.PortraitSet set = id == null ? null : CaptainIdentityTable.get(id.portraitSetId);
        if (set != null && set.severed != null) return set.severed;

        java.util.Set<String> inUse = new java.util.HashSet<>();
        for (com.fs.starfarer.api.characters.OfficerDataAPI o : Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy()) {
            if (o.getPerson() != null) inUse.add(o.getPerson().getPortraitSprite());
        }
        java.util.List<String> fresh = new java.util.ArrayList<>(), any = new java.util.ArrayList<>();
        for (CaptainIdentityTable.SeveredPortrait sp : CaptainIdentityTable.severedPool(CaptainIdentityTable.SeveredPortrait.CAPTAIN)) {
            if (sp.gender != null && sp.gender != p.getGender()) continue;
            any.add(sp.path);
            if (!inUse.contains(sp.path)) fresh.add(sp.path);
        }
        java.util.List<String> from = !fresh.isEmpty() ? fresh : any;
        return from.isEmpty() ? null : from.get(new java.util.Random().nextInt(from.size()));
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
        // the face they leave the Academy with: their own severed portrait, or one from the pool
        String face = severedFace(p, id);
        if (face != null) p.setPortraitSprite(face);
        p.setFaction(Factions.PLAYER);
        p.setRankId(Ranks.SPACE_LIEUTENANT);
        p.setPostId(Ranks.POST_OFFICER);
        p.setPersonality(Personalities.STEADY);
        p.getStats().setLevel(ResearchConfig.freedLevel);
        // random combat skills: as many as the configured list is long, drawn from every combat officer skill
        java.util.List<String> pool = new java.util.ArrayList<>();
        for (String skill : Global.getSettings().getSkillIds()) {
            com.fs.starfarer.api.characters.SkillSpecAPI sp = Global.getSettings().getSkillSpec(skill);
            if (sp != null && sp.isCombatOfficerSkill() && !sp.isAptitudeEffect() && !sp.isAdminSkill()) pool.add(skill);
        }
        if (pool.isEmpty()) pool.addAll(ResearchConfig.freedSkills);
        java.util.Collections.shuffle(pool);
        int n = Math.min(Math.max(1, ResearchConfig.freedSkills.size()), pool.size());
        for (String skill : pool.subList(0, n)) {
            try {
                p.getStats().setSkillLevel(skill, 1f);
            } catch (RuntimeException ex) {
                Global.getLogger(FreedCaptains.class).warn("Convergence: couldn't give freed captain skill '" + skill + "'");
            }
        }
        p.getMemoryWithoutUpdate().set(MEM_FREED, true);
        Global.getSector().getPlayerFleet().getFleetData().addOfficer(p);
    }
}

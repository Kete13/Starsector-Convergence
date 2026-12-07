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

    /**
     * The skills an ordinary officer can learn: combat officer skills, minus the ones kept for particular characters
     * (npc_only, such as other mods' notable-captain signatures), the player, AI cores, or retired.
     */
    static java.util.List<String> officerSkills() {
        java.util.List<String> pool = new java.util.ArrayList<>();
        for (String skill : Global.getSettings().getSkillIds()) {
            com.fs.starfarer.api.characters.SkillSpecAPI sp = Global.getSettings().getSkillSpec(skill);
            if (normal(sp)) pool.add(skill);
        }
        return pool;
    }

    private static boolean normal(com.fs.starfarer.api.characters.SkillSpecAPI sp) {
        if (sp == null || !sp.isCombatOfficerSkill() || sp.isAptitudeEffect() || sp.isAdminSkill()) return false;
        for (String tag : new String[]{"npc_only", "player_only", "ai_core_only", "deprecated"}) {
            if (sp.hasTag(tag)) return false;
        }
        return sp.getName() != null && !sp.getName().trim().isEmpty();
    }

    /**
     * Saves from before the skill pool was limited: a freed captain holding a skill an ordinary officer can't learn
     * gets an ordinary one in its place, at the same level. Runs on load.
     */
    /** Set once a freed captain's personality has been drawn, so it is never redrawn. */
    private static final String MEM_TEMPERAMENT = "$conv_freedTemperament";

    /** Rehabilitation leaves each survivor differently: any of the five vanilla personalities, with equal odds. */
    static String randomPersonality(java.util.Random rng) {
        String[] all = {Personalities.TIMID, Personalities.CAUTIOUS, Personalities.STEADY, Personalities.AGGRESSIVE,
                Personalities.RECKLESS};
        return all[rng.nextInt(all.length)];
    }

    /** Freed captains from before personalities were random (all Steady) each draw one, once. Runs on load. */
    public static void randomiseOld() {
        if (Global.getSector().getPlayerFleet() == null) return;
        java.util.Random rng = new java.util.Random();
        for (com.fs.starfarer.api.characters.OfficerDataAPI o : Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy()) {
            PersonAPI p = o.getPerson();
            if (p == null || !p.getMemoryWithoutUpdate().getBoolean(MEM_FREED) || p.getMemoryWithoutUpdate().getBoolean(MEM_TEMPERAMENT)) continue;
            p.setPersonality(randomPersonality(rng));
            p.getMemoryWithoutUpdate().set(MEM_TEMPERAMENT, true);
        }
    }

    public static void repairSkills() {
        if (Global.getSector().getPlayerFleet() == null) return;
        java.util.List<String> pool = officerSkills();
        if (pool.isEmpty()) return;
        java.util.Random rng = new java.util.Random();
        for (com.fs.starfarer.api.characters.OfficerDataAPI o : Global.getSector().getPlayerFleet().getFleetData().getOfficersCopy()) {
            PersonAPI p = o.getPerson();
            if (p == null || !p.getMemoryWithoutUpdate().getBoolean(MEM_FREED)) continue;
            for (com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI sl : p.getStats().getSkillsCopy()) {
                com.fs.starfarer.api.characters.SkillSpecAPI sp = sl.getSkill();
                if (sl.getLevel() <= 0f || sp == null || normal(sp) || !sp.isCombatOfficerSkill()) continue;
                String replacement = null;
                java.util.List<String> options = new java.util.ArrayList<>(pool);
                java.util.Collections.shuffle(options, rng);
                for (String s : options) {
                    if (p.getStats().getSkillLevel(s) <= 0f) { replacement = s; break; }
                }
                float level = sl.getLevel();
                p.getStats().setSkillLevel(sp.getId(), 0f);
                if (replacement != null) p.getStats().setSkillLevel(replacement, level);
                Global.getLogger(FreedCaptains.class).info("Convergence: freed captain " + p.getNameString() + ": "
                        + sp.getId() + " -> " + replacement);
            }
        }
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
        p.setPersonality(randomPersonality(new java.util.Random()));
        p.getMemoryWithoutUpdate().set(MEM_TEMPERAMENT, true);
        p.getStats().setLevel(ResearchConfig.freedLevel);
        // random combat skills: as many as the configured list is long, from the skills an ordinary officer can learn
        java.util.List<String> pool = officerSkills();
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

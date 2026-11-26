package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import org.apache.log4j.Logger;

/**
 * Captain stage changes. Independent of the ship: nothing here reads or
 * changes the hull the captain commands.
 */
public final class CaptainAssimilation {
    private static final Logger log = Global.getLogger(CaptainAssimilation.class);

    private CaptainAssimilation() {}

    /** The identity bound to this person, or null if they have never been touched. */
    public static CaptainIdentity identityOf(PersonAPI person) {
        return ConvergenceRegistry.get().getCaptainForPerson(person.getId());
    }

    /**
     * Records who this person is before anything changes, so they can be
     * restored later. Safe to call more than once.
     *
     * @param portraitSetId row id in captain_identities.csv, or null for a victim
     *                      without dedicated stage portraits
     */
    public static CaptainIdentity bind(PersonAPI person, String portraitSetId) {
        ConvergenceRegistry reg = ConvergenceRegistry.get();
        CaptainIdentity c = reg.getCaptainForPerson(person.getId());
        if (c == null) {
            String id = portraitSetId != null && reg.getCaptain(portraitSetId) == null
                    ? portraitSetId : reg.generateIdentityId();
            c = new CaptainIdentity(id);
            c.originalFirstName = person.getName().getFirst();
            c.originalLastName = person.getName().getLast();
            c.originalPortrait = person.getPortraitSprite();
            reg.putCaptain(c);
            reg.linkPerson(c, person.getId());
        }
        if (portraitSetId != null) c.portraitSetId = portraitSetId;
        return c;
    }

    /** Moves a bound captain to a stage and updates their portrait. */
    public static void setStage(PersonAPI person, CaptainIdentity c, AssimilationStage target, String reason) {
        AssimilationStage from = c.stage;
        if (from == target) return;
        c.stage = target;
        c.history.add(new StageEvent(Global.getSector().getClock().getTimestamp(), from, target, reason));
        applyPortrait(person, c);
        log.info("Convergence: captain " + c.identityId + " (" + person.getNameString() + ") "
                + from.key() + " -> " + target.key() + ": " + reason);
    }

    /**
     * Shows the portrait for the captain's current stage. Falls back to the
     * original portrait at stage ORIGINAL, and leaves the portrait unchanged if
     * the identity has no art for this stage yet.
     */
    public static void applyPortrait(PersonAPI person, CaptainIdentity c) {
        String path = null;
        if (c.stage == AssimilationStage.ORIGINAL) {
            path = c.originalPortrait;
        }
        if (path == null && c.portraitSetId != null) {
            CaptainIdentityTable.PortraitSet set = CaptainIdentityTable.get(c.portraitSetId);
            if (set != null) path = set.portraitFor(c.stage);
        }
        if (path != null) person.setPortraitSprite(path);
    }
}

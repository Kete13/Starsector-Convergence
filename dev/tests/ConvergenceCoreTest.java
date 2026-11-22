import data.scripts.convergence.core.AssimilationStage;
import data.scripts.convergence.core.AssimilationState;
import data.scripts.convergence.core.CaptainIdentity;
import data.scripts.convergence.core.CaptainRecord;
import data.scripts.convergence.core.PortraitRegistry;
import data.scripts.convergence.core.PortraitSet;
import data.scripts.convergence.core.ShipRecord;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Plain-Java tests for the game-independent assimilation model.
 * Run with dev/verify.sh (no JUnit needed). In-game save/load is covered by
 * docs/testing-milestone-1.md.
 */
public class ConvergenceCoreTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        stageParsingAndOrdering();
        captainAndShipStagesAreIndependent();
        identityIsNeverOverwritten();
        invalidInputIsRejected();
        portraitMappingAndFallbacks();
        respawnKeepsShipStage();
        stateSurvivesSerialisationRoundTrip();
        System.out.println("ConvergenceCoreTest: " + passed + " checks passed");
    }

    static void stageParsingAndOrdering() {
        check(AssimilationStage.count() == 4, "four stages");
        check(AssimilationStage.ORIGINAL.equals(AssimilationStage.byIndex(0)), "index 0 is Original");
        check(AssimilationStage.CONVERGED.equals(AssimilationStage.byIndex(3)), "index 3 is Converged");
        check(AssimilationStage.TAKEN.equals(AssimilationStage.parse("taken")), "parse name");
        check(AssimilationStage.BOUND.equals(AssimilationStage.parse("The Bound")), "parse 'The Bound'");
        check(AssimilationStage.BOUND.equals(AssimilationStage.parse("II")), "parse roman");
        check(AssimilationStage.CONVERGED.equals(AssimilationStage.parse("3")), "parse number");
        check(AssimilationStage.TAKEN.equals(AssimilationStage.parse("stage i")), "parse 'stage i'");
        check(AssimilationStage.parse("purple") == null, "reject unknown");
        check(AssimilationStage.parse("") == null && AssimilationStage.parse(null) == null, "reject empty/null");
        check(AssimilationStage.CONVERGED.equals(AssimilationStage.next(AssimilationStage.CONVERGED)), "next clamps");
        check(AssimilationStage.ORIGINAL.equals(AssimilationStage.previous(AssimilationStage.ORIGINAL)), "prev clamps");
        check(AssimilationStage.BOUND.equals(AssimilationStage.next(AssimilationStage.TAKEN)), "next");
        check(!AssimilationStage.isAssimilated(AssimilationStage.ORIGINAL), "original is not assimilated");
        check(AssimilationStage.isAssimilated(AssimilationStage.TAKEN), "taken is assimilated");
    }

    static void captainAndShipStagesAreIndependent() {
        AssimilationState s = new AssimilationState();
        s.registerCaptain(vera(), AssimilationStage.TAKEN);
        s.registerShip("m1", "champion", "ISS Long Vigil", AssimilationStage.CONVERGED);

        check(s.setCaptainStage("vera", AssimilationStage.BOUND), "captain change reported");
        check(AssimilationStage.CONVERGED.equals(s.getShip("m1").getStage()), "ship unaffected by captain change");

        check(s.setShipStage("m1", AssimilationStage.ORIGINAL), "ship change reported");
        check(AssimilationStage.BOUND.equals(s.getCaptain("vera").getStage()), "captain unaffected by ship change");

        check(!s.setCaptainStage("vera", AssimilationStage.BOUND), "same stage is a no-op");
        CaptainRecord c = s.getCaptain("vera");
        check(c.getTransitions() == 1, "one captain transition");
        check(AssimilationStage.TAKEN.equals(c.getPreviousStage()), "previous captain stage kept");

        // Any combination is legal, including recovery back to Original.
        s.setCaptainStage("vera", AssimilationStage.CONVERGED);
        s.setCaptainStage("vera", AssimilationStage.ORIGINAL);
        check(AssimilationStage.ORIGINAL.equals(s.getCaptain("vera").getStage()), "captain can return to Original");
    }

    static void identityIsNeverOverwritten() {
        AssimilationState s = new AssimilationState();
        CaptainRecord first = s.registerCaptain(vera(), AssimilationStage.TAKEN);
        s.setCaptainStage("vera", AssimilationStage.CONVERGED);

        CaptainIdentity impostor = new CaptainIdentity("vera", "Someone", "Else", CaptainIdentity.MALE,
                "other_set", "graphics/other.png", "");
        CaptainRecord second = s.registerCaptain(impostor, AssimilationStage.ORIGINAL);

        check(first == second, "re-registering returns the existing record");
        CaptainIdentity id = s.getCaptain("vera").getIdentity();
        check("Vera Okonkwo".equals(id.getFullName()), "original name retained");
        check(id.isFemale(), "original gender retained");
        check(ORIGINAL_PORTRAIT.equals(id.getOriginalPortrait()), "original portrait retained");
        check(AssimilationStage.CONVERGED.equals(s.getCaptain("vera").getStage()), "stage not reset by re-register");
    }

    static void invalidInputIsRejected() {
        AssimilationState s = new AssimilationState();
        s.registerCaptain(vera(), AssimilationStage.TAKEN);
        check(throwsIAE(new Runnable() { public void run() { new AssimilationState().setCaptainStage("nobody", AssimilationStage.TAKEN); } }), "unknown captain");
        final AssimilationState fs = s;
        check(throwsIAE(new Runnable() { public void run() { fs.setCaptainStage("vera", "PURPLE"); } }), "invalid stage");
        check(throwsIAE(new Runnable() { public void run() { new CaptainIdentity("", "a", "b", "MALE", null, null, null); } }), "empty identity id");
        check(AssimilationStage.TAKEN.equals(s.getCaptain("vera").getStage()), "failed change leaves stage intact");
        CaptainRecord bad = new AssimilationState().registerCaptain(vera(), "NONSENSE");
        check(AssimilationStage.ORIGINAL.equals(bad.getStage()), "invalid initial stage falls back to Original");
    }

    static void portraitMappingAndFallbacks() {
        PortraitSet set = new PortraitSet("vera_okonkwo", "FEMALE");
        set.setPath(AssimilationStage.ORIGINAL, ORIGINAL_PORTRAIT);
        set.setPath(AssimilationStage.TAKEN, "p/taken.png");
        set.setPath(AssimilationStage.BOUND, "");          // art missing for Bound
        set.setPath(AssimilationStage.CONVERGED, "p/converged.png");
        PortraitRegistry reg = new PortraitRegistry();
        reg.add(set);

        CaptainIdentity v = vera();
        check(ORIGINAL_PORTRAIT.equals(reg.resolve(v, AssimilationStage.ORIGINAL)), "original portrait");
        check("p/taken.png".equals(reg.resolve(v, AssimilationStage.TAKEN)), "taken portrait");
        check("p/taken.png".equals(reg.resolve(v, AssimilationStage.BOUND)), "missing stage falls back to previous");
        check("p/converged.png".equals(reg.resolve(v, AssimilationStage.CONVERGED)), "converged portrait");
        check(reg.allPaths().size() == 3, "three distinct paths to preload");

        CaptainIdentity noSet = new CaptainIdentity("x", "No", "Set", "MALE", "missing_set", "p/x.png", "");
        check("p/x.png".equals(reg.resolve(noSet, AssimilationStage.CONVERGED)), "unknown set falls back to identity portrait");
    }

    static void respawnKeepsShipStage() {
        AssimilationState s = new AssimilationState();
        s.registerShip("old", "champion", "ISS Long Vigil", AssimilationStage.CONVERGED);
        s.setShipStage("old", AssimilationStage.BOUND);
        ShipRecord r = s.rekeyShip("old", "new");
        check(r != null && "new".equals(r.getMemberId()), "rekeyed");
        check(!s.hasShip("old") && s.hasShip("new"), "old key removed");
        check(AssimilationStage.BOUND.equals(s.getShip("new").getStage()), "stage carried over");
        check("champion".equals(s.getShip("new").getHullId()), "hull identity carried over");
        check(s.rekeyShip("missing", "x") == null, "rekey of unknown ship is null");
    }

    static void stateSurvivesSerialisationRoundTrip() throws Exception {
        AssimilationState s = new AssimilationState();
        s.registerCaptain(vera(), AssimilationStage.TAKEN);
        s.registerShip("m1", "champion", "ISS Long Vigil", AssimilationStage.CONVERGED);
        s.setCaptainStage("vera", AssimilationStage.BOUND);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(s);
        out.close();
        AssimilationState loaded = (AssimilationState) new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray())).readObject();

        check(AssimilationStage.BOUND.equals(loaded.getCaptain("vera").getStage()), "captain stage survives");
        check(AssimilationStage.TAKEN.equals(loaded.getCaptain("vera").getPreviousStage()), "previous stage survives");
        check(AssimilationStage.CONVERGED.equals(loaded.getShip("m1").getStage()), "ship stage survives");
        check("Vera Okonkwo".equals(loaded.getCaptain("vera").getIdentity().getFullName()), "identity survives");
        check(ORIGINAL_PORTRAIT.equals(loaded.getCaptain("vera").getIdentity().getOriginalPortrait()), "original portrait survives");
        check(loaded.setShipStage("m1", AssimilationStage.TAKEN), "loaded state still mutable");
    }

    // ---- helpers ------------------------------------------------------------

    static final String ORIGINAL_PORTRAIT = "graphics/portraits/convergence/convergence_captain_vera_original.png";

    static CaptainIdentity vera() {
        return new CaptainIdentity("vera", "Vera", "Okonkwo", CaptainIdentity.FEMALE,
                "vera_okonkwo", ORIGINAL_PORTRAIT, "Survey captain.");
    }

    static boolean throwsIAE(Runnable r) {
        try {
            r.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError("FAILED: " + what);
        passed++;
    }
}

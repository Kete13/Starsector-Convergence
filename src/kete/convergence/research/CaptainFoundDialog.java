package kete.convergence.research;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.util.Misc;

import java.util.Map;

/** After a won battle: the boarding crews find a catatonic captain wired into a bridge. */
public class CaptainFoundDialog implements InteractionDialogPlugin {
    private enum Opt { TAKE, LEAVE, LEAVE_CONFIRM, BACK, DONE }

    private final PersonAPI person;
    private final String identityId;
    private final String ship;
    private InteractionDialogAPI dialog;

    public CaptainFoundDialog(PersonAPI person, String identityId, String ship) {
        this.person = person;
        this.identityId = identityId;
        this.ship = ship;
    }

    @Override
    public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        dialog.getVisualPanel().showPersonInfo(person, true);
        String they = cap(person.getHeOrShe());
        String their = person.getHisOrHer();
        dialog.getTextPanel().addPara("Among the wreckage" + (ship != null ? " of the " + ship : "")
                + ", a boarding team cuts its way onto a bridge that has grown shut around its command chair.");
        dialog.getTextPanel().addPara("The captain is still in it. " + they + " is alive, breathing slowly, eyes open. "
                + "Dark fibres run from the chair and the bulkheads into " + their + " arms and neck and under the skin. "
                + "When the team cuts " + them() + " free, the fibres go slack, and the captain doesn't react to light, "
                + "voices or pain.");
        dialog.getTextPanel().addPara("Your chief medical officer has nothing to offer beyond \"stable\". Nobody in "
                + "the fleet has seen anything like it, and nobody knows what has been done to this person, or "
                + "whether it can be undone.");
        dialog.getTextPanel().addPara("If anyone in the Sector would know what to make of this, it is the Galatia Academy.",
                Misc.getHighlightColor());
        options();
    }

    private String them() {
        String g = person.getHeOrShe();
        return "he".equals(g) ? "him" : "she".equals(g) ? "her" : "them";
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void options() {
        dialog.getOptionPanel().clearOptions();
        dialog.getOptionPanel().addOption("Bring the captain aboard and set course for the Galatia Academy", Opt.TAKE);
        dialog.getOptionPanel().addOption("Leave them with the wreck", Opt.LEAVE);
    }

    @Override
    public void optionSelected(String text, Object data) {
        if (data == Opt.TAKE) {
            ResearchState.get().takeAboard(person, identityId, ship);
            dialog.getTextPanel().addPara("The captain is carried to your medical bay and strapped down, more from "
                    + "caution than need. " + cap(person.getHeOrShe()) + " doesn't move.");
            dialog.getTextPanel().addPara("Added intel: The Convergence: Academy Research", Misc.getHighlightColor());
            done();
        } else if (data == Opt.LEAVE) {
            dialog.getTextPanel().addPara("Leave a living person in a dead ship?");
            dialog.getOptionPanel().clearOptions();
            dialog.getOptionPanel().addOption("Yes. Seal the bridge and leave", Opt.LEAVE_CONFIRM);
            dialog.getOptionPanel().addOption("Reconsider", Opt.BACK);
        } else if (data == Opt.LEAVE_CONFIRM) {
            dialog.getTextPanel().addPara("The team seals the bridge behind them. Nobody talks about it afterwards.");
            done();
        } else if (data == Opt.BACK) {
            options();
        } else if (data == Opt.DONE) {
            dialog.dismiss();
        }
    }

    private void done() {
        dialog.getOptionPanel().clearOptions();
        dialog.getOptionPanel().addOption("Continue", Opt.DONE);
    }

    @Override
    public void optionMousedOver(String text, Object data) {}

    @Override
    public void advance(float amount) {}

    @Override
    public void backFromEngagement(EngagementResultAPI result) {}

    @Override
    public Object getContext() {
        return null;
    }

    @Override
    public Map<String, MemoryAPI> getMemoryMap() {
        return null;
    }
}
